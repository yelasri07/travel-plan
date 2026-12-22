#!/usr/bin/env python3
"""
Creates demo data so we can see feedbacks and recommendations in the app:
users, travels, bookings and feedbacks.

How to use (the project must be running with docker compose):
    python3 scripts/generate_demo_data.py

You can run it again: it does not create the same data two times.
It only uses the Python standard library (nothing to install).
"""

import json
import os
import ssl
import subprocess
import time
import urllib.error
import urllib.request
from datetime import datetime, timedelta, timezone

# ---------------------------------------------------------------------------
# Settings
# ---------------------------------------------------------------------------

# the frontend nginx sends /api/... to the api-gateway
# inside a container, change this address with the BASE_URL environment variable
BASE_URL = os.environ.get("BASE_URL", "https://localhost:8080")

# all demo users get this password (only for local demo data!)
DEMO_PASSWORD = "Demo@1234"

# our certificate is self-signed, so we do not check it (only OK on localhost)
SSL_CONTEXT = ssl.create_default_context()
SSL_CONTEXT.check_hostname = False
SSL_CONTEXT.verify_mode = ssl.CERT_NONE


def read_env_file(path=".env"):
    """Reads KEY=VALUE lines from the .env file into a dictionary."""
    values = {}
    with open(path) as file:
        for line in file:
            line = line.strip()
            if line == "" or line.startswith("#") or "=" not in line:
                continue
            key, value = line.split("=", 1)
            values[key] = value
    return values


ENV = read_env_file()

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
    return status, json.loads(text)


def run_sql(container, database, sql):
    """Runs one SQL command inside a postgres container."""
    subprocess.run(
        ["docker", "exec", container, "psql", "-U", ENV["DB_USER"], "-d", database, "-c", sql],
        check=True,
        capture_output=True,
    )


def send_kafka_message(topic, message, is_map_of_strings=False):
    """Sends one message to a Kafka topic, using the tool inside the kafka container."""
    command = ["docker", "exec", "-i", "kafka", "/opt/kafka/bin/kafka-console-producer.sh",
               "--bootstrap-server", "localhost:9092", "--topic", topic]
    line = message

    # booking-service reads the JSON as a Map<String, String>:
    # Spring Kafka needs the map type, the key type and the value type in Kafka headers
    # (the same headers the Spring JsonSerializer of payment-service adds)
    if is_map_of_strings:
        command += ["--property", "parse.headers=true"]
        headers = ("__TypeId__:java.util.HashMap,"
                   "__KeyTypeId__:java.lang.String,"
                   "__ContentTypeId__:java.lang.String")
        line = headers + "\t" + message

    subprocess.run(command, input=line + "\n", text=True, check=True, capture_output=True)


# ---------------------------------------------------------------------------
# 1. Users
# ---------------------------------------------------------------------------

MANAGERS = ["demo_manager_sara", "demo_manager_omar"]

# alice: likes long and expensive trips in Asia
# bob:   likes short and cheap trips in Europe
# chris, dina: other travelers (they make some travels popular)
# emma:  a new traveler with no trips (she gets the "popular" recommendations)
TRAVELERS = ["demo_alice", "demo_bob", "demo_chris", "demo_dina", "demo_emma"]


def create_user(username, role):
    """Registers the user (if needed), then logs in. Returns {"id", "token"}."""
    status, answer = api_request("POST", "/api/auth/register", body={
        "username": username,
        "email": username + "@demo.com",
        "password": DEMO_PASSWORD,
        "role": role,
    })
    # 409 = the user already exists, that is OK
    if status not in (200, 201, 409):
        raise Exception("Register failed for " + username + ": " + str(answer))

    status, answer = api_request("POST", "/api/auth/login", body={
        "username": username,
        "password": DEMO_PASSWORD,
    })
    if status != 200:
        raise Exception("Login failed for " + username + ": " + str(answer))

    return {"id": answer["id"], "token": answer["token"]}


def create_users():
    users = {}
    for username in MANAGERS:
        users[username] = create_user(username, "TRAVEL_MANAGER")
    for username in TRAVELERS:
        users[username] = create_user(username, "TRAVELER")
    print("Users ready:", len(users))
    return users


# ---------------------------------------------------------------------------
# 2. Travels
# ---------------------------------------------------------------------------

