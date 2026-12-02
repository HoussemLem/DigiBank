package com.digibank.loancredit.api;

import com.digibank.loancredit.domain.model.LoanProduct;
import com.digibank.loancredit.dto.CreateLoanProductRequest;
import com.digibank.loancredit.dto.LoanProductResponse;
import com.digibank.loancredit.service.LoanProductService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.math.BigDecimal;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class LoanProductControllerTest {

    private MockMvc mockMvc;
    private LoanProductService productService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        productService = mock(LoanProductService.class);
        LoanProductController controller = new LoanProductController(productService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    @DisplayName("GET /api/loans/products/active returns 200 OK")
    void testGetActiveProducts() throws Exception {
        LoanProduct prod = new LoanProduct("PERSO_01", "Personal Loan", new BigDecimal("5.0"),
                new BigDecimal("1000"), new BigDecimal("15000"), 6, 36, true);
        prod.setId(1L);

        when(productService.getActiveProducts()).thenReturn(List.of(new LoanProductResponse(prod)));

        mockMvc.perform(get("/api/loans/products/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].code").value("PERSO_01"));
    }

    @Test
    @DisplayName("POST /api/loans/products returns 201 Created")
    void testCreateProduct() throws Exception {
        CreateLoanProductRequest req = new CreateLoanProductRequest(
                "AUTO_01", "Auto Loan", new BigDecimal("4.5"),
                new BigDecimal("5000"), new BigDecimal("40000"), 12, 60, true);

        LoanProduct prod = new LoanProduct(req.getCode(), req.getName(), req.getInterestRate(),
                req.getMinAmount(), req.getMaxAmount(), req.getMinDurationMonths(), req.getMaxDurationMonths(), true);
        prod.setId(2L);

        when(productService.createProduct(any())).thenReturn(new LoanProductResponse(prod));

        mockMvc.perform(post("/api/loans/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("AUTO_01"));
    }
}
