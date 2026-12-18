from fastapi import APIRouter, HTTPException

from intelligence.backend.app.schemas.journey import ConnectionCheckRequest
from intelligence.backend.app.services.connection_service import check_connection
from intelligence.backend.app.integrations.railcore_client import RailCoreAPIError


router = APIRouter(prefix="/journeys", tags=["Journeys"])


@router.post("/calculate-margin")
def calculate_connection(request: ConnectionCheckRequest):

    try:
        return check_connection(request)

    except RailCoreAPIError as e:

        raise HTTPException(
            status_code=e.http_status,
            detail={
                "message": str(e),
                "railcore_status": e.railcore_status,
                "error_code": e.error_code,
                "request_id": e.request_id
            }
        )

    except ValueError as e:
        raise HTTPException(status_code=422, detail=str(e))