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

import com.project.back_end.DTO.Login;
import com.project.back_end.models.Doctor;
import com.project.back_end.services.DoctorService;
import com.project.back_end.services.Service;
import jakarta.validation.Valid;

@RestController
@RequestMapping("${api.path}doctor")
public class DoctorController {

    private final DoctorService doctorService;
    private final Service service;

    @Autowired
    public DoctorController(DoctorService doctorService, Service service) {
        this.doctorService = doctorService;
        this.service = service;
    }

    @GetMapping("/{user}/{doctorId}/{date}/{token}")
    public ResponseEntity<?> getAvailability(@PathVariable String user,
                                             @PathVariable Long doctorId,
                                             @PathVariable LocalDate date,
                                             @PathVariable String token) {
        ResponseEntity<Map<String, String>> invalid = service.validateToken(token, user);
        if (invalid != null) {
            return invalid;
        }
        List<String> availability = doctorService.getDoctorAvailability(doctorId, date);
        return ResponseEntity.ok(Map.of("availability", availability));
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getDoctors() {
        return ResponseEntity.ok(Map.of("doctors", doctorService.getDoctors()));
    }

    @PostMapping("/{token}")
    public ResponseEntity<Map<String, String>> saveDoctor(@PathVariable String token,
                                                          @Valid @RequestBody Doctor doctor) {
        ResponseEntity<Map<String, String>> invalid = service.validateToken(token, "admin");
        if (invalid != null) {
            return invalid;
        }
        int result = doctorService.saveDoctor(doctor);
        if (result == 1) {
            return respond(HttpStatus.CREATED, "Doctor added successfully");
        }
        if (result == -1) {
            return respond(HttpStatus.BAD_REQUEST, "Doctor with this email already exists");
        }
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to add doctor");
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, String>> login(@RequestBody Login login) {
        return doctorService.validateDoctor(login);
    }

    @PutMapping("/{token}")
    public ResponseEntity<Map<String, String>> updateDoctor(@PathVariable String token,
                                                            @RequestBody Doctor doctor) {
        ResponseEntity<Map<String, String>> invalid = service.validateToken(token, "admin");
        if (invalid != null) {
            return invalid;
        }
        int result = doctorService.updateDoctor(doctor);
        if (result == 1) {
            return respond(HttpStatus.OK, "Doctor updated successfully");
        }
        if (result == -1) {
            return respond(HttpStatus.NOT_FOUND, "Doctor not found");
        }
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to update doctor");
    }

    @DeleteMapping("/{id}/{token}")
    public ResponseEntity<Map<String, String>> deleteDoctor(@PathVariable long id,
                                                            @PathVariable String token) {
        ResponseEntity<Map<String, String>> invalid = service.validateToken(token, "admin");
        if (invalid != null) {
            return invalid;
        }
        int result = doctorService.deleteDoctor(id);
        if (result == 1) {
            return respond(HttpStatus.OK, "Doctor deleted successfully");
        }
        if (result == -1) {
            return respond(HttpStatus.NOT_FOUND, "Doctor not found");
        }
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to delete doctor");
    }

    @GetMapping("/{name}/{time}/{specialty}")
    public ResponseEntity<Map<String, Object>> filterDoctors(@PathVariable String name,
                                                             @PathVariable String time,
                                                             @PathVariable String specialty) {
        return service.filterDoctor(name, specialty, time);
    }

    private ResponseEntity<Map<String, String>> respond(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(Map.of("message", message));
    }
}
