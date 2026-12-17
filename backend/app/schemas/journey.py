from datetime import date
from pydantic import BaseModel, Field


class ConnectionCheckRequest(BaseModel):
    first_train_number: str = Field(min_length=4, max_length=6)
    second_train_number: str = Field(min_length=4, max_length=6)

    journey_date: date
    second_train_date: date | None = None

    interchange_station: str = Field(min_length=2, max_length=10)

    transfer_minutes: int = Field(default=5, ge=0, le=180)
    boarding_buffer_minutes: int = Field(default=5, ge=0, le=60)