"""End-to-end smoke test of the running Docker Compose stack, through the API gateway only.

Needs BOOTSTRAP_ADMIN_EMAIL and BOOTSTRAP_ADMIN_PASSWORD, the same values the stack was started
with. Activation and reset tokens are read from the logged e-mails, with "docker compose logs".
"""
import json
import os
import re
import subprocess
import time
import urllib.error
import urllib.parse
import urllib.request
import uuid

BASE = os.environ.get("GATEWAY_URL", "http://localhost:8080")


def call(method, path, body=None, token=None, headers=None):
    headers = {"Content-Type": "application/json", **(headers or {})}
    if token:
        headers["Authorization"] = f"Bearer {token}"
    data = None if body is None else json.dumps(body).encode()
    for _ in range(10):
        request = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
        try:
            with urllib.request.urlopen(request, timeout=30) as response:
                status, raw = response.status, response.read()
        except urllib.error.HTTPError as error:
            status, raw = error.code, error.read()
        except OSError:
            status, raw = 0, b""
        if status != 429:  # the gateway rate-limits login
            break
        time.sleep(1)
    try:
        return status, json.loads(raw) if raw else {}
    except ValueError:
        return status, {}


def expect(label, expected, result):
    status, body = result
    if status != expected:
        raise SystemExit(f"FAIL {label}: expected {expected}, got {status} {body}")
    print(f"ok   {label} ({status})")
    return body.get("data")


def wait_for(label, attempt, timeout=300):
    end = time.time() + timeout
    while time.time() < end:
        value = attempt()
        if value:
            print(f"ok   {label}")
            return value
        time.sleep(3)
    raise SystemExit(f"FAIL {label}: still waiting after {timeout}s")


def login(email, password):
    status, body = call("POST", "/api/v1/auth/login", {"email": email, "password": password})
    return body["data"]["token"] if status == 200 else None


def mailed_token(email, subject_word):
    logs = subprocess.run(["docker", "compose", "logs", "--no-color", "notification-service"],
                          capture_output=True, text=True, encoding="utf-8", errors="replace").stdout
    for line in reversed(logs.splitlines()):
        if email in line and subject_word in line.lower():
            found = re.search(r"token: ([\w.-]+)", line)
            if found:
                return found.group(1)
    return None


admin_email = os.environ["BOOTSTRAP_ADMIN_EMAIL"]
admin_password = os.environ["BOOTSTRAP_ADMIN_PASSWORD"]
run = uuid.uuid4().hex[:8]

admin = wait_for("administrator can log in", lambda: login(admin_email, admin_password))
wait_for("catalog answers anonymously", lambda: call("GET", "/api/v1/catalog/categories")[0] == 200)
wait_for("orders answer", lambda: call("GET", "/api/v1/orders", token=admin)[0] == 200)
wait_for("customers are routed", lambda: call("GET", "/api/v1/customers/999999", token=admin)[0] == 404)
admin_id = expect("current user", 200, call("GET", "/api/v1/auth/me", token=admin))["id"]

category = expect("create a category", 201,
                  call("POST", "/api/v1/catalog/categories", {"categoryName": f"Books {run}"}, admin))
product = expect("create a product", 201, call(
    "POST", "/api/v1/catalog/products",
    {"productName": f"Clean Code {run}", "unitPrice": 39.90, "categoryId": category["id"]}, admin))
customer = expect("create a customer", 201, call(
    "POST", "/api/v1/customers",
    {"userId": admin_id, "firstName": "Ada", "lastName": "Lovelace", "telephone": "+1234567890",
     "email": f"ada.{run}@example.com", "address": "1 Main St"}, admin))

order_request = {"customerId": customer["id"], "productId": product["id"], "quantity": 3}
key = {"Idempotency-Key": run}


def first_order():
    status, body = call("POST", "/api/v1/orders", order_request, admin, key)
    if status == 201:
        return body["data"]
    # Just after startup, order-service may not have received the other services from Eureka yet.
    if status == 400 and "unavailable" in body.get("message", ""):
        return None
    raise SystemExit(f"FAIL create an order: got {status} {body}")


order = wait_for("create an order", first_order, 120)
if float(order["total"]) != 119.70:
    raise SystemExit(f"FAIL order total: {order['total']}")
replay = expect("replay the same key", 201, call("POST", "/api/v1/orders", order_request, admin, key))
assert replay["id"] == order["id"]
expect("reuse the key for another order", 400,
       call("POST", "/api/v1/orders", {**order_request, "quantity": 1}, admin, key))
wait_for("order is confirmed through Kafka", lambda: (call(
    "GET", f"/api/v1/orders/{order['id']}", token=admin)[1].get("data") or {}).get("status") == "CONFIRMED", 90)
expect("unknown product", 404, call("POST", "/api/v1/orders", {**order_request, "productId": 999999}, admin,
                                    {"Idempotency-Key": run + "-404"}))

email, password = f"bob.{run}@example.com", "Str0ng-passw0rd"
expect("register", 201, call("POST", "/api/v1/auth/register",
                             {"firstName": "Bob", "lastName": "Martin", "email": email, "password": password}))
activation = wait_for("activation e-mail is logged", lambda: mailed_token(email, "activate"), 90)
expect("activate the account", 200, call("GET", "/api/v1/auth/activate-account?token="
                                         + urllib.parse.quote(activation)))
bob = wait_for("second user can log in", lambda: login(email, password), 30)
expect("another user's customer", 403, call("GET", f"/api/v1/customers/{customer['id']}", token=bob))
expect("another user's order", 403, call("GET", f"/api/v1/orders/{order['id']}", token=bob))
expect("order for another user's customer", 403,
       call("POST", "/api/v1/orders", order_request, bob, key))
expect("write to the catalog without the role", 403,
       call("POST", "/api/v1/catalog/categories", {"categoryName": "Nope"}, bob))

expect("forgot password without a token", 200, call("POST", "/api/v1/auth/forgot-password", {"email": email}))
reset = wait_for("reset e-mail is logged", lambda: mailed_token(email, "reset"), 90)
time.sleep(2)
expect("reset the password", 200, call("POST", "/api/v1/auth/reset-password",
                                       {"token": reset, "newPassword": password + "-2"}))
expect("token issued before the reset", 401, call("GET", "/api/v1/orders", token=bob))

expect("logout", 200, call("POST", "/api/v1/auth/logout", token=admin))
expect("token used after logout", 401, call("GET", "/api/v1/orders", token=admin))
print("All checks passed")
