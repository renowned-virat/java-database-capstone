package com.project.back_end.services;

import com.project.back_end.models.Appointment;
import com.project.back_end.models.Doctor;
import com.project.back_end.DTO.Login;
import com.project.back_end.repo.AppointmentRepository;
import com.project.back_end.repo.DoctorRepository;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class DoctorService {

    private static final DateTimeFormatter HH_MM = DateTimeFormatter.ofPattern("HH:mm");

    private final DoctorRepository doctorRepository;
    private final AppointmentRepository appointmentRepository;
    private final TokenService tokenService;

    public DoctorService(DoctorRepository doctorRepository,
                         AppointmentRepository appointmentRepository,
                         TokenService tokenService) {
        this.doctorRepository = doctorRepository;
        this.appointmentRepository = appointmentRepository;
        this.tokenService = tokenService;
    }

    @Transactional(readOnly = true)
    public List<Doctor> getDoctors() {
        return initialize(doctorRepository.findAll());
    }

    @Transactional(readOnly = true)
    public Doctor findDoctorByEmail(String email) {
        Doctor doctor = doctorRepository.findByEmail(email);
        if (doctor != null) {
            doctor.getAvailableTimes().size();
        }
        return doctor;
    }

    @Transactional(readOnly = true)
    public List<Doctor> findDoctorByName(String name) {
        return initialize(doctorRepository.findByNameLike(name));
    }

    @Transactional(readOnly = true)
    public List<Doctor> filterDoctorByNameAndSpecialty(String name, String specialty) {
        return initialize(doctorRepository.findByNameContainingIgnoreCaseAndSpecialtyIgnoreCase(name, specialty));
    }

    @Transactional(readOnly = true)
    public List<Doctor> filterDoctorBySpecialty(String specialty) {
        return initialize(doctorRepository.findBySpecialtyIgnoreCase(specialty));
    }

    /** Keeps doctors whose free slots include a start time in the requested half of the day ("AM" or "PM"). */
    public List<Doctor> filterDoctorByTime(List<Doctor> doctors, String amOrPm) {
        boolean wantAm = "AM".equalsIgnoreCase(amOrPm);
        return doctors.stream()
                .filter(doctor -> doctor.getAvailableTimes().stream()
                        .map(DoctorService::slotStart)
                        .anyMatch(start -> (LocalTime.parse(start).getHour() < 12) == wantAm))
                .collect(Collectors.toList());
    }

    /** Returns the free slot start times ("HH:mm") for a doctor on a given date. */
    @Transactional(readOnly = true)
    public List<String> getDoctorAvailability(Long doctorId, LocalDate date) {
        Doctor doctor = doctorRepository.findById(doctorId).orElse(null);
        if (doctor == null) {
            return new ArrayList<>();
        }

        List<String> available = doctor.getAvailableTimes().stream()
                .map(DoctorService::slotStart)
                .collect(Collectors.toCollection(ArrayList::new));

        List<Appointment> booked = appointmentRepository.findByDoctorIdAndAppointmentTimeBetween(
                doctorId, date.atStartOfDay(), date.atTime(23, 59, 59));
        for (Appointment appointment : booked) {
            available.remove(appointment.getAppointmentTime().toLocalTime().format(HH_MM));
        }
        return available;
    }

    @Transactional
    public int saveDoctor(Doctor doctor) {
        try {
            if (doctorRepository.findByEmail(doctor.getEmail()) != null) {
                return -1;
            }
            doctorRepository.save(doctor);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    @Transactional
    public int updateDoctor(Doctor doctor) {
        try {
            if (!doctorRepository.existsById(doctor.getId())) {
                return -1;
            }
            doctorRepository.save(doctor);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    @Transactional
    public int deleteDoctor(long id) {
        try {
            if (!doctorRepository.existsById(id)) {
                return -1;
            }
            appointmentRepository.deleteAllByDoctorId(id);
            doctorRepository.deleteById(id);
            return 1;
        } catch (Exception e) {
            return 0;
        }
    }

    @Transactional(readOnly = true)
    public ResponseEntity<Map<String, String>> validateDoctor(Login login) {
        try {
            Doctor doctor = doctorRepository.findByEmail(login.getEmail());
            if (doctor == null || !doctor.getPassword().equals(login.getPassword())) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("message", "Invalid email or password"));
            }
            return ResponseEntity.ok(Map.of("token", tokenService.generateToken(doctor.getEmail(), "doctor")));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("message", "Internal server error"));
        }
    }

    private static String slotStart(String slot) {
        return slot.split("-")[0].trim();
    }

    private static List<Doctor> initialize(List<Doctor> doctors) {
        doctors.forEach(doctor -> doctor.getAvailableTimes().size());
        return doctors;
    }
}
