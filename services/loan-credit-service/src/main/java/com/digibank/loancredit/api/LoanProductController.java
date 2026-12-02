package com.digibank.loancredit.api;

import com.digibank.loancredit.dto.CreateLoanProductRequest;
import com.digibank.loancredit.dto.LoanProductResponse;
import com.digibank.loancredit.dto.UpdateLoanProductRequest;
import com.digibank.loancredit.service.LoanProductService;
import com.digibank.loancredit.util.SecurityUtils;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/loans/products")
public class LoanProductController {

    private final LoanProductService productService;

    public LoanProductController(LoanProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ResponseEntity<?> getProducts(@PageableDefault(size = 20) Pageable pageable) {
        if (SecurityUtils.isAdministrator() || SecurityUtils.isBankAgent()) {
            Page<LoanProductResponse> page = productService.getAllProducts(pageable);
            return ResponseEntity.ok(page);
        } else {
            List<LoanProductResponse> active = productService.getActiveProducts();
            return ResponseEntity.ok(active);
        }
    }

    @GetMapping("/active")
    public ResponseEntity<List<LoanProductResponse>> getActiveProducts() {
        return ResponseEntity.ok(productService.getActiveProducts());
    }

    @GetMapping("/{id}")
    public ResponseEntity<LoanProductResponse> getProductById(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    @GetMapping("/code/{code}")
    public ResponseEntity<LoanProductResponse> getProductByCode(@PathVariable String code) {
        return ResponseEntity.ok(productService.getProductByCode(code));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public ResponseEntity<LoanProductResponse> createProduct(@Valid @RequestBody CreateLoanProductRequest request) {
        LoanProductResponse created = productService.createProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public ResponseEntity<LoanProductResponse> updateProduct(@PathVariable Long id,
                                                             @Valid @RequestBody UpdateLoanProductRequest request) {
        return ResponseEntity.ok(productService.updateProduct(id, request));
    }

    @PatchMapping("/{id}/activate")
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public ResponseEntity<LoanProductResponse> activateProduct(@PathVariable Long id) {
        return ResponseEntity.ok(productService.activateProduct(id));
    }

    @PatchMapping("/{id}/deactivate")
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public ResponseEntity<LoanProductResponse> deactivateProduct(@PathVariable Long id) {
        return ResponseEntity.ok(productService.deactivateProduct(id));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMINISTRATOR')")
    public ResponseEntity<Void> deleteProduct(@PathVariable Long id) {
        productService.deleteProduct(id);
        return ResponseEntity.noContent().build();
    }
}
