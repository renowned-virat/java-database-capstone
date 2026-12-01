package com.project.back_end.controllers;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.services.AppointmentService;
import com.project.back_end.services.DoctorService;
import com.project.back_end.services.Service;
import com.project.back_end.services.TokenService;
import jakarta.validation.Valid;

@RestController
@RequestMapping("${api.path}appointments")
public class AppointmentController {

    private final Service service;
    private final AppointmentService appointmentService;
    private final DoctorService doctorService;
    private final TokenService tokenService;

    @Autowired
    public AppointmentController(Service service, AppointmentService appointmentService,
                                 DoctorService doctorService, TokenService tokenService) {
        this.service = service;
        this.appointmentService = appointmentService;
        this.doctorService = doctorService;
        this.tokenService = tokenService;
    }

    @GetMapping("/{date}/{patientName}/{token}")
    public ResponseEntity<Map<String, Object>> getAppointments(@PathVariable LocalDate date,
                                                               @PathVariable String patientName,
                                                               @PathVariable String token) {
        ResponseEntity<Map<String, String>> invalid = service.validateToken(token, "doctor");
        if (invalid != null) {
            return ResponseEntity.status(invalid.getStatusCode()).body(Map.of("message", invalid.getBody().get("message")));
        }
        Doctor doctor = doctorService.findDoctorByEmail(tokenService.extractEmail(token));
        if (doctor == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("message", "Doctor not found"));
        }
        String name = (patientName == null || patientName.isBlank() || "null".equals(patientName)) ? null : patientName;
        List<AppointmentDTO> appointments = appointmentService.getAppointments(doctor.getId(), date, name);
        return ResponseEntity.ok(Map.of("appointments", appointments));
    }

    @PostMapping("/{token}")
    public ResponseEntity<Map<String, String>> bookAppointment(@PathVariable String token,
                                                               @Valid @RequestBody Appointment appointment) {
        ResponseEntity<Map<String, String>> invalid = service.validateToken(token, "patient");
        if (invalid != null) {
            return invalid;
        }
        Long patientId = service.resolvePatientId(token);
        if (patientId == null || appointment.getPatient() == null
                || !patientId.equals(appointment.getPatient().getId())) {
            return respond(HttpStatus.FORBIDDEN, "You can only book appointments for yourself");
        }
        int result = appointmentService.bookAppointment(appointment);
        if (result == 1) {
            return respond(HttpStatus.CREATED, "Appointment booked successfully");
        }
        return respond(HttpStatus.BAD_REQUEST, "Failed to book appointment: slot unavailable or invalid doctor");
    }

    @PutMapping("/{token}")
    public ResponseEntity<Map<String, String>> updateAppointment(@PathVariable String token,
                                                                 @Valid @RequestBody Appointment appointment) {
        ResponseEntity<Map<String, String>> invalid = service.validateToken(token, "patient");
        if (invalid != null) {
            return invalid;
        }
        Long patientId = service.resolvePatientId(token);
        if (patientId == null) {
            return respond(HttpStatus.UNAUTHORIZED, "Invalid or expired token");
        }
        return appointmentService.updateAppointment(appointment, patientId);
    }

    @DeleteMapping("/{id}/{token}")
    public ResponseEntity<Map<String, String>> cancelAppointment(@PathVariable long id,
                                                                 @PathVariable String token) {
        ResponseEntity<Map<String, String>> invalid = service.validateToken(token, "patient");
        if (invalid != null) {
            return invalid;
        }
        Long patientId = service.resolvePatientId(token);
        if (patientId == null) {
            return respond(HttpStatus.UNAUTHORIZED, "Invalid or expired token");
        }
        return appointmentService.cancelAppointment(id, patientId);
    }

    private ResponseEntity<Map<String, String>> respond(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }
}
