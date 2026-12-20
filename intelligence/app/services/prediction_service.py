
from app.schemas.prediction import PredictionRequest, PredictionResponse

from app.services.rule_based_engine import (
    calculate_slack_minutes,
    classify_risk
)


FRESH_DATA_SECONDS = 60
MAX_DATA_AGE_SECONDS = 180

CONFIDENCE_RANK = {
    "LOW": 1,
    "MEDIUM": 2,
    "HIGH": 3
}


def calculate_train_confidence(
    source_confidence: str | None,
    data_age_seconds: int | None
) -> str:

    if data_age_seconds is None:
        return "LOW"

    if data_age_seconds > MAX_DATA_AGE_SECONDS:
        return "LOW"

    if source_confidence is None:
        return "LOW"

    source_confidence = source_confidence.strip().upper()

    if source_confidence not in CONFIDENCE_RANK:
        return "LOW"

    if data_age_seconds > FRESH_DATA_SECONDS:
        if source_confidence == "HIGH":
            return "MEDIUM"

    return source_confidence


def calculate_prediction_confidence(
    request: PredictionRequest
) -> str:

    first_confidence = calculate_train_confidence(
        request.first_train.confidence,
        request.first_train.data_age_seconds
    )

    second_confidence = calculate_train_confidence(
        request.second_train.confidence,
        request.second_train.data_age_seconds
    )

    if CONFIDENCE_RANK[first_confidence] < CONFIDENCE_RANK[second_confidence]:
        return first_confidence

    return second_confidence


def has_usable_data(request: PredictionRequest) -> bool:

    first_age = request.first_train.data_age_seconds
    second_age = request.second_train.data_age_seconds

    if first_age is None or second_age is None:
        return False

    if first_age > MAX_DATA_AGE_SECONDS:
        return False

    if second_age > MAX_DATA_AGE_SECONDS:
        return False

    return True


def predict_connection(
    request: PredictionRequest
) -> PredictionResponse:

    slack_minutes = calculate_slack_minutes(request)

    confidence = calculate_prediction_confidence(request)

    if slack_minutes is None or not has_usable_data(request):
        return PredictionResponse(
            risk_level="UNKNOWN",
            slack_minutes=slack_minutes,
            confidence="LOW"
        )

    risk_level = classify_risk(slack_minutes)

    return PredictionResponse(
        risk_level=risk_level,
        slack_minutes=slack_minutes,
        confidence=confidence
    )