# start_in_days < 0 means the travel is already finished (past)
# price ranges:    CHEAP < 500$, MEDIUM 500$ - 1500$, EXPENSIVE > 1500$
# duration ranges: SHORT 1-3 days, MEDIUM 4-7 days, LONG 8+ days
# photo_page:      the English Wikipedia page we take the travel photo from
TRAVELS = [
    # past travels (for bookings and feedbacks)
    {"key": "P1", "title": "Tokyo Lights", "manager": "demo_manager_sara", "location": "Tokyo", "country": "Japan", "price": 1800, "days": 10, "start_in_days": -60, "photo_page": "Tokyo"},
    {"key": "P2", "title": "Bangkok Street Food", "manager": "demo_manager_sara", "location": "Bangkok", "country": "Thailand", "price": 1200, "days": 6, "start_in_days": -45, "photo_page": "Bangkok"},
    {"key": "P3", "title": "Paris Weekend", "manager": "demo_manager_omar", "location": "Paris", "country": "France", "price": 350, "days": 3, "start_in_days": -40, "photo_page": "Paris"},
    {"key": "P4", "title": "Barcelona Beaches", "manager": "demo_manager_omar", "location": "Barcelona", "country": "Spain", "price": 450, "days": 3, "start_in_days": -30, "photo_page": "Barcelona"},
    {"key": "P5", "title": "Rome History Tour", "manager": "demo_manager_omar", "location": "Rome", "country": "Italy", "price": 900, "days": 5, "start_in_days": -20, "photo_page": "Rome"},

    # upcoming travels (they can be recommended)
    {"key": "U1", "title": "Kyoto Temples", "manager": "demo_manager_sara", "location": "Kyoto", "country": "Japan", "price": 2000, "days": 10, "start_in_days": 30, "photo_page": "Kyoto"},
    {"key": "U2", "title": "Seoul and Busan", "manager": "demo_manager_sara", "location": "Seoul", "country": "South Korea", "price": 1700, "days": 9, "start_in_days": 40, "photo_page": "Seoul"},
    {"key": "U3", "title": "Bali Retreat", "manager": "demo_manager_sara", "location": "Bali", "country": "Indonesia", "price": 1600, "days": 12, "start_in_days": 50, "photo_page": "Ubud"},
    {"key": "U4", "title": "Chiang Mai Adventure", "manager": "demo_manager_sara", "location": "Chiang Mai", "country": "Thailand", "price": 1100, "days": 6, "start_in_days": 35, "photo_page": "Chiang_Mai"},
    {"key": "U5", "title": "Lisbon Weekend", "manager": "demo_manager_omar", "location": "Lisbon", "country": "Portugal", "price": 300, "days": 3, "start_in_days": 20, "photo_page": "Lisbon"},
    {"key": "U6", "title": "Madrid Tapas", "manager": "demo_manager_omar", "location": "Madrid", "country": "Spain", "price": 400, "days": 2, "start_in_days": 25, "photo_page": "Madrid"},
    {"key": "U7", "title": "Nice and Monaco", "manager": "demo_manager_omar", "location": "Nice", "country": "France", "price": 480, "days": 3, "start_in_days": 45, "photo_page": "Nice"},
    {"key": "U8", "title": "Morocco Desert", "manager": "demo_manager_omar", "location": "Merzouga", "country": "Morocco", "price": 700, "days": 5, "start_in_days": 60, "photo_page": "Merzouga"},
    {"key": "U9", "title": "Greek Islands", "manager": "demo_manager_omar", "location": "Santorini", "country": "Greece", "price": 1300, "days": 8, "start_in_days": 70, "photo_page": "Oia,_Greece"},
]


def make_dates(start_in_days, days):
    """Returns (start, end) as ISO texts like 2027-01-10T10:00:00Z."""
    today = datetime.now(timezone.utc).replace(hour=10, minute=0, second=0, microsecond=0)
    start = today + timedelta(days=start_in_days)
    end = start + timedelta(days=days)
    return start.strftime("%Y-%m-%dT%H:%M:%SZ"), end.strftime("%Y-%m-%dT%H:%M:%SZ")


def make_description(travel):
    return "Demo travel: " + str(travel["days"]) + " days in " + travel["location"] + ", " + travel["country"] + "."


def download_photo(page):
    """Downloads the main photo of an English Wikipedia page. Returns the image bytes."""
    # Wikipedia asks us to send a User-Agent with our script name
    request = urllib.request.Request("https://en.wikipedia.org/api/rest_v1/page/summary/" + page)
    request.add_header("User-Agent", "travel-plan-demo-script")
    with urllib.request.urlopen(request) as response:
        summary = json.loads(response.read().decode("utf-8"))

    # the summary gives a small photo (330 px wide), we ask for a bigger one (1280 px)
    photo_url = summary["thumbnail"]["source"].replace("330px-", "1280px-")

    request = urllib.request.Request(photo_url)
    request.add_header("User-Agent", "travel-plan-demo-script")
    with urllib.request.urlopen(request) as response:
        return response.read()


