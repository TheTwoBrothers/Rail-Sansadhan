
from datetime import datetime
import streamlit as st


def format_time(value):

    if not value:
        return "Not available"

    try:
        dt = datetime.fromisoformat(
            value.replace("Z", "+00:00")
        )

        return dt.strftime("%d %b %Y, %I:%M %p")

    except (ValueError, TypeError):
        return str(value)


def render_train_status(data):

    first = data["first_train"]
    second = data["second_train"]

    st.subheader("Train information")

    col1, col2 = st.columns(2)

    with col1:

        with st.container(border=True):

            st.markdown("### 🚆 First train")

            st.write(first.get("name") or "Train 1")
            st.caption(f"Train No: {first['number']}")

            st.metric(
                "Expected arrival",
                format_time(first.get("arrival"))
            )

            delay = first.get("delay_minutes")

            st.metric(
                "Arrival delay",
                f"{delay} minutes" if delay is not None else "Unavailable"
            )

            st.caption(
                f"Timing basis: {first.get('timing_basis') or 'Unknown'}"
            )

    with col2:

        with st.container(border=True):

            st.markdown("### 🚆 Second train")

            st.write(second.get("name") or "Train 2")
            st.caption(f"Train No: {second['number']}")

            st.metric(
                "Expected departure",
                format_time(second.get("departure"))
            )

            delay = second.get("delay_minutes")

            st.metric(
                "Departure delay",
                f"{delay} minutes" if delay is not None else "Unavailable"
            )

            st.caption(
                f"Timing basis: {second.get('timing_basis') or 'Unknown'}"
            )
