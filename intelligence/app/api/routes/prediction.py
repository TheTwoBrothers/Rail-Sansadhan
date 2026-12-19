
from fastapi import APIRouter

from app.schemas.prediction import (
    PredictionRequest,
    PredictionResponse
)

from app.services.prediction_service import predict_connection


router = APIRouter(
    prefix="/api/v1",
    tags=["Prediction"]
)


@router.post(
    "/predict",
    response_model=PredictionResponse,
    response_model_by_alias=True
)
def predict(request: PredictionRequest) -> PredictionResponse:

    result = predict_connection(request)

    return result
