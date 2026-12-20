
from datetime import datetime, timedelta, timezone

from app.schemas.prediction import (
    PredictionRequest,
    FirstTrainFeatures,
    SecondTrainFeatures
)

from app.services.prediction_service import predict_connection


def create_request(
    departure_minutes,
    first_age=20,
    second_age=20,
    first_confidence="HIGH",
    second_confidence="HIGH"
):

    now = datetime(2026, 12, 19, 10, 0, tzinfo=timezone.utc)

    return PredictionRequest(
        prediction_time=now,
        interchange_station_code="LKO",
        minimum_transfer_minutes=15,

        first_train=FirstTrainFeatures(
            estimated_arrival=now + timedelta(minutes=30),
            data_age_seconds=first_age,
            confidence=first_confidence
        ),

        second_train=SecondTrainFeatures(
            estimated_departure=now + timedelta(
                minutes=departure_minutes
            ),
            data_age_seconds=second_age,
            confidence=second_confidence
        )
    )


def test_safe_connection():

    request = create_request(90)

    result = predict_connection(request)

    assert result.risk_level == "SAFE"
    assert result.slack_minutes == 45
    assert result.confidence == "HIGH"


def test_at_risk_connection():

    request = create_request(60)

    result = predict_connection(request)

    assert result.risk_level == "AT_RISK"
    assert result.slack_minutes == 15


def test_critical_connection():

    request = create_request(40)

    result = predict_connection(request)

    assert result.risk_level == "CRITICAL"
    assert result.slack_minutes == -5


def test_stale_data():

    request = create_request(90, first_age=200)

    result = predict_connection(request)

    assert result.risk_level == "UNKNOWN"
    assert result.confidence == "LOW"


def test_medium_confidence():

    request = create_request(90, first_age=90)

    result = predict_connection(request)

    assert result.risk_level == "SAFE"
    assert result.confidence == "MEDIUM"


def test_low_source_confidence():

    request = create_request(
        90,
        first_confidence="LOW"
    )

    result = predict_connection(request)

    assert result.risk_level == "SAFE"
    assert result.confidence == "LOW"
