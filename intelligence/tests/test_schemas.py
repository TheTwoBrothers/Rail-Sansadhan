
import pytest

from pydantic import ValidationError

from app.schemas.prediction import (
    PredictionRequest,
    PredictionResponse
)


@pytest.fixture
def valid_request():
    return {
        "predictionTime": "2026-12-19T15:00:00Z",
        "interchangeStationCode": "LKO",
        "minimumTransferMinutes": 15,

        "firstTrain": {
            "trainNumber": "12301",
            "trainType": "EXPRESS",
            "currentStationCode": "CNB",
            "currentDelayMinutes": 20,
            "remainingDistanceKm": 80.5,
            "remainingStops": 3,
            "scheduledArrival": "2026-12-19T15:30:00Z",
            "estimatedArrival": "2026-12-19T15:50:00Z",
            "dataAgeSeconds": 30,
            "confidence": "HIGH",
            "recentStopDelays": [5, 10, 15]
        },

        "secondTrain": {
            "trainNumber": "12302",
            "trainType": "SUPERFAST",
            "currentDelayMinutes": 0,
            "remainingDistanceKm": 120.0,
            "remainingStops": 4,
            "scheduledDeparture": "2026-12-19T16:30:00Z",
            "estimatedDeparture": "2026-12-19T16:30:00Z",
            "dataAgeSeconds": 20,
            "confidence": "HIGH",
            "recentStopDelays": [0, 0, 0]
        },

        "weather": {
            "visibilityMeters": 1500.0,
            "temperatureCelsius": 24.0,
            "rainfallMm": 0.0
        }
    }


def test_valid_request(valid_request):
    request = PredictionRequest.model_validate(valid_request)

    assert request.interchange_station_code == "LKO"
    assert request.minimum_transfer_minutes == 15
    assert request.first_train.train_number == "12301"
    assert request.second_train.train_number == "12302"


def test_camel_case_aliases(valid_request):
    request = PredictionRequest.model_validate(valid_request)

    result = request.model_dump(by_alias=True)

    assert "predictionTime" in result
    assert "interchangeStationCode" in result
    assert "firstTrain" in result
    assert "secondTrain" in result
    assert "recentStopDelays" in result["firstTrain"]


def test_datetime_validation(valid_request):
    request = PredictionRequest.model_validate(valid_request)

    assert request.prediction_time.year == 2026
    assert request.first_train.estimated_arrival is not None
    assert request.second_train.estimated_departure is not None


def test_optional_weather(valid_request):
    valid_request.pop("weather")

    request = PredictionRequest.model_validate(valid_request)

    assert request.weather is None


def test_optional_train_features(valid_request):
    valid_request["firstTrain"]["currentDelayMinutes"] = None
    valid_request["firstTrain"]["remainingStops"] = None

    request = PredictionRequest.model_validate(valid_request)

    assert request.first_train.current_delay_minutes is None
    assert request.first_train.remaining_stops is None


def test_negative_transfer_time(valid_request):
    valid_request["minimumTransferMinutes"] = -5

    with pytest.raises(ValidationError):
        PredictionRequest.model_validate(valid_request)


def test_negative_distance(valid_request):
    valid_request["firstTrain"]["remainingDistanceKm"] = -10

    with pytest.raises(ValidationError):
        PredictionRequest.model_validate(valid_request)


def test_missing_required_field(valid_request):
    valid_request.pop("interchangeStationCode")

    with pytest.raises(ValidationError):
        PredictionRequest.model_validate(valid_request)


def test_unexpected_field(valid_request):
    valid_request["unexpectedField"] = "test"

    with pytest.raises(ValidationError):
        PredictionRequest.model_validate(valid_request)


@pytest.mark.parametrize(
    "risk_level",
    ["SAFE", "AT_RISK", "CRITICAL", "UNKNOWN"]
)
def test_valid_response(risk_level):
    response = PredictionResponse(
        risk_level=risk_level,
        slack_minutes=30,
        confidence="HIGH"
    )

    result = response.model_dump(by_alias=True)

    assert result["riskLevel"] == risk_level
    assert result["slackMinutes"] == 30
    assert result["confidence"] == "HIGH"


def test_invalid_risk_level():
    with pytest.raises(ValidationError):
        PredictionResponse(
            risk_level="DANGER",
            slack_minutes=10,
            confidence="HIGH"
        )


def test_response_with_unknown_slack():
    response = PredictionResponse(
        risk_level="UNKNOWN",
        slack_minutes=None,
        confidence="LOW"
    )

    assert response.slack_minutes is None
