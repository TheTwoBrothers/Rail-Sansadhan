
import streamlit as st


def render_risk_dashboard(data):

    analysis = data["connection_analysis"]

    st.subheader("Connection analysis")

    col1, col2, col3 = st.columns(3)

    with col1:
        st.metric(
            "Available transfer time",
            f"{analysis['available_minutes']} min"
        )

    with col2:
        st.metric(
            "Required buffer",
            f"{analysis['required_minutes']} min"
        )

    with col3:
        st.metric(
            "Remaining margin",
            f"{analysis['margin_minutes']} min"
        )

    st.divider()

    risk = analysis["risk_level"]

    col1, col2 = st.columns(2)

    with col1:
        st.metric("Connection risk", risk)

    with col2:
        st.metric(
            "Interchange station",
            data["interchange_station"]
        )
