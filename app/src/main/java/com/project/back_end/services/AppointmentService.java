package com.project.back_end.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.repo.AppointmentRepository;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final com.project.back_end.services.Service validationService;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              com.project.back_end.services.Service validationService) {
        this.appointmentRepository = appointmentRepository;
        this.validationService = validationService;
    }

    public int bookAppointment(Appointment appointment) {
        try {
            if (validationService.validateAppointment(appointment) != 1) {
                return 0;
            }
            appointmentRepository.save(appointment);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    public ResponseEntity<Map<String, String>> updateAppointment(Appointment appointment, long patientId) {
        try {
            Appointment existing = appointmentRepository.findById(appointment.getId()).orElse(null);
            if (existing == null) {
                return respond(HttpStatus.NOT_FOUND, "Appointment not found");
            }
            if (!existing.getPatient().getId().equals(patientId)) {
                return respond(HttpStatus.FORBIDDEN, "You can only update your own appointments");
            }

            boolean sameDoctor = appointment.getDoctor() != null
                    && existing.getDoctor().getId().equals(appointment.getDoctor().getId());
            boolean sameTime = existing.getAppointmentTime().equals(appointment.getAppointmentTime());
            if (!(sameDoctor && sameTime) && validationService.validateAppointment(appointment) != 1) {
                return respond(HttpStatus.BAD_REQUEST, "Selected time slot is not available");
            }

            existing.setDoctor(appointment.getDoctor());
            existing.setAppointmentTime(appointment.getAppointmentTime());
            appointmentRepository.save(existing);
            return respond(HttpStatus.OK, "Appointment updated successfully");
        } catch (Exception e) {
            return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error");
        }
    }

    public ResponseEntity<Map<String, String>> cancelAppointment(long id, long patientId) {
        try {
            Appointment existing = appointmentRepository.findById(id).orElse(null);
            if (existing == null) {
                return respond(HttpStatus.NOT_FOUND, "Appointment not found");
            }
            if (!existing.getPatient().getId().equals(patientId)) {
                return respond(HttpStatus.FORBIDDEN, "You can only cancel your own appointments");
            }
            appointmentRepository.deleteById(id);
            return respond(HttpStatus.OK, "Appointment cancelled successfully");
        } catch (Exception e) {
            return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Internal server error");
        }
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
}
