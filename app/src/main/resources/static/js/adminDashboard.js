import { getDoctors, filterDoctors, saveDoctor } from "./services/doctorServices.js";
import { createDoctorCard } from "./components/doctorCard.js";
import "./components/modals.js";

const contentDiv = document.getElementById("content");
const searchBar = document.getElementById("searchBar");
const timeFilter = document.getElementById("timeFilter");
const specialtyFilter = document.getElementById("specialtyFilter");

function renderDoctors(doctors) {
  contentDiv.innerHTML = "";
  if (!doctors || doctors.length === 0) {
    contentDiv.innerHTML = "<p>No doctors found with the given filters.</p>";
    return;
  }
  doctors.forEach((doctor) => contentDiv.appendChild(createDoctorCard(doctor)));
}

async function loadDoctors() {
  try {
    const doctors = await getDoctors();
    renderDoctors(doctors);
  } catch (error) {
    console.error("Failed to load doctors:", error);
    contentDiv.textContent = "Unable to load doctors. Please try again.";
  }
}

function valueOrNull(value) {
  return value && value.trim() !== "" ? value.trim() : "null";
}

async function applyFilters() {
  const result = await filterDoctors(
    valueOrNull(searchBar.value),
    valueOrNull(timeFilter.value),
    valueOrNull(specialtyFilter.value)
  );
  renderDoctors(result.doctors);
}

function getSelectedAvailability() {
  return Array.from(document.querySelectorAll('input[name="availability"]:checked')).map(
    (checkbox) => checkbox.value
  );
}

window.adminAddDoctor = async function () {
  const name = document.getElementById("doctorName").value.trim();
  const email = document.getElementById("doctorEmail").value.trim();
  const password = document.getElementById("doctorPassword").value;
  const phone = document.getElementById("doctorPhone").value.trim();
  const specialty = document.getElementById("specialization").value;
  const availableTimes = getSelectedAvailability();

  if (!name || !email || !password || !phone || !specialty) {
    alert("Please fill in all required fields.");
    return;
  }

  const doctor = { name, email, password, phone, specialty, availableTimes };
  const token = localStorage.getItem("token");
  const result = await saveDoctor(doctor, token);

  if (result.success) {
    alert("Doctor added successfully.");
    document.getElementById("modal").style.display = "none";
    await loadDoctors();
  } else {
    alert(result.message || "Failed to add doctor.");
  }
};

searchBar.addEventListener("input", applyFilters);
timeFilter.addEventListener("change", applyFilters);
specialtyFilter.addEventListener("change", applyFilters);

loadDoctors();
