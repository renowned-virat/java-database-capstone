package com.project.back_end.services;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.project.back_end.DTO.AppointmentDTO;
import com.project.back_end.models.Appointment;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.PatientRepository;

@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;

    public PatientService(PatientRepository patientRepository,
                          AppointmentRepository appointmentRepository) {
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
    }

    public int createPatient(Patient patient) {
        try {
            patientRepository.save(patient);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    public Patient findPatientByEmail(String email) {
        return patientRepository.findByEmail(email);
    }

    @Transactional(readOnly = true)
    public List<AppointmentDTO> getPatientAppointments(Long patientId) {
        return toDtos(appointmentRepository.findByPatientId(patientId));
    }

    /**
     * Condition "past" maps to completed (status 1), "future" to scheduled (status 0).
     * Null, blank, or "null" values for either filter are ignored.
     */
    @Transactional(readOnly = true)
    public List<AppointmentDTO> filterAppointments(String condition, String doctorName, Long patientId) {
        String doctor = normalize(doctorName);
        Integer status = statusFor(normalize(condition));

        List<Appointment> appointments;
        if (doctor != null && status != null) {
            appointments = appointmentRepository.filterByDoctorNameAndPatientIdAndStatus(doctor, patientId, status);
        } else if (doctor != null) {
            appointments = appointmentRepository.filterByDoctorNameAndPatientId(doctor, patientId);
        } else if (status != null) {
            appointments = appointmentRepository.findByPatient_IdAndStatusOrderByAppointmentTimeAsc(patientId, status);
        } else {
            appointments = appointmentRepository.findByPatientId(patientId);
        }
        return toDtos(appointments);
    }

    private List<AppointmentDTO> toDtos(List<Appointment> appointments) {
        return appointments.stream().map(AppointmentDTO::new).toList();
    }

    private Integer statusFor(String condition) {
        if (condition == null) {
            return null;
        }
        return switch (condition.toLowerCase()) {
            case "past" -> 1;
            case "future" -> 0;
            default -> null;
        };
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
