import { openModal } from "../components/modals.js";
import { API_BASE_URL } from "../config/config.js";


// Admin and Doctor login API endpoints
const ADMIN_API = `${API_BASE_URL}/admin/login`;
const DOCTOR_API = `${API_BASE_URL}/doctor/login`;


// Run after the page has loaded
window.onload = function () {

    // Select Admin Login button
    const adminLoginButton =
        document.getElementById("adminLogin");

    // Select Doctor Login button
    const doctorLoginButton =
        document.getElementById("doctorLogin");


    // Admin Login
    if (adminLoginButton) {

        adminLoginButton.addEventListener("click", () => {
            openModal("adminLogin");
        });

    }


    // Doctor Login
    if (doctorLoginButton) {

        doctorLoginButton.addEventListener("click", () => {
            openModal("doctorLogin");
        });

    }

};


/*
 * Admin Login Handler
 *
 * This function is called when the admin
 * submits the login form.
 */
window.adminLoginHandler = async function () {

    // Get username and password
    const username =
        document.getElementById("username").value;

    const password =
        document.getElementById("password").value;


    // Create admin login object
    const admin = {
        username: username,
        password: password
    };


    try {

        // Send login request
        const response = await fetch(ADMIN_API, {
            method: "POST",

            headers: {
                "Content-Type": "application/json"
            },

            body: JSON.stringify(admin)
        });


        // Check response
        if (response.ok) {

            // Parse response
            const data = await response.json();

            // Store authentication token
            localStorage.setItem("token", data.token);

            // Set admin role
            selectRole("admin");

        } else {

            alert("Invalid admin username or password.");

        }

    } catch (error) {

        console.error("Admin login error:", error);

        alert(
            "Unable to login. Please try again later."
        );
    }

};


/*
 * Doctor Login Handler
 *
 * This function is called when the doctor
 * submits the login form.
 */
window.doctorLoginHandler = async function () {

    // Get email and password
    const email =
        document.getElementById("email").value;

    const password =
        document.getElementById("password").value;


    // Create doctor login object
    const doctor = {
        email: email,
        password: password
    };


    try {

        // Send login request
        const response = await fetch(DOCTOR_API, {
            method: "POST",

            headers: {
                "Content-Type": "application/json"
            },

            body: JSON.stringify(doctor)
        });


        // Check response
        if (response.ok) {

            // Parse response
            const data = await response.json();

            // Store authentication token
            localStorage.setItem("token", data.token);

            // Set doctor role
            selectRole("doctor");

        } else {

            alert("Invalid doctor email or password.");

        }

    } catch (error) {

        console.error("Doctor login error:", error);

        alert(
            "Unable to login. Please try again later."
        );
    }

};
