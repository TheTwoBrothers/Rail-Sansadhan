
from datetime import date
import streamlit as st


def render_journey_form():

    with st.container(border=True):

        st.subheader("Plan your connection")
        st.caption("Enter the details of both trains and their interchange station.")

        with st.form("journey_form"):

            col1, col2 = st.columns(2)

            with col1:
                first_train = st.text_input(
                    "First train number",
                    placeholder="e.g. 12556"
                )

                first_date = st.date_input(
                    "First train origin date",
                    value=date.today()
                )

            with col2:
                second_train = st.text_input(
                    "Second train number",
                    placeholder="e.g. 12419"
                )

                second_date = st.date_input(
                    "Second train origin date",
                    value=date.today()
                )

            station = st.text_input(
                "Interchange station code",
                placeholder="e.g. LKO"
            )

            with st.expander("Transfer buffer settings"):

                col3, col4 = st.columns(2)

                with col3:
                    transfer_time = st.number_input(
                        "Walking time (minutes)",
                        min_value=0,
                        max_value=180,
                        value=5
                    )

                with col4:
                    boarding_buffer = st.number_input(
                        "Boarding buffer (minutes)",
                        min_value=0,
                        max_value=60,
                        value=5
                    )

            submitted = st.form_submit_button(
                "Check connection",
                type="primary",
                use_container_width=True
            )

    if not submitted:
        return None

    if not first_train.strip():
        st.error("Enter the first train number.")
        return None

    if not second_train.strip():
        st.error("Enter the second train number.")
        return None

    if not station.strip():
        st.error("Enter the interchange station code.")
        return None

    return {
        "first_train_number": first_train.strip(),
        "second_train_number": second_train.strip(),
        "first_train_date": first_date.isoformat(),
        "second_train_date": second_date.isoformat(),
        "interchange_station_code": station.strip().upper(),
        "transfer_minutes": transfer_time,
        "boarding_buffer_minutes": boarding_buffer
    }
