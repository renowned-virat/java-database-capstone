package com.project.back_end.controllers;

import java.util.Map;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.project.back_end.models.Prescription;
import com.project.back_end.services.AppointmentService;
import com.project.back_end.services.PrescriptionService;
import com.project.back_end.services.Service;
import jakarta.validation.Valid;

@RestController
@RequestMapping("${api.path}prescription")
public class PrescriptionController {

    private final Service service;
    private final PrescriptionService prescriptionService;
    private final AppointmentService appointmentService;

    @Autowired
    public PrescriptionController(Service service,
                                  PrescriptionService prescriptionService,
                                  AppointmentService appointmentService) {
        this.service = service;
        this.prescriptionService = prescriptionService;
        this.appointmentService = appointmentService;
    }

    @PostMapping("/{token}")
    public ResponseEntity<Map<String, String>> savePrescription(@PathVariable String token,
                                                                @Valid @RequestBody Prescription prescription) {
        ResponseEntity<Map<String, String>> invalid = service.validateToken(token, "doctor");
        if (invalid != null) {
            return invalid;
        }
        ResponseEntity<Map<String, String>> response = prescriptionService.savePrescription(prescription);
        if (response.getStatusCode() == HttpStatus.CREATED) {
            appointmentService.changeStatus(1, prescription.getAppointmentId());
        }
        return response;
    }

    @GetMapping("/{appointmentId}/{token}")
    public ResponseEntity<Map<String, Object>> getPrescription(@PathVariable Long appointmentId,
                                                               @PathVariable String token) {
        ResponseEntity<Map<String, String>> invalid = service.validateToken(token, "doctor");
        if (invalid != null) {
            return ResponseEntity.status(invalid.getStatusCode())
                    .body(Map.of("message", invalid.getBody().get("message")));
        }
        return prescriptionService.getPrescription(appointmentId);
    }
}
