from datetime import datetime
from zoneinfo import ZoneInfo


def calculate_margin(
    first_arrival,
    second_departure,
    transfer_minutes,
    boarding_buffer_minutes
):

    eta = datetime.fromisoformat(
        first_arrival.replace("Z", "+00:00")
    )

    etd = datetime.fromisoformat(
        second_departure.replace("Z", "+00:00")
    )

    if eta.tzinfo is None:
        eta = eta.replace(tzinfo=ZoneInfo("Asia/Kolkata"))

    if etd.tzinfo is None:
        etd = etd.replace(tzinfo=ZoneInfo("Asia/Kolkata"))

    available_time = (
        etd - eta
    ).total_seconds() / 60

    required_time = (
        transfer_minutes + boarding_buffer_minutes
    )

    margin = available_time - required_time

    if margin < 0:
        risk = "MISSED CONNECTION"
    elif margin < 5:
        risk = "CRITICAL"
    elif margin < 15:
        risk = "HIGH"
    elif margin < 30:
        risk = "MODERATE"
    else:
        risk = "LOW"

    return {
        "available_minutes": round(available_time, 1),
        "required_minutes": required_time,
        "margin_minutes": round(margin, 1),
        "risk_level": risk
    }