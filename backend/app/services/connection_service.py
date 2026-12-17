from backend.app.integrations.railcore_client import get_live_train_status
from backend.app.services.risk_engine import calculate_margin


def get_station(data, station_code):

    for station in data.get("stations", []):

        if station.get("station_code", "").upper() == station_code.upper():
            return station

    raise ValueError(
        f"Station {station_code} not found in train route."
    )


def check_connection(request):

    first_date = request.journey_date

    second_date = request.second_train_date or first_date

    first_train = get_live_train_status(
        request.first_train_number,
        first_date
    )

    second_train = get_live_train_status(
        request.second_train_number,
        second_date
    )

    if first_train.get("cancellation", {}).get("status") == "CANCELLED":
        raise ValueError("First train is cancelled.")

    if second_train.get("cancellation", {}).get("status") == "CANCELLED":
        raise ValueError("Second train is cancelled.")

    first_station = get_station(
        first_train,
        request.interchange_station
    )

    second_station = get_station(
        second_train,
        request.interchange_station
    )

    arrival = first_station.get("eta")
    departure = second_station.get("etd")

    if not arrival:
        raise ValueError("Expected arrival time is unavailable.")

    if not departure:
        raise ValueError("Expected departure time is unavailable.")

    result = calculate_margin(
        arrival,
        departure,
        request.transfer_minutes,
        request.boarding_buffer_minutes
    )

    return {
        "first_train": {
            "number": request.first_train_number,
            "name": first_train.get("train_name"),
            "expected_arrival": arrival,
            "timing_basis": first_station.get("timing_basis")
        },
        "second_train": {
            "number": request.second_train_number,
            "name": second_train.get("train_name"),
            "expected_departure": departure,
            "timing_basis": second_station.get("timing_basis")
        },
        "interchange_station": request.interchange_station,
        "connection_analysis": result,
        "first_train_freshness": first_train.get("freshness"),
        "second_train_freshness": second_train.get("freshness")
    }