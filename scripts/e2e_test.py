#!/usr/bin/env python3
"""
End-to-end (e2e) test: it uses the real running app, like a real user does,
and checks that the main flow works from start to end:
users -> travels -> booking -> feedback -> recommendations -> delete -> account deletion.

How to use (the project must be running with docker compose):
    python3 scripts/e2e_test.py

After "docker compose up", wait about 1 minute before running it:
the services need some time to register in Eureka (before that, the API answers 503).

Each run creates new users with a unique name, so you can run it many times.
At the end it prints how many checks passed. If one check fails, the exit code is 1.
It only uses the Python standard library (nothing to install).
"""

import json
import os
import ssl
import sys
import time
import urllib.error
import urllib.request
from datetime import datetime, timedelta, timezone

# ---------------------------------------------------------------------------
# Settings
# ---------------------------------------------------------------------------

# the frontend nginx sends /api/... to the api-gateway
# Jenkins changes this address with the BASE_URL environment variable
BASE_URL = os.environ.get("BASE_URL", "https://localhost:8080")

PASSWORD = "E2e@12345"

# a unique text for this run (example: 1766331234), added to the usernames
RUN_ID = str(int(time.time()))

# our certificate is self-signed, so we do not check it (only OK on localhost)
SSL_CONTEXT = ssl.create_default_context()
SSL_CONTEXT.check_hostname = False
SSL_CONTEXT.verify_mode = ssl.CERT_NONE

# ---------------------------------------------------------------------------
# Helpers
# ---------------------------------------------------------------------------


def api_request(method, path, token=None, body=None):
    """Calls our API and returns (status code, JSON answer or None)."""
    data = None
    if body is not None:
        data = json.dumps(body).encode("utf-8")

    request = urllib.request.Request(BASE_URL + path, data=data, method=method)
    request.add_header("Content-Type", "application/json")
    if token is not None:
        request.add_header("Authorization", "Bearer " + token)

    try:
        with urllib.request.urlopen(request, context=SSL_CONTEXT) as response:
            text = response.read().decode("utf-8")
            status = response.status
    except urllib.error.HTTPError as error:
        # 4xx and 5xx answers come here
        text = error.read().decode("utf-8")
        status = error.code

    if text == "":
        return status, None
    try:
        return status, json.loads(text)
    except json.JSONDecodeError:
        return status, text


passed = 0
failed = 0


def check(name, condition, details=""):
    """Prints OK or FAIL for one check and counts it."""
    global passed, failed
    if condition:
        passed += 1
        print("  OK   " + name)
    else:
        failed += 1
        print("  FAIL " + name + "  " + str(details))


# ---------------------------------------------------------------------------
# 1. Users
# ---------------------------------------------------------------------------


def create_user(username, role):
    """Registers and logs in a new user. Returns {"id", "token"} or None."""
    status, answer = api_request("POST", "/api/auth/register", body={
        "username": username,
        "email": username + "@e2e.com",
        "password": PASSWORD,
        "role": role,
    })
    check("register " + username, status in (200, 201), answer)

    status, answer = api_request("POST", "/api/auth/login", body={
        "username": username,
        "password": PASSWORD,
    })
    check("login " + username, status == 200, answer)
    if status != 200:
        return None
    return {"id": answer["id"], "token": answer["token"]}


# ---------------------------------------------------------------------------
# 2. Travels
# ---------------------------------------------------------------------------


def make_travel(title, start_in_days):
    """Returns the JSON body to create a travel of 5 days."""
    today = datetime.now(timezone.utc).replace(microsecond=0)
    start = today + timedelta(days=start_in_days)
    end = start + timedelta(days=5)
    return {
        "title": title,
        "description": "Travel made by the e2e test.",
        "start_date": start.strftime("%Y-%m-%dT%H:%M:%SZ"),
        "end_date": end.strftime("%Y-%m-%dT%H:%M:%SZ"),
        "transportation_details": "Flight",
        "price": 800,
        "destinations": [{"location": "Rabat", "country": "Morocco", "description": "", "accommodation": "Hotel"}],
        "activities": [{"title": "City tour", "description": "Visit the city."}],
        "media_ids": [],
    }


def test_travels(manager, traveler):
    """Creates 2 travels and returns their ids (or None)."""
    status, answer = api_request("POST", "/api/travels", manager["token"], make_travel("E2E Rabat " + RUN_ID, 30))
    check("manager creates a travel", status == 201, answer)
    if status != 201:
        return None, None
    travel_id = answer["id"]

    status, answer = api_request("GET", "/api/travels/" + travel_id, traveler["token"])
    check("traveler reads the travel", status == 200 and answer["title"] == "E2E Rabat " + RUN_ID, answer)

    status, answer = api_request("POST", "/api/travels", traveler["token"], make_travel("E2E not allowed", 30))
    check("traveler cannot create a travel (403)", status == 403, status)

    # a second travel with no booking, we delete it at the end
    status, answer = api_request("POST", "/api/travels", manager["token"], make_travel("E2E to delete " + RUN_ID, 40))
    check("manager creates a second travel", status == 201, answer)
    if status != 201:
        return travel_id, None
    return travel_id, answer["id"]


