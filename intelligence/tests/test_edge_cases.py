
import pytest

from datetime import datetime, timedelta, timezone

from app.schemas.prediction import (
    PredictionRequest,
    FirstTrainFeatures,
    SecondTrainFeatures
)

from app.services.prediction_service import predict_connection
from app.services.rule_based_engine import classify_risk


def create_request(
    arrival=None,
    departure=None,
    first_age=20,
    second_age=20,
    first_confidence="HIGH",
    second_confidence="HIGH"
):

    now = datetime(2026, 12, 20, 10, 0, tzinfo=timezone.utc)

    return PredictionRequest(
        prediction_time=now,
        interchange_station_code="LKO",
        minimum_transfer_minutes=15,

        first_train=FirstTrainFeatures(
            estimated_arrival=arrival,
            data_age_seconds=first_age,
            confidence=first_confidence
        ),

        second_train=SecondTrainFeatures(
            estimated_departure=departure,
            data_age_seconds=second_age,
            confidence=second_confidence
        )
    )


def test_missing_first_train_arrival():

    now = datetime(2026, 12, 20, 10, 0, tzinfo=timezone.utc)

    request = create_request(
        arrival=None,
        departure=now + timedelta(minutes=60)
    )

    result = predict_connection(request)

    assert result.risk_level == "UNKNOWN"
    assert result.slack_minutes is None
    assert result.confidence == "LOW"


def test_missing_second_train_departure():

    now = datetime(2026, 12, 20, 10, 0, tzinfo=timezone.utc)

    request = create_request(
        arrival=now + timedelta(minutes=30),
        departure=None
    )

    result = predict_connection(request)

    assert result.risk_level == "UNKNOWN"
    assert result.slack_minutes is None
    assert result.confidence == "LOW"


def test_missing_first_train_data_age():

    now = datetime(2026, 12, 20, 10, 0, tzinfo=timezone.utc)

    request = create_request(
        arrival=now + timedelta(minutes=30),
        departure=now + timedelta(minutes=90),
        first_age=None
    )

    result = predict_connection(request)

    assert result.risk_level == "UNKNOWN"
    assert result.confidence == "LOW"


def test_second_train_stale_data():

    now = datetime(2026, 12, 20, 10, 0, tzinfo=timezone.utc)

    request = create_request(
        arrival=now + timedelta(minutes=30),
        departure=now + timedelta(minutes=90),
        second_age=200
    )

    result = predict_connection(request)

    assert result.risk_level == "UNKNOWN"
    assert result.confidence == "LOW"


def test_naive_datetime():

    now = datetime(2026, 12, 20, 10, 0)

    request = create_request(
        arrival=now,
        departure=now + timedelta(minutes=60)
    )

    result = predict_connection(request)

    assert result.risk_level == "UNKNOWN"
    assert result.slack_minutes is None
    assert result.confidence == "LOW"


def test_low_source_confidence():

    now = datetime(2026, 12, 20, 10, 0, tzinfo=timezone.utc)

    request = create_request(
        arrival=now + timedelta(minutes=30),
        departure=now + timedelta(minutes=90),
        first_confidence="LOW"
    )

    result = predict_connection(request)

    assert result.risk_level == "SAFE"
    assert result.slack_minutes == 45
    assert result.confidence == "LOW"


@pytest.mark.parametrize(
    "slack, expected",
    [
        (-10, "CRITICAL"),
        (0, "CRITICAL"),
        (9, "CRITICAL"),
        (10, "AT_RISK"),
        (20, "AT_RISK"),
        (29, "AT_RISK"),
        (30, "SAFE"),
        (45, "SAFE")
    ]
)
def test_risk_boundaries(slack, expected):

    assert classify_risk(slack) == expected
