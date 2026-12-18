
import streamlit as st


def render_alerts(data):

    analysis = data["connection_analysis"]

    risk = analysis["risk_level"]
    margin = analysis["margin_minutes"]

    if risk == "MISSED CONNECTION":

        st.error(
            f"Connection likely missed. "
            f"Your margin is {margin} minutes."
        )

    elif risk == "CRITICAL":

        st.error(
            f"Critical connection risk! "
            f"Only {margin} minutes remain."
        )

    elif risk == "HIGH":

        st.warning(
            f"High connection risk. "
            f"Your remaining margin is {margin} minutes."
        )

    elif risk == "MODERATE":

        st.warning(
            f"Moderate connection risk. "
            f"Your margin is {margin} minutes."
        )

    else:

        st.success(
            f"Your connection currently has a "
            f"{margin}-minute margin."
        )

    for warning in data.get("warnings", []):
        st.info(warning)
