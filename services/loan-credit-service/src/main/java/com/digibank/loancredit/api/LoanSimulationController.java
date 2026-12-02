package com.digibank.loancredit.api;

import com.digibank.loancredit.domain.model.LoanProduct;
import com.digibank.loancredit.dto.LoanSimulationResponse;
import com.digibank.loancredit.dto.SimulateLoanRequest;
import com.digibank.loancredit.service.AmortizationService;
import com.digibank.loancredit.service.LoanProductService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/loans/simulation")
public class LoanSimulationController {

    private final AmortizationService amortizationService;
    private final LoanProductService productService;

    public LoanSimulationController(AmortizationService amortizationService, LoanProductService productService) {
        this.amortizationService = amortizationService;
        this.productService = productService;
    }

    @PostMapping
    public ResponseEntity<LoanSimulationResponse> simulate(@Valid @RequestBody SimulateLoanRequest request) {
        LoanProduct product = productService.getProductEntity(request.getProductId());
        LoanSimulationResponse response = amortizationService.simulate(product, request);
        return ResponseEntity.ok(response);
    }
}
