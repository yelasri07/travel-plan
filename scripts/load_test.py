#!/usr/bin/env python3
"""
Load test: many users use the running app at the same time,
and we check that every action takes less than 5 seconds.

How to use (the project must be running with docker compose):
    python3 scripts/load_test.py

To change the number of users (the default is 50):
    USERS=100 python3 scripts/load_test.py

It creates its own users and one travel, and deletes them at the end.
If a request fails or takes more than 5 seconds, the exit code is 1.
It only uses the Python standard library (nothing to install).
"""

import json
import os
import ssl
import sys
import time
import urllib.error
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timedelta, timezone

# ---------------------------------------------------------------------------
# Settings
# ---------------------------------------------------------------------------

BASE_URL = os.environ.get("BASE_URL", "https://localhost:8080")
USERS = int(os.environ.get("USERS", "50"))  # users at the same time
ROUNDS = 5  # how many times each user repeats the actions
MAX_SECONDS = 5  # the limit given by the audit

PASSWORD = "Load@12345"

# a unique text for this run, added to the usernames
RUN_ID = str(int(time.time()))

# our certificate is self-signed, so we do not check it (only OK on localhost)
SSL_CONTEXT = ssl.create_default_context()
SSL_CONTEXT.check_hostname = False
SSL_CONTEXT.verify_mode = ssl.CERT_NONE

# one line per request: (action name, status code, seconds)
results = []

# ---------------------------------------------------------------------------
# Helpers
# ---------------------------------------------------------------------------


def api_request(name, method, path, token=None, body=None):
    """Calls our API, saves the time it took, and returns (status code, JSON answer or None)."""
    data = None
    if body is not None:
        data = json.dumps(body).encode("utf-8")

    request = urllib.request.Request(BASE_URL + path, data=data, method=method)
    request.add_header("Content-Type", "application/json")
    if token is not None:
        request.add_header("Authorization", "Bearer " + token)

    start = time.time()
    try:
        with urllib.request.urlopen(request, context=SSL_CONTEXT, timeout=30) as response:
            text = response.read().decode("utf-8")
            status = response.status
    except urllib.error.HTTPError as error:
        # 4xx and 5xx answers come here
        text = ""
        status = error.code
    except OSError:
        # no answer: the app is down or too slow
        text = ""
        status = 0
    results.append((name, status, time.time() - start))

    if text == "":
        return status, None
    return status, json.loads(text)


def create_user(username, role):
    """Registers and logs in a new user. Returns the token (or None)."""
    api_request("register", "POST", "/api/auth/register", body={
        "username": username,
        "email": username + "@load.com",
        "password": PASSWORD,
        "role": role,
    })
    status, answer = api_request("login", "POST", "/api/auth/login", body={
        "username": username,
        "password": PASSWORD,
    })
    if status != 200:
        return None
    return answer["token"]


def create_travel(token):
    """Creates one travel and returns its id (or None)."""
    start = datetime.now(timezone.utc) + timedelta(days=30)
    end = start + timedelta(days=5)
    status, answer = api_request("create travel", "POST", "/api/travels", token, {
        "title": "Load test " + RUN_ID,
        "description": "Travel made by the load test.",
        "start_date": start.strftime("%Y-%m-%dT%H:%M:%SZ"),
        "end_date": end.strftime("%Y-%m-%dT%H:%M:%SZ"),
        "transportation_details": "Flight",
        "price": 800,
        "destinations": [{"location": "Rabat", "country": "Morocco", "description": "", "accommodation": "Hotel"}],
        "activities": [{"title": "City tour", "description": "Visit the city."}],
        "media_ids": [],
    })
    if status != 201:
        return None
    return answer["id"]


# ---------------------------------------------------------------------------
# The test
# ---------------------------------------------------------------------------


def use_the_app(number, travel_id):
    """What one traveler does. Many travelers run this function at the same time."""
    token = create_user("load_user_" + str(number) + "_" + RUN_ID, "TRAVELER")
    if token is None:
        return

    for i in range(ROUNDS):
        api_request("list travels", "GET", "/api/travels?page=0&size=8", token)
        api_request("read a travel", "GET", "/api/travels/" + travel_id, token)
        api_request("search", "GET", "/api/search?q=load", token)
        api_request("autocomplete", "GET", "/api/search/autocomplete?q=loa", token)
        api_request("recommendations", "GET", "/api/recommendations/me", token)

    api_request("delete account", "DELETE", "/api/users/me", token)


def print_results():
    """Prints one line per action. Returns True if everything is fast and without errors."""
    all_good = True
    print("action             requests  errors  average      max")

    names = []
    for name, status, seconds in results:
        if name not in names:
            names.append(name)

    for name in names:
        times = []
        errors = 0
        for result_name, status, seconds in results:
            if result_name == name:
                times.append(seconds)
                if status < 200 or status >= 300:
                    errors += 1

        average = sum(times) / len(times)
        slowest = max(times)
        print(f"{name:<18} {len(times):>8} {errors:>7} {average:>7.2f}s {slowest:>7.2f}s")

        if errors > 0 or slowest > MAX_SECONDS:
            all_good = False

    return all_good


def main():
    print("Load test: " + str(USERS) + " users at the same time")

    manager_token = create_user("load_manager_" + RUN_ID, "TRAVEL_MANAGER")
    if manager_token is None:
        print("Cannot continue without a manager. Is the app running?")
        sys.exit(1)

    travel_id = create_travel(manager_token)
    if travel_id is None:
        print("Cannot continue without a travel.")
        sys.exit(1)

    start = time.time()
    with ThreadPoolExecutor(max_workers=USERS) as pool:
        for number in range(USERS):
            pool.submit(use_the_app, number, travel_id)
    total_seconds = time.time() - start

    # clean: the travel first, because a manager with a travel cannot be deleted
    api_request("delete travel", "DELETE", "/api/travels/" + travel_id, manager_token)
    api_request("delete account", "DELETE", "/api/users/me", manager_token)

    all_good = print_results()

    print()
    print(str(len(results)) + " requests, " + str(round(total_seconds, 1)) + " seconds with all the users")
    if all_good:
        print("Result: OK, no error and every action took less than " + str(MAX_SECONDS) + " seconds")
    else:
        print("Result: FAIL, an action had an error or took more than " + str(MAX_SECONDS) + " seconds")
        sys.exit(1)


if __name__ == "__main__":
    main()
