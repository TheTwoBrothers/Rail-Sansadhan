from intelligence.backend.app.integrations.railcore_client import get_live_train_status
from intelligence.backend.app.services.risk_engine import calculate_margin


def get_station(data, station_code):

    for station in data.get("stations", []):

        if station.get("station_code", "").upper() == station_code.upper():

            if station.get("is_stopping") is False:
                raise ValueError(
                    f"{station_code} is not a stopping station."
                )

            return station

    raise ValueError(
        f"Station {station_code} not found in train route."
    )


def check_connection(request):

    # Fetch first train
    first_train = get_live_train_status(
        request.first_train_number,
        request.first_train_date
    )

    # Fetch second train
    second_train = get_live_train_status(
        request.second_train_number,
        request.second_train_date
    )

    # Check cancellation
    for train in [first_train, second_train]:

        cancellation = train.get("cancellation") or {}

        if cancellation.get("fully_cancelled"):
            raise ValueError(
                f"Train {train.get('train_number')} is cancelled."
            )

    # Get interchange station details
    first_station = get_station(
        first_train,
        request.interchange_station_code
    )

    second_station = get_station(
        second_train,
        request.interchange_station_code
    )

    # Extract timings
    arrival = first_station.get("eta")
    departure = second_station.get("etd")

    if not arrival:
        raise ValueError("First train arrival time unavailable.")

    if not departure:
        raise ValueError("Second train departure time unavailable.")

    # Calculate connection risk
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
            "arrival": arrival,
            "delay_minutes": first_station.get(
                "delay_arrival_minutes"
            ),
            "timing_basis": first_station.get("timing_basis")
        },

        "second_train": {
            "number": request.second_train_number,
            "name": second_train.get("train_name"),
            "departure": departure,
            "delay_minutes": second_station.get(
                "delay_departure_minutes"
            ),
            "timing_basis": second_station.get("timing_basis")
        },

        "interchange_station": request.interchange_station_code,

        "connection_analysis": result,

        "warnings": [],

        "freshness": {
            "first_train": first_train.get("freshness"),
            "second_train": second_train.get("freshness")
        }
    }