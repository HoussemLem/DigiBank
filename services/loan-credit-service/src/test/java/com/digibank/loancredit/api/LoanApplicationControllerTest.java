package com.digibank.loancredit.api;

import com.digibank.loancredit.domain.enums.ApplicationStatus;
import com.digibank.loancredit.domain.model.LoanApplication;
import com.digibank.loancredit.domain.model.LoanProduct;
import com.digibank.loancredit.dto.LoanApplicationResponse;
import com.digibank.loancredit.dto.LoanDecisionRequest;
import com.digibank.loancredit.dto.LoanDecisionResponse;
import com.digibank.loancredit.dto.SubmitLoanApplicationRequest;
import com.digibank.loancredit.service.LoanApplicationService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class LoanApplicationControllerTest {

    private MockMvc mockMvc;
    private LoanApplicationService applicationService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        applicationService = mock(LoanApplicationService.class);
        LoanApplicationController controller = new LoanApplicationController(applicationService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    @DisplayName("POST /api/loans/applications returns 201 Created")
    void testSubmitApplication() throws Exception {
        SubmitLoanApplicationRequest req = new SubmitLoanApplicationRequest(
                1L, 100L, new BigDecimal("8000.00"), 12, "Renovation");

        LoanProduct product = new LoanProduct("PERSO_01", "Personal", new BigDecimal("5.0"),
                new BigDecimal("1000"), new BigDecimal("15000"), 6, 36, true);
        LoanApplication app = new LoanApplication(1L, 1L, 100L, null,
                new BigDecimal("8000.00"), 12, "Renovation");
        app.setId(10L);
        app.setStatus(ApplicationStatus.SUBMITTED);
        app.setMonthlyPayment(new BigDecimal("684.86"));

        when(applicationService.submitApplication(any(), any(), any()))
                .thenReturn(new LoanApplicationResponse(app, product));

        mockMvc.perform(post("/api/loans/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(10))
                .andExpect(jsonPath("$.status").value("SUBMITTED"));
    }

    @Test
    @DisplayName("POST /api/loans/applications/{id}/decision returns 200 OK")
    void testDecideApplication() throws Exception {
        LoanDecisionRequest req = new LoanDecisionRequest(true, "Client credit profile approved");

        com.digibank.loancredit.domain.model.LoanDecision decision =
                new com.digibank.loancredit.domain.model.LoanDecision(10L, 2L, true, req.getComment());
        decision.setId(1L);

        when(applicationService.decideApplication(eq(10L), any(), any(), any()))
                .thenReturn(new LoanDecisionResponse(decision));

        mockMvc.perform(post("/api/loans/applications/10/decision")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.approved").value(true));
    }
}
