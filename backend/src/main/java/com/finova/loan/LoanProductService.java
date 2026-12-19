package com.finova.loan;

import com.finova.audit.AuditOutcome;
import com.finova.audit.AuditService;
import com.finova.exception.BadRequestException;
import com.finova.exception.ConflictException;
import com.finova.exception.ResourceNotFoundException;
import com.finova.loan.dto.LoanProductResponse;
import com.finova.loan.dto.SaveLoanProductRequest;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class LoanProductService {

    private final LoanTypeRepository loanTypeRepository;
    private final AuditService auditService;

    public LoanProductService(LoanTypeRepository loanTypeRepository, AuditService auditService) {
        this.loanTypeRepository = loanTypeRepository;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public List<LoanProductResponse> listActiveProducts() {
        return loanTypeRepository.findByActiveTrueOrderByCategoryAsc().stream()
                .map(LoanProductResponse::from)
                .toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional(readOnly = true)
    public List<LoanProductResponse> listAllProductsForAdmin() {
        return loanTypeRepository.findAllByOrderByCategoryAsc().stream()
                .map(LoanProductResponse::from)
                .toList();
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public LoanProductResponse createProduct(SaveLoanProductRequest req, UUID adminId, String adminEmail) {
        validateRanges(req);
        String normalizedCode = req.code().trim().toUpperCase();
        if (loanTypeRepository.existsByCodeIgnoreCase(normalizedCode)) {
            throw new ConflictException("A loan product with code " + normalizedCode + " already exists.");
        }

        LoanType lt = new LoanType();
        applyFields(lt, req, normalizedCode);
        lt.setActive(req.active() == null || req.active());
        LoanType saved = loanTypeRepository.save(lt);

        auditService.record(
                adminId, adminEmail, "LOAN_PRODUCT_CREATE", "LOAN_TYPE",
                saved.getId().toString(), AuditOutcome.SUCCESS,
                "Created loan product " + saved.getName() + " at " + saved.getAnnualInterestRate() + "%", null
        );
        return LoanProductResponse.from(saved);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public LoanProductResponse updateProduct(UUID productId, SaveLoanProductRequest req, UUID adminId, String adminEmail) {
        validateRanges(req);
        LoanType lt = loanTypeRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan product not found"));

        BigDecimal previousRate = lt.getAnnualInterestRate();
        applyFields(lt, req, req.code().trim().toUpperCase());
        if (req.active() != null) {
            lt.setActive(req.active());
        }
        LoanType saved = loanTypeRepository.save(lt);

        String desc = previousRate.compareTo(saved.getAnnualInterestRate()) != 0
                ? "Updated loan product " + saved.getName() + " rate from " + previousRate + "% to " + saved.getAnnualInterestRate() + "%"
                : "Updated loan product " + saved.getName();

        auditService.record(
                adminId, adminEmail,
                previousRate.compareTo(saved.getAnnualInterestRate()) != 0 ? "INTEREST_RATE_CHANGE" : "LOAN_PRODUCT_UPDATE",
                "LOAN_TYPE", saved.getId().toString(), AuditOutcome.SUCCESS, desc, null
        );
        return LoanProductResponse.from(saved);
    }

    @PreAuthorize("hasRole('ADMIN')")
    @Transactional
    public LoanProductResponse toggleStatus(UUID productId, boolean active, UUID adminId, String adminEmail) {
        LoanType lt = loanTypeRepository.findById(productId)
                .orElseThrow(() -> new ResourceNotFoundException("Loan product not found"));
        lt.setActive(active);
        LoanType saved = loanTypeRepository.save(lt);
        auditService.record(
                adminId, adminEmail, "LOAN_PRODUCT_STATUS", "LOAN_TYPE",
                saved.getId().toString(), AuditOutcome.SUCCESS,
                "Set loan product " + saved.getName() + " active=" + active, null
        );
        return LoanProductResponse.from(saved);
    }

    private void validateRanges(SaveLoanProductRequest req) {
        if (req.maxAmount().compareTo(req.minAmount()) < 0) {
            throw new BadRequestException("Maximum loan amount must be greater than or equal to minimum amount.");
        }
        if (req.maxTenureMonths() < req.minTenureMonths()) {
            throw new BadRequestException("Maximum tenure months must be greater than or equal to minimum tenure.");
        }
    }

    private void applyFields(LoanType lt, SaveLoanProductRequest req, String code) {
        lt.setCode(code);
        lt.setName(req.name().trim());
        lt.setCategory(req.category());
        lt.setDescription(req.description().trim());
        lt.setMinAmount(req.minAmount().setScale(2, RoundingMode.HALF_UP));
        lt.setMaxAmount(req.maxAmount().setScale(2, RoundingMode.HALF_UP));
        lt.setAnnualInterestRate(req.annualInterestRate().setScale(2, RoundingMode.HALF_UP));
        lt.setMinMonthlyIncome(req.minMonthlyIncome().setScale(2, RoundingMode.HALF_UP));
        lt.setMinTenureMonths(req.minTenureMonths());
        lt.setMaxTenureMonths(req.maxTenureMonths());
        lt.setEligibilityRequirements(req.eligibilityRequirements().trim());
    }
}
