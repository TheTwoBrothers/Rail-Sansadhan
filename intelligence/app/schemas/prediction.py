
from datetime import datetime
from typing import Literal

from pydantic import BaseModel, ConfigDict, Field


def to_camel(string: str) -> str:
    words = string.split("_")
    return words[0] + "".join(word.capitalize() for word in words[1:])


class APIModel(BaseModel):
    model_config = ConfigDict(
        alias_generator=to_camel,
        populate_by_name=True,
        extra="forbid"
    )


class FirstTrainFeatures(APIModel):
    train_number: str | None = None
    train_type: str | None = None
    current_station_code: str | None = None
    current_delay_minutes: int | None = None
    remaining_distance_km: float | None = Field(default=None, ge=0)
    remaining_stops: int | None = Field(default=None, ge=0)
    scheduled_arrival: datetime | None = None
    estimated_arrival: datetime | None = None
    data_age_seconds: int | None = Field(default=None, ge=0)
    confidence: str | None = None
    recent_stop_delays: list[int] | None = None


class SecondTrainFeatures(APIModel):
    train_number: str | None = None
    train_type: str | None = None
    current_delay_minutes: int | None = None
    remaining_distance_km: float | None = Field(default=None, ge=0)
    remaining_stops: int | None = Field(default=None, ge=0)
    scheduled_departure: datetime | None = None
    estimated_departure: datetime | None = None
    data_age_seconds: int | None = Field(default=None, ge=0)
    confidence: str | None = None
    recent_stop_delays: list[int] | None = None


class WeatherFeatures(APIModel):
    visibility_meters: float | None = Field(default=None, ge=0)
    temperature_celsius: float | None = None
    rainfall_mm: float | None = Field(default=None, ge=0)


class PredictionRequest(APIModel):
    prediction_time: datetime
    interchange_station_code: str
    minimum_transfer_minutes: int = Field(ge=0)

    first_train: FirstTrainFeatures
    second_train: SecondTrainFeatures
    weather: WeatherFeatures | None = None


class PredictionResponse(APIModel):
    risk_level: Literal["SAFE", "AT_RISK", "CRITICAL", "UNKNOWN"]
    slack_minutes: int | None
    confidence: str
