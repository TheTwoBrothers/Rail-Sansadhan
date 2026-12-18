
import requests
import streamlit as st

from intelligence.frontend.components.journey_form import render_journey_form
from intelligence.frontend.components.train_status import render_train_status
from intelligence.frontend.components.risk_dashboard import render_risk_dashboard
from intelligence.frontend.components.alerts import render_alerts


st.set_page_config(
    page_title="Rail Connection Monitor",
    page_icon="🚆",
    layout="wide"
)


# --------------------------------
# Application header
# --------------------------------

st.title("🚆 Rail Connection Monitor")

st.caption(
    "Monitor train connections and calculate "
    "your available interchange time."
)


# --------------------------------
# Backend configuration
# --------------------------------

with st.sidebar:

    st.header("Backend settings")

    api_url = st.text_input(
        "FastAPI URL",
        value="http://127.0.0.1:8000"
    ).strip().rstrip("/")

    st.divider()

    try:

        response = requests.get(
            f"{api_url}/health",
            timeout=3
        )

        if response.ok:
            st.success("Backend connected")
        else:
            st.error("Backend is not responding correctly")

    except requests.RequestException:
        st.error("Backend offline")

    st.caption("FastAPI connection status")


# --------------------------------
# Journey input
# --------------------------------

payload = render_journey_form()


# --------------------------------
# Call backend API
# --------------------------------

if payload is not None:

    st.session_state.pop("connection_result", None)

    try:

        with st.spinner(
            "Fetching train information and calculating connection margin..."
        ):

            response = requests.post(
                f"{api_url}/journeys/calculate-margin",
                json=payload,
                timeout=90
            )

        try:
            result = response.json()
        except ValueError:
            result = {"detail": response.text}

        if response.ok:

            st.session_state["connection_result"] = result

            st.success("Connection analysis completed!")

        else:

            st.error(
                f"Backend error ({response.status_code})"
            )

            st.json(result)

    except requests.Timeout:

        st.error(
            "Request timed out. Please try again."
        )

    except requests.RequestException as e:

        st.error(f"Could not connect to backend: {e}")


# --------------------------------
# Display results
# --------------------------------

if "connection_result" in st.session_state:

    result = st.session_state["connection_result"]

    st.divider()

    render_train_status(result)

    st.divider()

    render_risk_dashboard(result)

    st.divider()

    st.subheader("Connection alert")

    render_alerts(result)


# --------------------------------
# Footer
# --------------------------------

st.divider()

st.caption(
    "Rail Connection Monitor | Train information powered by RailCore"
)
