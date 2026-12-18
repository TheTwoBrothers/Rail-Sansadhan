from fastapi import FastAPI

from intelligence.backend.app.api.routes.journeys import router as journey_router


app = FastAPI(
    title="Rail Connection Alert System",
    description="Smart train connection monitoring and alerts"
)

app.include_router(journey_router)


@app.get("/health")
def health():
    return {"status": "running"}