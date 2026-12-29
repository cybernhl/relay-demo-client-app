#!/usr/bin/env python3
"""Fake-service scenario definitions: render/extract/token chaining."""
import json
import pathlib
import sys

sys.path.insert(0, str(pathlib.Path(__file__).resolve().parents[1]))
from app.fake_scenarios import SEQUENCE, extract_values, render  # noqa: E402


def main():
    ids = [s["id"] for s in SEQUENCE]
    assert len(ids) == len(set(ids)) >= 20, ids
    # login step renders credentials; me step carries bearer placeholder
    ctx = {"username": "demo", "password": "demo-pass-123", "run_id": "x"}
    login = next(s for s in SEQUENCE if s["id"] == "login")
    kv = render(login, ctx)
    assert kv["method"] == "POST" and kv["path"] == "/api/v1/auth/login"
    assert kv["body"]["username"] == "demo"
    extract_values(login, {"data": {"access_token": "at_x",
                                     "refresh_token": "rt_x"}}, ctx)
    me = next(s for s in SEQUENCE if s["id"] == "me")
    kv = render(me, ctx)
    assert kv["headers"] == [["Authorization", "Bearer at_x"]], kv
    # negative steps are declared, not accidental
    negatives = {s["id"]: s["expect_status"] for s in SEQUENCE
                 if s["expect_status"] >= 400}
    assert negatives == {"login_wrong": 401, "order_pay_decline": 402,
                         "me_after_logout": 401}, negatives
    # exported JSON stays in sync with the Python definitions
    doc = json.loads((pathlib.Path(__file__).resolve().parents[1]
                      / "scenarios" / "fake-service.json").read_text())
    assert [s["id"] for s in doc["steps"]] == ids
    print(f"ok fake-scenarios ({len(ids)} steps, token chaining, negatives)")


if __name__ == "__main__":
    main()
