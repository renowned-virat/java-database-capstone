package com.project.back_end.controllers;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.project.back_end.services.PatientService;
import com.project.back_end.services.Service;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

class PatientControllerTest {
    @Test
    void signupRejectsInvalidInputBeforeSaving() throws Exception {
        Service service = mock(Service.class);
        PatientService patients = mock(PatientService.class);
        var mvc = MockMvcBuilders.standaloneSetup(new PatientController(service, patients))
                .addPlaceholderValue("api.path", "/")
                .setControllerAdvice(new ValidationFailed())
                .build();

        mvc.perform(post("/patient").contentType(MediaType.APPLICATION_JSON)
                .content("{\"name\":\"A\",\"email\":\"invalid\",\"password\":\"short\","
                        + "\"phone\":\"12\",\"address\":\"Home\"}"))
                .andExpect(status().isBadRequest());
        verifyNoInteractions(service, patients);
    }
}
