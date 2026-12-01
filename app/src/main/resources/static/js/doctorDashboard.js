import { getAllAppointments } from "./services/appointmentRecordService.js";
import { createPatientRow } from "./components/patientRows.js";

const tableBody = document.getElementById("patientTableBody");
const searchBar = document.getElementById("searchBar");
const todayButton = document.getElementById("todayButton");
const datePicker = document.getElementById("datePicker");

const token = localStorage.getItem("token");
let selectedDate = getTodayString();
let patientName = "null";

function getTodayString() {
  const now = new Date();
  const month = String(now.getMonth() + 1).padStart(2, "0");
  const day = String(now.getDate()).padStart(2, "0");
  return `${now.getFullYear()}-${month}-${day}`;
}

function showMessageRow(message) {
  tableBody.innerHTML = `<tr><td colspan="5">${message}</td></tr>`;
}

async function loadAppointments() {
  try {
    const data = await getAllAppointments(selectedDate, patientName, token);
    const appointments = data.appointments || [];

    tableBody.innerHTML = "";
    if (appointments.length === 0) {
      showMessageRow("No Appointments found for today.");
      return;
    }

    appointments.forEach((appointment) => {
      const patient = {
        id: appointment.patientId,
        name: appointment.patientName,
        phone: appointment.patientPhone,
        email: appointment.patientEmail
      };
      tableBody.appendChild(createPatientRow(patient, appointment.id, appointment.doctorId));
    });
  } catch (error) {
    console.error("Error loading appointments:", error);
    showMessageRow("Error loading appointments. Try again later.");
  }
}

searchBar.addEventListener("input", () => {
  const value = searchBar.value.trim();
  patientName = value !== "" ? value : "null";
  loadAppointments();
});

todayButton.addEventListener("click", () => {
  selectedDate = getTodayString();
  datePicker.value = selectedDate;
  loadAppointments();
});

datePicker.addEventListener("change", () => {
  selectedDate = datePicker.value;
  loadAppointments();
});

datePicker.value = selectedDate;
loadAppointments();
