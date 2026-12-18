import requests

from intelligence.backend.app.core.config import settings


class RailCoreAPIError(Exception):

    def __init__(
        self,
        message,
        http_status=502,
        railcore_status=None,
        error_code=None,
        request_id=None
    ):
        super().__init__(message)

        self.http_status = http_status
        self.railcore_status = railcore_status
        self.error_code = error_code
        self.request_id = request_id


def get_live_train_status(train_number, run_date):

    url = (
        f"{settings.railcore_base_url}"
        f"/trains/{train_number}/live"
    )

    headers = {
        "X-RailCore-Key": settings.railcore_key
    }

    params = {
        "date": run_date.isoformat()
    }

    try:
        response = requests.get(
            url,
            headers=headers,
            params=params,
            timeout=settings.railcore_timeout
        )

    except requests.RequestException as e:
        raise RailCoreAPIError(
            message=f"Network error: {str(e)}"
        ) from e

    try:
        result = response.json()
    except ValueError:
        raise RailCoreAPIError(
            message="RailCore returned an invalid JSON response.",
            railcore_status=response.status_code
        )

    error = result.get("error") or {}
    meta = result.get("meta") or {}

    request_id = (
        meta.get("request_id")
        or response.headers.get("X-RailCore-Request-ID")
    )

    if not response.ok or not result.get("success"):

        upstream_status = response.status_code

        raise RailCoreAPIError(
            message=error.get("message", "RailCore request failed."),
            http_status=(
                upstream_status
                if 400 <= upstream_status < 500
                else 502
            ),
            railcore_status=upstream_status,
            error_code=error.get("code"),
            request_id=request_id
        )

    data = result.get("data")

    if not isinstance(data, dict):
        raise RailCoreAPIError(
            message="RailCore returned an invalid data structure.",
            request_id=request_id
        )

    return data