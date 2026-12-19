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
import ssl
import subprocess
import urllib.error
import urllib.request

# ---------------------------------------------------------------------------
# Settings
# ---------------------------------------------------------------------------

# the frontend nginx sends /api/... to the api-gateway
BASE_URL = "https://localhost:8080"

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


def send_kafka_message(topic, message, type_header=None):
    """Sends one message to a Kafka topic, using the tool inside the kafka container."""
    command = ["docker", "exec", "-i", "kafka", "/opt/kafka/bin/kafka-console-producer.sh",
               "--bootstrap-server", "localhost:9092", "--topic", topic]
    line = message

    # some services read JSON with type information in a Kafka header
    if type_header is not None:
        command += ["--property", "parse.headers=true"]
        line = "__TypeId__:" + type_header + "\t" + message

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


def main():
    print("Demo data: starting...")
    users = create_users()


if __name__ == "__main__":
    main()