def upload_photo(manager, photo):
    """Uploads the photo with media-service (it saves it in Cloudinary). Returns {"id", "url"}."""
    # a file upload is sent as "multipart/form-data":
    # the parts of the body are separated by a boundary text
    boundary = "demo-photo-boundary"
    body = ("--" + boundary + "\r\n"
            + 'Content-Disposition: form-data; name="media_files"; filename="photo.jpg"\r\n'
            + "Content-Type: image/jpeg\r\n"
            + "\r\n").encode("utf-8")
    body += photo
    body += ("\r\n--" + boundary + "--\r\n").encode("utf-8")

    request = urllib.request.Request(BASE_URL + "/api/media", data=body, method="POST")
    request.add_header("Content-Type", "multipart/form-data; boundary=" + boundary)
    request.add_header("Authorization", "Bearer " + manager["token"])

    with urllib.request.urlopen(request, context=SSL_CONTEXT) as response:
        answer = json.loads(response.read().decode("utf-8"))
    # media-service answers with a list (one item per file)
    return answer[0]


def find_travel_by_title(manager, title):
    """Returns the manager's travel with this title (as the API gives it), or None."""
    status, answer = api_request("GET", "/api/travels/users/" + manager["id"] + "?size=100", manager["token"])
    for travel in answer["content"]:
        if travel["title"] == title:
            return travel
    return None


def send_travel_event(travel, manager, start, end):
    """Tells recommendation-service (Neo4j) about the travel.

    It is the same message travel-service sends when a travel is created or updated.
    """
    event = {
        "id": travel["id"],
        "title": travel["title"],
        "description": make_description(travel),
        "price": travel["price"],
        "start_date": start,
        "end_date": end,
        "user_id": manager["id"],
        "countries": [travel["country"]],
        "media_url": travel["media_url"],
    }
    send_kafka_message("recommendation-travel-events", json.dumps(event))


def add_photo_to_old_travel(travel, old_travel, manager):
    """Gives a photo to a travel made by an older version of this script (it had no photo).

    The API cannot update a finished travel, so we change the database directly,
    then we send the travel to Neo4j.
    """
    photo = upload_photo(manager, download_photo(travel["photo_page"]))
    travel["media_url"] = [photo["url"]]

    run_sql("travel_db", "travel_db",
            "UPDATE travel SET media_url = ARRAY['" + photo["url"] + "']"
            + " WHERE id = '" + travel["id"] + "'")
    send_travel_event(travel, manager, old_travel["start_date"], old_travel["end_date"])


def create_travel(travel, manager):
    """Creates the travel (with one photo) with the API and saves its id and photo in travel."""
    old_travel = find_travel_by_title(manager, travel["title"])
    if old_travel is not None:
        travel["id"] = old_travel["id"]
        travel["media_url"] = old_travel["media_url"]
        if len(travel["media_url"]) == 0:
            add_photo_to_old_travel(travel, old_travel, manager)
        return

    # the API only accepts future dates, so a past travel is created in the future first
    # (move_travels_to_past() changes its dates later)
    start_in_days = travel["start_in_days"]
    if start_in_days < 0:
        start_in_days = 10
    start, end = make_dates(start_in_days, travel["days"])

    photo = upload_photo(manager, download_photo(travel["photo_page"]))

    status, answer = api_request("POST", "/api/travels", manager["token"], {
        "title": travel["title"],
        "description": make_description(travel),
        "start_date": start,
        "end_date": end,
        "transportation_details": "Flight and local transport included.",
        "price": travel["price"],
        "destinations": [{
            "location": travel["location"],
            "country": travel["country"],
            "description": "Visit the best places of " + travel["location"] + ".",
            "accommodation": "Hotel",
        }],
        "activities": [{"title": "City tour", "description": "Discover the city with a local guide."}],
        "media_ids": [photo["id"]],
    })
    if status != 201:
        raise Exception("Create travel failed for " + travel["title"] + ": " + str(answer))
    travel["id"] = answer["id"]
    travel["media_url"] = answer["media_url"]


def create_travels(users):
    for travel in TRAVELS:
        create_travel(travel, users[travel["manager"]])
    print("Travels ready:", len(TRAVELS))


