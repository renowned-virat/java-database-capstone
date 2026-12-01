package com.project.back_end.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

import java.time.LocalDateTime;
import java.util.Optional;

import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.models.Patient;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

class AppointmentServiceTest {
    private final AppointmentRepository appointments = mock(AppointmentRepository.class);
    private final DoctorRepository doctors = mock(DoctorRepository.class);
    private final Service validation = mock(Service.class);
    private final AppointmentService service = new AppointmentService(appointments, doctors, validation);
    private Doctor doctor;
    private Patient patient;
    private Appointment appointment;

    @BeforeEach
    void setUp() {
        doctor = new Doctor();
        doctor.setId(1L);
        patient = new Patient();
        patient.setId(2L);
        appointment = new Appointment(doctor, patient, LocalDateTime.now().plusDays(1), 1);
        appointment.setId(3L);
    }

    @Test
    void bookingLocksDoctorAndCreatesScheduledAppointment() {
        when(doctors.findByIdForUpdate(1L)).thenReturn(Optional.of(doctor));
        when(validation.validateAppointment(appointment)).thenReturn(1);

        assertEquals(1, service.bookAppointment(appointment));
        assertEquals(0, appointment.getStatus());
        var order = inOrder(doctors, validation, appointments);
        order.verify(doctors).findByIdForUpdate(1L);
        order.verify(validation).validateAppointment(appointment);
        order.verify(appointments).save(appointment);
    }

    @Test
    void bookingRejectsMissingDoctorOrUnavailableSlot() {
        when(doctors.findByIdForUpdate(1L)).thenReturn(Optional.of(doctor));
        when(validation.validateAppointment(appointment)).thenReturn(0);
        assertEquals(0, service.bookAppointment(appointment));
        appointment.setDoctor(null);
        assertEquals(0, service.bookAppointment(appointment));
        verify(appointments, never()).save(any());
    }

    @Test
    void updateRejectsAnotherPatientsAppointment() {
        when(appointments.findByIdForUpdate(3L)).thenReturn(Optional.of(appointment));
        assertEquals(HttpStatus.FORBIDDEN, service.updateAppointment(appointment, 9L).getStatusCode());
        verify(doctors, never()).findByIdForUpdate(anyLong());
        verify(appointments, never()).save(any());
    }

    @Test
    void unchangedSlotMayBeSavedWithoutTreatingItAsBookedByAnotherPatient() {
        when(appointments.findByIdForUpdate(3L)).thenReturn(Optional.of(appointment));
        when(doctors.findByIdForUpdate(1L)).thenReturn(Optional.of(doctor));
        assertEquals(HttpStatus.OK, service.updateAppointment(appointment, 2L).getStatusCode());
        verify(validation, never()).validateAppointment(any());
        verify(appointments).save(appointment);
    }
}
