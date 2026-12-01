package com.project.back_end.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.DTO.Login;
import com.project.back_end.models.Admin;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;

@org.springframework.stereotype.Service
public class Service {

    private static final DateTimeFormatter SLOT_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    private final TokenService tokenService;
    private final AdminRepository adminRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final DoctorService doctorService;
    private final PatientService patientService;

    public Service(TokenService tokenService,
                   AdminRepository adminRepository,
                   DoctorRepository doctorRepository,
                   PatientRepository patientRepository,
                   DoctorService doctorService,
                   PatientService patientService) {
        this.tokenService = tokenService;
        this.adminRepository = adminRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.doctorService = doctorService;
        this.patientService = patientService;
    }

    /**
     * Returns null when the token is valid for the given role, otherwise a 401 response.
     */
    public ResponseEntity<Map<String, String>> validateToken(String token, String role) {
        if (tokenService.validateToken(token, role)) {
            return null;
        }
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.of("message", "Invalid or expired token"));
    }

    public ResponseEntity<Map<String, String>> validateAdmin(Admin admin) {
        try {
            Admin stored = adminRepository.findByUsername(admin.getUsername());
            if (stored == null || !stored.getPassword().equals(admin.getPassword())) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Invalid username or password"));
            }
            String token = tokenService.generateToken(stored.getUsername(), "admin");
            return ResponseEntity.ok(Map.of("token", token));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Internal server error"));
        }
    }

    public ResponseEntity<Map<String, String>> validatePatientLogin(Login login) {
        try {
            Patient patient = patientRepository.findByEmail(login.getEmail());
            if (patient == null || !patient.getPassword().equals(login.getPassword())) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Invalid email or password"));
            }
            String token = tokenService.generateToken(patient.getEmail(), "patient");
            return ResponseEntity.ok(Map.of("token", token));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Internal server error"));
        }
    }

    /**
     * Returns true when no patient already uses the given email or phone.
     */
    public boolean validatePatient(Patient patient) {
        return patientRepository.findByEmailOrPhone(patient.getEmail(), patient.getPhone()) == null;
    }

    /**
     * Returns -1 if the doctor does not exist, 0 if the slot is not free, 1 if it can be booked.
     */
    public int validateAppointment(Appointment appointment) {
        if (appointment.getDoctor() == null || appointment.getDoctor().getId() == null
                || appointment.getAppointmentTime() == null
                || !appointment.getAppointmentTime().isAfter(LocalDateTime.now())
                || appointment.getAppointmentTime().getSecond() != 0
                || appointment.getAppointmentTime().getNano() != 0) {
            return -1;
        }
        Long doctorId = appointment.getDoctor().getId();
        if (doctorRepository.findById(doctorId).isEmpty()) {
            return -1;
        }
        LocalDate date = appointment.getAppointmentTime().toLocalDate();
        String slot = appointment.getAppointmentTime().toLocalTime().format(SLOT_FORMAT);
        List<String> freeSlots = doctorService.getDoctorAvailability(doctorId, date);
        return freeSlots.contains(slot) ? 1 : 0;
    }

    public ResponseEntity<Map<String, Object>> filterDoctor(String name, String specialty, String time) {
        try {
            String nameFilter = normalize(name);
            String specialtyFilter = normalize(specialty);
            String timeFilter = normalize(time);

            List<Doctor> doctors;
            if (nameFilter != null && specialtyFilter != null) {
                doctors = doctorService.filterDoctorByNameAndSpecialty(nameFilter, specialtyFilter);
            } else if (nameFilter != null) {
                doctors = doctorService.findDoctorByName(nameFilter);
            } else if (specialtyFilter != null) {
                doctors = doctorService.filterDoctorBySpecialty(specialtyFilter);
            } else {
                doctors = doctorService.getDoctors();
            }

            if (timeFilter != null) {
                doctors = doctorService.filterDoctorByTime(doctors, timeFilter);
            }
            return ResponseEntity.ok(Map.<String, Object>of("doctors", doctors));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.<String, Object>of("message", "Internal server error"));
        }
    }

    public ResponseEntity<Map<String, Object>> filterPatient(String condition, String doctorName, String token) {
        try {
            if (!tokenService.validateToken(token, "patient")) {
                return unauthorized("Invalid or expired token");
            }
            String email = tokenService.extractEmail(token);
            Patient patient = patientRepository.findByEmail(email);
            if (patient == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.<String, Object>of("message", "Patient not found"));
            }
            List<AppointmentDTO> appointments =
                    patientService.filterAppointments(condition, doctorName, patient.getId());
            return ResponseEntity.ok(Map.<String, Object>of("appointments", appointments));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.<String, Object>of("message", "Internal server error"));
        }
    }

    /**
     * Returns the id of the patient the token belongs to, or null if there is none.
     */
    public Long resolvePatientId(String token) {
        Patient patient = patientRepository.findByEmail(tokenService.extractEmail(token));
        return patient == null ? null : patient.getId();
    }

    public ResponseEntity<Map<String, Object>> getPatientDetails(String token) {
        try {
            if (!tokenService.validateToken(token, "patient")) {
                return unauthorized("Invalid or expired token");
            }
            Patient patient = patientRepository.findByEmail(tokenService.extractEmail(token));
            if (patient == null) {
                return unauthorized("Patient not found");
            }
            return ResponseEntity.ok(Map.<String, Object>of("patient", patient));
        } catch (Exception e) {
            return internalError();
        }
    }

    /**
     * A patient may only read their own appointments; the role in the path is checked against the token.
     */
    public ResponseEntity<Map<String, Object>> getPatientAppointment(long id, String token, String user) {
        try {
            if (!("patient".equals(user) || "doctor".equals(user))
                    || !tokenService.validateToken(token, user)) {
                return unauthorized("Invalid or expired token");
            }
            if ("patient".equals(user)) {
                Patient patient = patientRepository.findByEmail(tokenService.extractEmail(token));
                if (patient == null || !patient.getId().equals(id)) {
                    return unauthorized("Patients can only view their own appointments");
                }
            }
            List<AppointmentDTO> appointments = patientService.getPatientAppointments(id);
            return ResponseEntity.ok(Map.<String, Object>of("appointments", appointments));
        } catch (Exception e) {
            return internalError();
        }
    }

    private ResponseEntity<Map<String, Object>> unauthorized(String message) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                .body(Map.<String, Object>of("message", message));
    }

    private ResponseEntity<Map<String, Object>> internalError() {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.<String, Object>of("message", "Internal server error"));
    }

    private String normalize(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        if (trimmed.isEmpty() || trimmed.equalsIgnoreCase("null")) {
            return null;
        }
        return trimmed;
    }
}
