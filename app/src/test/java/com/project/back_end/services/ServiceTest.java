package com.project.back_end.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.repo.AdminRepository;
import com.project.back_end.repo.DoctorRepository;
import com.project.back_end.repo.PatientRepository;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class ServiceTest {
    private final TokenService tokens = mock(TokenService.class);
    private final DoctorRepository doctors = mock(DoctorRepository.class);
    private final DoctorService doctorService = mock(DoctorService.class);
    private final PatientRepository patients = mock(PatientRepository.class);
    private final Service service = new Service(tokens, mock(AdminRepository.class), doctors,
            patients, doctorService, mock(PatientService.class));

    @Test
    void patientFilterRequiresPatientToken() {
        when(tokens.validateToken("token", "patient")).thenReturn(false);
        assertEquals(HttpStatus.UNAUTHORIZED,
                service.filterPatient("future", "null", "token").getStatusCode());
        verify(tokens, never()).extractEmail(anyString());
    }

    @Test
    void appointmentRequiresFutureExactFreeSlot() {
        Doctor doctor = new Doctor();
        doctor.setId(1L);
        LocalDateTime time = LocalDateTime.now().plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0);
        Appointment appointment = new Appointment(doctor, null, time, 0);
        when(doctors.findById(1L)).thenReturn(Optional.of(doctor));
        when(doctorService.getDoctorAvailability(1L, time.toLocalDate())).thenReturn(List.of("09:00"));
        assertEquals(1, service.validateAppointment(appointment));
        appointment.setAppointmentTime(time.plusSeconds(1));
        assertEquals(-1, service.validateAppointment(appointment));
        appointment.setAppointmentTime(LocalDateTime.now().minusDays(1));
        assertEquals(-1, service.validateAppointment(appointment));
        appointment.setAppointmentTime(null);
        assertEquals(-1, service.validateAppointment(appointment));
    }
}
