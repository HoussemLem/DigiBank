package com.digibank.kyc.controller;

import com.digibank.kyc.config.KycDataConfig;
import com.digibank.kyc.dto.KycCreateRequest;
import com.digibank.kyc.dto.KycResponse;
import com.digibank.kyc.exception.GlobalExceptionHandler;
import com.digibank.kyc.exception.KycNotFoundException;
import com.digibank.kyc.exception.UserServiceUnavailableException;
import com.digibank.kyc.model.KycStatus;
import com.digibank.kyc.service.KycService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Tests Web MVC de {@link KycController} avec MockMvc.
 */
@WebMvcTest(
        controllers = KycController.class,
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = KycDataConfig.class
        )
)
@AutoConfigureMockMvc(addFilters = false)
@Import(GlobalExceptionHandler.class)
class KycControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private KycService kycService;

    @Test
    @DisplayName("POST /api/kyc/requests valide -> 201 Created")
    void create_shouldReturn201_whenRequestIsValid() throws Exception {
        KycResponse response = new KycResponse(
                "kyc-1",
                "user-10",
                KycStatus.PENDING,
                List.of(),
                null,
                null,
                null,
                null
        );

        when(kycService.create(any(KycCreateRequest.class))).thenReturn(response);

        mockMvc.perform(post("/api/kyc/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "user-10"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value("kyc-1"))
                .andExpect(jsonPath("$.userId").value("user-10"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    @DisplayName("GET /api/kyc/requests/{id} inconnu -> 404 Not Found")
    void findById_shouldReturn404_whenKycNotFound() throws Exception {
        when(kycService.findById("inconnu-999"))
                .thenThrow(new KycNotFoundException("Demande KYC introuvable avec l'id : inconnu-999"));

        mockMvc.perform(get("/api/kyc/requests/inconnu-999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.error").value("Not Found"))
                .andExpect(jsonPath("$.message").value("Demande KYC introuvable avec l'id : inconnu-999"))
                .andExpect(jsonPath("$.path").value("/api/kyc/requests/inconnu-999"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("POST /api/kyc/requests avec userId vide -> 400 Bad Request")
    void create_shouldReturn400_whenRequestIsInvalid() throws Exception {
        mockMvc.perform(post("/api/kyc/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": ""
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.error").value("Bad Request"))
                .andExpect(jsonPath("$.message").exists())
                .andExpect(jsonPath("$.path").value("/api/kyc/requests"))
                .andExpect(jsonPath("$.timestamp").exists());
    }

    @Test
    @DisplayName("POST /api/kyc/requests lorsque USER-SERVICE est indisponible -> 503 Service Unavailable")
    void create_shouldReturn503_whenUserServiceIsUnavailable() throws Exception {
        when(kycService.create(any(KycCreateRequest.class)))
                .thenThrow(new UserServiceUnavailableException("USER-SERVICE est temporairement indisponible"));

        mockMvc.perform(post("/api/kyc/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "userId": "user-10"
                                }
                                """))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.error").value("Service Unavailable"))
                .andExpect(jsonPath("$.message").value("USER-SERVICE est temporairement indisponible"))
                .andExpect(jsonPath("$.path").value("/api/kyc/requests"));
    }
}
