
from fastapi import FastAPI

from app.api.routes.prediction import router as prediction_router


app = FastAPI(
    title="Fog Mode Prediction Service",
    description="Train connection risk prediction API",
    version="1.0.0"
)


app.include_router(prediction_router)


@app.get("/health")
def health_check():
    return {
        "status": "Server is running"
    }


@app.get("/")
def home():
    return {
        "message": "Welcome to Fog Mode Prediction Service"
    }
