"""Bookings and payments belong to the signed-in user, and no account can skip the password check."""
from types import SimpleNamespace
from unittest.mock import MagicMock

import pytest
from fastapi.testclient import TestClient
from supabase_auth.errors import AuthApiError

from app.api.v1 import dependencies
from app.api.v1.endpoints import payments
from app.main import app
from app.services import appointment_service, auth_service

BOOKING = {
    "user_id": "someone-else", "product_name": "Nintendo Switch", "estimated_price": 100,
    "service_type": "pickup", "appointment_date": "2026-12-30", "appointment_time": "10:00",
    "address": "1 Test Road", "city": "Nagpur",
}


@pytest.fixture
def db(monkeypatch):
    """A fake Supabase client that accepts the token 'good' as user u1 and rejects everything else."""
    fake = MagicMock()

    def get_user(token):
        if token != "good":
            raise ValueError("bad token")
        return SimpleNamespace(user=SimpleNamespace(id="u1", email="u1@example.com", user_metadata={}))

    fake.auth.get_user.side_effect = get_user
    for module in (dependencies, payments, appointment_service, auth_service):
        monkeypatch.setattr(module, "supabase", fake)
    return fake


client = TestClient(app)
AUTH = {"Authorization": "Bearer good"}


@pytest.mark.parametrize("headers", [{}, {"Authorization": "Bearer dummy_token_xyz"}])
def test_bookings_need_a_valid_token(db, headers):
    assert client.get("/api/v1/appointments/", headers=headers).status_code in (401, 403)
    assert client.post("/api/v1/appointments/", json=BOOKING, headers=headers).status_code in (401, 403)


def test_list_is_filtered_to_the_signed_in_user(db):
    query = db.table.return_value.select.return_value.eq
    query.return_value.order.return_value.execute.return_value.data = []
    assert client.get("/api/v1/appointments/", headers=AUTH).status_code == 200
    query.assert_called_once_with("user_id", "u1")


def test_booking_owner_comes_from_the_token_not_the_body(db):
    db.table.return_value.insert.return_value.execute.return_value.data = []
    assert client.post("/api/v1/appointments/", json=BOOKING, headers=AUTH).status_code == 200
    assert db.table.return_value.insert.call_args.args[0]["user_id"] == "u1"


def test_cannot_complete_someone_elses_booking(db):
    update = db.table.return_value.update.return_value.eq.return_value.eq.return_value
    update.execute.return_value.data = []
    body = {"appointment_id": "not-mine", "razorpay_order_id": "order_1"}
    assert client.post("/api/v1/payments/verify", json=body, headers=AUTH).status_code == 404


def test_wrong_password_is_rejected(db):
    db.auth.sign_in_with_password.side_effect = AuthApiError("Invalid login credentials", 400, "invalid_credentials")
    body = {"email": "abhyudayaaware.23@stvincentngp.edu.in", "password": "wrong"}
    assert client.post("/api/v1/auth/login", json=body).json()["success"] is False


def test_estimate_uses_lowest_metal_content(db):
    data = client.post("/api/v1/estimate/", json={"product": "Nintendo Switch"}).json()["data"]
    priced = [m["estimated_value"] for m in data["metal_valuation"].values() if "estimated_value" in m]
    assert data["calculation_method"] == "minimum"
    assert data["estimated_total_value_inr"] == pytest.approx(sum(priced), abs=0.1)