def move_travels_to_past(users):
    """Changes the dates of the past travels in the database and in Neo4j."""
    for travel in TRAVELS:
        if travel["start_in_days"] >= 0:
            continue

        start, end = make_dates(travel["start_in_days"], travel["days"])

        # 1. travel-service database
        run_sql("travel_db", "travel_db",
                "UPDATE travel SET start_date = '" + start + "', end_date = '" + end + "'"
                + " WHERE id = '" + travel["id"] + "'")

        # 2. recommendation-service (Neo4j)
        send_travel_event(travel, users[travel["manager"]], start, end)
    print("Past travels moved to the past")


# ---------------------------------------------------------------------------
# 3. Bookings
# ---------------------------------------------------------------------------

# (traveler, travel key)
BOOKINGS = [
    # past trips
    ("demo_alice", "P1"), ("demo_alice", "P2"), ("demo_alice", "P3"),
    ("demo_bob", "P3"), ("demo_bob", "P4"), ("demo_bob", "P5"),
    ("demo_chris", "P1"), ("demo_chris", "P4"),
    ("demo_dina", "P2"), ("demo_dina", "P5"),
    # upcoming trips: they make "Morocco Desert" and "Greek Islands" popular
    ("demo_chris", "U8"), ("demo_dina", "U8"), ("demo_chris", "U9"),
]


def get_travel(key):
    for travel in TRAVELS:
        if travel["key"] == key:
            return travel
    raise Exception("Unknown travel key: " + key)


def get_booking_status(user, travel_id):
    status, answer = api_request("POST", "/api/booking/travels/" + travel_id + "/check", user["token"])
    return answer["status"]


def create_booking(user, travel):
    """Creates a COMPLETED booking without PayPal.

    We send the same Kafka message that payment-service sends after a real payment,
    so booking-service saves the booking and tells the recommendation-service.
    """
    if get_booking_status(user, travel["id"]) == "COMPLETED":
        return

    event = {
        "price": str(travel["price"]),
        "travel_id": travel["id"],
        "user_id": user["id"],
        "payment_id": "demo-payment-" + travel["id"][:8] + "-" + user["id"][:8],
    }
    send_kafka_message("booking-events", json.dumps(event), is_map_of_strings=True)

    # wait until booking-service has saved it (max 20 seconds)
    for second in range(20):
        if get_booking_status(user, travel["id"]) == "COMPLETED":
            return
        time.sleep(1)
    raise Exception("Booking was not saved: " + travel["title"])


def create_bookings(users):
    for username, key in BOOKINGS:
        create_booking(users[username], get_travel(key))
    print("Bookings ready:", len(BOOKINGS))


# ------------------------------------------------------------------------------------------
# 4. Feedbacks
# ------------------------------------------------------------------------------------------

# (traveler, travel key, rating, comment) - only for finished travels the traveler booked
FEEDBACKS = [
    ("demo_alice", "P1", 5, "Amazing trip, Japan is wonderful!"),
    ("demo_alice", "P2", 4, "Great food and a very good guide."),
    ("demo_alice", "P3", 1, "Too short and too simple for me."),
    ("demo_bob", "P3", 5, "Perfect weekend in Paris!"),
    ("demo_bob", "P4", 5, "Cheap and fun, great beaches."),
    ("demo_bob", "P5", 2, "Nice city, but too expensive for me."),
    ("demo_chris", "P1", 4, "Very nice, a bit tiring."),
    ("demo_chris", "P4", 3, "OK, but too crowded."),
    ("demo_dina", "P2", 5, "Best food trip ever!"),
    ("demo_dina", "P5", 4, "Rome is beautiful."),
]


def create_feedbacks(users):
    for username, key, rating, comment in FEEDBACKS:
        travel = get_travel(key)
        # the API creates the feedback, or updates it if it already exists
        status, answer = api_request("POST", "/api/feedback/travels/" + travel["id"], users[username]["token"], {
            "rating": rating,
            "comment": comment,
        })
        if status != 200:
            raise Exception("Feedback failed for " + username + " on " + travel["title"] + ": " + str(answer))
    print("Feedbacks ready:", len(FEEDBACKS))


def main():
    print("Demo data: starting...")
    users = create_users()
    create_travels(users)
    move_travels_to_past(users)
    create_bookings(users)
    create_feedbacks(users)

    print()
    print("Done! Open " + BASE_URL + " and log in with one of these users:")
    print("  managers: " + ", ".join(MANAGERS))
    print("  travelers: " + ", ".join(TRAVELERS))
    print("  password for all: " + DEMO_PASSWORD)
    print("Try demo_alice, demo_bob and demo_emma on the Feed page to compare recommendations.")


if __name__ == "__main__":
    main()
