
from app.services.rule_based_engine import (
    calculate_slack_minutes,
    classify_risk
)


def test_safe_connection():
    assert classify_risk(30) == "SAFE"


def test_at_risk_connection():
    assert classify_risk(20) == "AT_RISK"


def test_critical_connection():
    assert classify_risk(5) == "CRITICAL"


def test_missed_connection():
    assert classify_risk(-10) == "CRITICAL"


def test_unknown_connection():
    assert classify_risk(None) == "UNKNOWN"