# ---------------------------------------------------------------------------
# 3. Booking
# ---------------------------------------------------------------------------


def test_booking(manager, traveler, travel_id):
    # we stop before PayPal: the booking stays PENDING (a seat is kept for 15 minutes)
    status, answer = api_request("POST", "/api/booking/travels/" + travel_id, traveler["token"])
    check("traveler books the travel", status == 201, answer)

    status, answer = api_request("POST", "/api/booking/travels/" + travel_id + "/check", traveler["token"])
    check("booking status is PENDING", status == 200 and answer["status"] == "PENDING", answer)

    status, answer = api_request("POST", "/api/booking/travels/" + travel_id, traveler["token"])
    check("traveler cannot book the same travel two times (409)", status == 409, status)

    status, answer = api_request("POST", "/api/booking/travels/" + travel_id, manager["token"])
    check("manager cannot book their own travel (403)", status == 403, status)


# ---------------------------------------------------------------------------
# 4. Feedback and recommendations
# ---------------------------------------------------------------------------


def test_feedback(traveler, travel_id):
    # the travel is not finished yet, so a feedback is not allowed
    status, answer = api_request("POST", "/api/feedback/travels/" + travel_id, traveler["token"], {
        "rating": 5,
        "comment": "Great!",
    })
    check("traveler cannot give feedback before the travel ends (400)", status == 400, status)

    status, answer = api_request("GET", "/api/feedback/travels/" + travel_id + "/summary", traveler["token"])
    check("read the rating summary of the travel", status == 200, answer)


def test_recommendations(traveler):
    status, answer = api_request("GET", "/api/recommendations/me", traveler["token"])
    check("traveler gets a list of recommendations", status == 200 and isinstance(answer, list), answer)


# ---------------------------------------------------------------------------
# 5. Delete
# ---------------------------------------------------------------------------


def test_delete(manager, travel_id, travel_to_delete_id):
    # the first travel has a pending booking, so it cannot be deleted
    status, answer = api_request("DELETE", "/api/travels/" + travel_id, manager["token"])
    check("manager cannot delete a booked travel (409)", status == 409, status)

    status, answer = api_request("DELETE", "/api/travels/" + travel_to_delete_id, manager["token"])
    check("manager deletes a travel with no booking", status in (200, 204), answer)

    status, answer = api_request("GET", "/api/travels/" + travel_to_delete_id, manager["token"])
    check("the deleted travel is not found (404)", status == 404, status)


# ---------------------------------------------------------------------------
# 6. Account deletion
# ---------------------------------------------------------------------------


def test_account_deletion(manager, traveler):
    # the manager still has a travel that is not finished
    status, answer = api_request("DELETE", "/api/users/me", manager["token"])
    check("manager with an unfinished travel cannot delete their account (409)", status == 409, answer)

    # the traveler did not pay, so nothing blocks the deletion
    status, answer = api_request("DELETE", "/api/users/me", traveler["token"])
    check("traveler deletes their account", status == 204, answer)

    status, answer = api_request("GET", "/api/users/me", traveler["token"])
    check("the token of the deleted account does not work (401)", status == 401, status)


def main():
    print("E2E test: starting (run " + RUN_ID + ")")

    print("1. Users")
    manager = create_user("e2e_manager_" + RUN_ID, "TRAVEL_MANAGER")
    traveler = create_user("e2e_traveler_" + RUN_ID, "TRAVELER")
    if manager is None or traveler is None:
        print("Cannot continue without users.")
        sys.exit(1)

    print("2. Travels")
    travel_id, travel_to_delete_id = test_travels(manager, traveler)
    if travel_id is None or travel_to_delete_id is None:
        print("Cannot continue without travels.")
        sys.exit(1)

    print("3. Booking")
    test_booking(manager, traveler, travel_id)

    print("4. Feedback and recommendations")
    test_feedback(traveler, travel_id)
    test_recommendations(traveler)

    print("5. Delete")
    test_delete(manager, travel_id, travel_to_delete_id)

    print("6. Account deletion")
    test_account_deletion(manager, traveler)

    print()
    print("Result: " + str(passed) + " passed, " + str(failed) + " failed")
    if failed > 0:
        sys.exit(1)


if __name__ == "__main__":
    main()
