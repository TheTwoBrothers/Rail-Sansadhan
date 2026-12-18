from datetime import date
from pydantic import BaseModel, Field


class ConnectionCheckRequest(BaseModel):

    first_train_number: str
    second_train_number: str

    first_train_date: date
    second_train_date: date

    interchange_station_code: str

    transfer_minutes: int = Field(default=5, ge=0)
    boarding_buffer_minutes: int = Field(default=5, ge=0)