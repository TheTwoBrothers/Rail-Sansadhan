
from fastapi.testclient import TestClient

from app.main import app


client = TestClient(app)


def test_prediction_api():

    payload = {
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

    response = client.post("/api/v1/predict", json=payload)

    assert response.status_code == 200

    result = response.json()

    assert result["riskLevel"] == "AT_RISK"
    assert result["slackMinutes"] == 25
    assert result["confidence"] == "HIGH"

    assert set(result.keys()) == {
        "riskLevel",
        "slackMinutes",
        "confidence"
    }


def test_health_api():

    response = client.get("/health")

    assert response.status_code == 200

    assert response.json() == {
        "status": "Server is running"
    }


def test_invalid_prediction_request():

    response = client.post(
        "/api/v1/predict",
        json={"interchangeStationCode": "LKO"}
    )

    assert response.status_code == 422
