from math import floor

from app.schemas.prediction import PredictionRequest

SAFE_THRESHOLD = 30
AT_RISK_THRESHOLD = 10


def calculate_slack_minutes(request: PredictionRequest) -> int | None:
    arrival = request.first_train.estimated_arrival
    departure = request.second_train.estimated_departure

    if arrival is None or departure is None:
        return None

    if arrival.utcoffset() is None or departure.utcoffset() is None:
        return None

    available_minutes = floor((departure-arrival).total_seconds() / 60)

    slack_minutes = available_minutes - request.minimum_transfer_minutes

    return slack_minutes

def classify_risk(slack_minutes: int | None) -> str:

    if slack_minutes is None:
        return "UNKNOWN"

    if slack_minutes >= SAFE_THRESHOLD:
        return "SAFE"

    if slack_minutes >= AT_RISK_THRESHOLD:
        return "AT_RISK"

    return "CRITICAL"