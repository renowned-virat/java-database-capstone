package com.project.back_end.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final com.project.back_end.services.Service validationService;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              DoctorRepository doctorRepository,
                              com.project.back_end.services.Service validationService) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.validationService = validationService;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public int bookAppointment(Appointment appointment) {
        if (!lockDoctor(appointment) || validationService.validateAppointment(appointment) != 1) {
            return 0;
        }
        appointment.setStatus(0);
        appointmentRepository.save(appointment);
        return 1;
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ResponseEntity<Map<String, String>> updateAppointment(Appointment appointment, long patientId) {
        if (appointment.getId() == null) {
            return respond(HttpStatus.BAD_REQUEST, "Appointment id is required");
        }
        Appointment existing = appointmentRepository.findByIdForUpdate(appointment.getId()).orElse(null);
        if (existing == null) {
            return respond(HttpStatus.NOT_FOUND, "Appointment not found");
        }
        if (!existing.getPatient().getId().equals(patientId)) {
            return respond(HttpStatus.FORBIDDEN, "You can only update your own appointments");
        }
        if (appointment.getAppointmentTime() == null || !lockDoctor(appointment)) {
            return respond(HttpStatus.BAD_REQUEST, "Selected time slot is not available");
        }

        boolean sameDoctor = existing.getDoctor().getId().equals(appointment.getDoctor().getId());
        boolean sameTime = existing.getAppointmentTime().equals(appointment.getAppointmentTime());
        if (!(sameDoctor && sameTime) && validationService.validateAppointment(appointment) != 1) {
            return respond(HttpStatus.BAD_REQUEST, "Selected time slot is not available");
        }

        existing.setDoctor(appointment.getDoctor());
        existing.setAppointmentTime(appointment.getAppointmentTime());
        appointmentRepository.save(existing);
        return respond(HttpStatus.OK, "Appointment updated successfully");
    }

    @Transactional
    public ResponseEntity<Map<String, String>> cancelAppointment(long id, long patientId) {
        Appointment existing = appointmentRepository.findByIdForUpdate(id).orElse(null);
        if (existing == null) {
            return respond(HttpStatus.NOT_FOUND, "Appointment not found");
        }
        if (!existing.getPatient().getId().equals(patientId)) {
            return respond(HttpStatus.FORBIDDEN, "You can only cancel your own appointments");
        }
        appointmentRepository.delete(existing);
        return respond(HttpStatus.OK, "Appointment cancelled successfully");
    }

    @Transactional(readOnly = true)
    public List<AppointmentDTO> getAppointments(Long doctorId, LocalDate date, String patientName) {
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.atTime(23, 59, 59);

        List<Appointment> appointments;
        if (patientName == null || patientName.isBlank() || patientName.equalsIgnoreCase("null")) {
            appointments = appointmentRepository.findByDoctorIdAndAppointmentTimeBetween(doctorId, start, end);
        } else {
            appointments = appointmentRepository
                    .findByDoctorIdAndPatient_NameContainingIgnoreCaseAndAppointmentTimeBetween(
                            doctorId, patientName.trim(), start, end);
        }
        return appointments.stream().map(AppointmentDTO::new).toList();
    }

    @Transactional
    public void changeStatus(int status, long appointmentId) {
        appointmentRepository.updateStatus(status, appointmentId);
    }

    private ResponseEntity<Map<String, String>> respond(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }

    private boolean lockDoctor(Appointment appointment) {
        return appointment.getDoctor() != null && appointment.getDoctor().getId() != null
                && doctorRepository.findByIdForUpdate(appointment.getDoctor().getId()).isPresent();
    }
}
