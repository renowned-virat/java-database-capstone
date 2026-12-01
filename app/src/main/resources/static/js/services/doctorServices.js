import { API_BASE_URL } from "../config/config.js";


// Full API endpoint for doctor-related actions
const DOCTOR_API = `${API_BASE_URL}/doctor`;


/*
 * Function: getDoctors
 *
 * Purpose:
 * Fetch the list of all doctors from the API.
 */
export async function getDoctors() {

    try {

        const response = await fetch(DOCTOR_API);
        if (!response.ok) {
            throw new Error(`Failed to fetch doctors (${response.status})`);
        }
        const data = await response.json();

        return data.doctors || [];

    } catch (error) {

        console.error("Error fetching doctors:", error);

        throw error;
    }
}


/*
 * Function: deleteDoctor
 *
 * Purpose:
 * Delete a specific doctor using their ID
 * and authentication token.
 */
export async function deleteDoctor(doctorId, token) {

    try {

        const response = await fetch(
            `${DOCTOR_API}/${doctorId}/${token}`,
            {
                method: "DELETE"
            }
        );

        const data = await response.json();

        return {
            success: response.ok,
            message: data.message
        };

    } catch (error) {

        console.error("Error deleting doctor:", error);

        return {
            success: false,
            message: "Failed to delete doctor."
        };
    }
}


/*
 * Function: saveDoctor
 *
 * Purpose:
 * Create a new doctor using a POST request.
 */
export async function saveDoctor(doctor, token) {

    try {

        const response = await fetch(
            `${DOCTOR_API}/${token}`,
            {
                method: "POST",

                headers: {
                    "Content-Type": "application/json"
                },

                body: JSON.stringify(doctor)
            }
        );

        const data = await response.json();

        return {
            success: response.ok,
            message: data.message
        };

    } catch (error) {

        console.error("Error saving doctor:", error);

        return {
            success: false,
            message: "Failed to save doctor."
        };
    }
}


/*
 * Function: filterDoctors
 *
 * Purpose:
 * Fetch doctors based on name, time,
 * and specialty filtering criteria.
 */
export async function filterDoctors(
    name = "",
    time = "",
    specialty = ""
) {

    try {

        // The backend treats the literal "null" as an unset filter, so blank values are sent as "null".
        const part = value => encodeURIComponent(value && value.trim() ? value : "null");

        const response = await fetch(
            `${DOCTOR_API}/${part(name)}/${part(time)}/${part(specialty)}`
        );


        if (response.ok) {

            const data = await response.json();

            return data;

        }


        console.error(
            "Failed to filter doctors:",
            response.status
        );

        return {
            doctors: []
        };

    } catch (error) {

        console.error(
            "Error filtering doctors:",
            error
        );

        alert(
            "Unable to filter doctors. Please try again."
        );

        return {
            doctors: []
        };
    }
}
