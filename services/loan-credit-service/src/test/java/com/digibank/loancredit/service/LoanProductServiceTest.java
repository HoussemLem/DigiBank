package com.digibank.loancredit.service;

import com.digibank.loancredit.domain.model.LoanProduct;
import com.digibank.loancredit.dto.CreateLoanProductRequest;
import com.digibank.loancredit.dto.LoanProductResponse;
import com.digibank.loancredit.dto.UpdateLoanProductRequest;
import com.digibank.loancredit.exception.BusinessValidationException;
import com.digibank.loancredit.exception.ResourceNotFoundException;
import com.digibank.loancredit.repository.LoanProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LoanProductServiceTest {

    private LoanProductRepository productRepository;
    private LoanProductService productService;

    @BeforeEach
    void setUp() {
        productRepository = mock(LoanProductRepository.class);
        productService = new LoanProductService(productRepository);
    }

    @Test
    @DisplayName("Create product successfully")
    void testCreateProductSuccess() {
        CreateLoanProductRequest req = new CreateLoanProductRequest(
                "MORTGAGE", "Mortgage Loan", new BigDecimal("3.5"),
                new BigDecimal("50000"), new BigDecimal("500000"), 60, 360, true);

        when(productRepository.existsByCode("MORTGAGE")).thenReturn(false);
        when(productRepository.save(any(LoanProduct.class))).thenAnswer(inv -> {
            LoanProduct p = inv.getArgument(0);
            p.setId(1L);
            return p;
        });

        LoanProductResponse res = productService.createProduct(req);
        assertNotNull(res.getId());
        assertEquals("MORTGAGE", res.getCode());
        assertTrue(res.isActive());
    }

    @Test
    @DisplayName("Create product fails on duplicate code")
    void testCreateProductDuplicateCode() {
        CreateLoanProductRequest req = new CreateLoanProductRequest(
                "MORTGAGE", "Mortgage Loan", new BigDecimal("3.5"),
                new BigDecimal("50000"), new BigDecimal("500000"), 60, 360, true);

        when(productRepository.existsByCode("MORTGAGE")).thenReturn(true);

        assertThrows(BusinessValidationException.class, () -> productService.createProduct(req));
    }

    @Test
    @DisplayName("Create product fails when minAmount > maxAmount")
    void testCreateProductInvalidAmountRange() {
        CreateLoanProductRequest req = new CreateLoanProductRequest(
                "BAD_RANGE", "Bad Range", new BigDecimal("3.5"),
                new BigDecimal("100000"), new BigDecimal("50000"), 12, 24, true);

        when(productRepository.existsByCode("BAD_RANGE")).thenReturn(false);

        assertThrows(BusinessValidationException.class, () -> productService.createProduct(req));
    }

    @Test
    @DisplayName("Activate and deactivate product")
    void testActivateDeactivate() {
        LoanProduct prod = new LoanProduct("TEST", "Test", new BigDecimal("4.0"),
                new BigDecimal("1000"), new BigDecimal("10000"), 6, 12, true);
        prod.setId(10L);

        when(productRepository.findById(10L)).thenReturn(Optional.of(prod));
        when(productRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        LoanProductResponse deactivated = productService.deactivateProduct(10L);
        assertFalse(deactivated.isActive());

        LoanProductResponse activated = productService.activateProduct(10L);
        assertTrue(activated.isActive());
    }
}
