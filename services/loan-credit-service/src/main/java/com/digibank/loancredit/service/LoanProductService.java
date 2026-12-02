package com.digibank.loancredit.service;

import com.digibank.loancredit.domain.model.LoanProduct;
import com.digibank.loancredit.dto.CreateLoanProductRequest;
import com.digibank.loancredit.dto.LoanProductResponse;
import com.digibank.loancredit.dto.UpdateLoanProductRequest;
import com.digibank.loancredit.exception.BusinessValidationException;
import com.digibank.loancredit.exception.ResourceNotFoundException;
import com.digibank.loancredit.repository.LoanProductRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class LoanProductService {

    private final LoanProductRepository productRepository;

    public LoanProductService(LoanProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public LoanProductResponse createProduct(CreateLoanProductRequest request) {
        if (productRepository.existsByCode(request.getCode())) {
            throw new BusinessValidationException("DUPLICATE_PRODUCT_CODE",
                    "Loan product with code '" + request.getCode() + "' already exists.");
        }
        validateProductRules(request.getMinAmount(), request.getMaxAmount(),
                request.getMinDurationMonths(), request.getMaxDurationMonths());

        LoanProduct product = new LoanProduct(
                request.getCode(),
                request.getName(),
                request.getInterestRate(),
                request.getMinAmount(),
                request.getMaxAmount(),
                request.getMinDurationMonths(),
                request.getMaxDurationMonths(),
                request.isActive()
        );
        LoanProduct saved = productRepository.save(product);
        return new LoanProductResponse(saved);
    }

    public LoanProductResponse updateProduct(Long id, UpdateLoanProductRequest request) {
        LoanProduct product = getProductEntity(id);
        validateProductRules(request.getMinAmount(), request.getMaxAmount(),
                request.getMinDurationMonths(), request.getMaxDurationMonths());

        product.setName(request.getName());
        product.setInterestRate(request.getInterestRate());
        product.setMinAmount(request.getMinAmount());
        product.setMaxAmount(request.getMaxAmount());
        product.setMinDurationMonths(request.getMinDurationMonths());
        product.setMaxDurationMonths(request.getMaxDurationMonths());
        if (request.getActive() != null) {
            product.setActive(request.getActive());
        }

        LoanProduct updated = productRepository.save(product);
        return new LoanProductResponse(updated);
    }

    @Transactional(readOnly = true)
    public LoanProductResponse getProductById(Long id) {
        return new LoanProductResponse(getProductEntity(id));
    }

    @Transactional(readOnly = true)
    public LoanProduct getProductEntity(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loan product not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public LoanProductResponse getProductByCode(String code) {
        LoanProduct product = productRepository.findByCode(code)
                .orElseThrow(() -> new ResourceNotFoundException("Loan product not found with code: " + code));
        return new LoanProductResponse(product);
    }

    @Transactional(readOnly = true)
    public Page<LoanProductResponse> getAllProducts(Pageable pageable) {
        return productRepository.findAll(pageable).map(LoanProductResponse::new);
    }

    @Transactional(readOnly = true)
    public List<LoanProductResponse> getActiveProducts() {
        return productRepository.findByActiveTrue().stream()
                .map(LoanProductResponse::new)
                .toList();
    }

    public LoanProductResponse activateProduct(Long id) {
        LoanProduct product = getProductEntity(id);
        product.activate();
        return new LoanProductResponse(productRepository.save(product));
    }

    public LoanProductResponse deactivateProduct(Long id) {
        LoanProduct product = getProductEntity(id);
        product.deactivate();
        return new LoanProductResponse(productRepository.save(product));
    }

    public void deleteProduct(Long id) {
        LoanProduct product = getProductEntity(id);
        productRepository.delete(product);
    }

    private void validateProductRules(java.math.BigDecimal minAmount, java.math.BigDecimal maxAmount,
                                      int minDuration, int maxDuration) {
        if (minAmount.compareTo(maxAmount) > 0) {
            throw new BusinessValidationException("INVALID_AMOUNT_RANGE",
                    "Minimum amount (" + minAmount + ") cannot be greater than maximum amount (" + maxAmount + ")");
        }
        if (minDuration > maxDuration) {
            throw new BusinessValidationException("INVALID_DURATION_RANGE",
                    "Minimum duration (" + minDuration + " months) cannot be greater than maximum duration (" + maxDuration + " months)");
        }
    }
}
