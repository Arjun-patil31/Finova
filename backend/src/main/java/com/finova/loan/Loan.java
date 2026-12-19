package com.finova.loan;

import com.finova.account.BankAccount;
import com.finova.common.BaseEntity;
import com.finova.user.User;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

@Entity
@Table(name = "loans")
public class Loan extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "loan_number", nullable = false, unique = true, length = 40)
    private String loanNumber;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false, unique = true)
    private LoanApplication application;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "loan_type_id", nullable = false)
    private LoanType loanType;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "disbursement_account_id", nullable = false)
    private BankAccount disbursementAccount;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "repayment_account_id", nullable = false)
    private BankAccount repaymentAccount;

    @Column(name = "loan_name", nullable = false, length = 100)
    private String loanName;

    @Column(name = "principal_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal principalAmount;

    @Column(name = "annual_interest_rate", nullable = false, precision = 6, scale = 2)
    private BigDecimal annualInterestRate;

    @Column(name = "tenure_months", nullable = false)
    private int tenureMonths;

    @Column(name = "monthly_emi", nullable = false, precision = 19, scale = 2)
    private BigDecimal monthlyEmi;

    @Column(name = "total_interest_payable", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalInterestPayable;

    @Column(name = "total_payable", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalPayable;

    @Column(name = "outstanding_principal", nullable = false, precision = 19, scale = 2)
    private BigDecimal outstandingPrincipal;

    @Column(name = "total_principal_paid", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalPrincipalPaid = BigDecimal.ZERO.setScale(2);

    @Column(name = "total_interest_paid", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalInterestPaid = BigDecimal.ZERO.setScale(2);

    @Column(name = "total_penalty_paid", nullable = false, precision = 19, scale = 2)
    private BigDecimal totalPenaltyPaid = BigDecimal.ZERO.setScale(2);

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LoanStatus status = LoanStatus.ACTIVE;

    @Column(name = "auto_debit_enabled", nullable = false)
    private boolean autoDebitEnabled;

    @Column(name = "auto_debit_consent_at")
    private Instant autoDebitConsentAt;

    @Column(name = "disbursed_by_user_id")
    private UUID disbursedByUserId;

    @Column(name = "disbursement_transaction_id")
    private UUID disbursementTransactionId;

    @Column(name = "disbursed_at", nullable = false)
    private Instant disbursedAt = Instant.now();

    @Column(name = "closed_at")
    private Instant closedAt;

    @Column(name = "closure_type", length = 30)
    private String closureType;

    @Column(name = "next_due_date")
    private LocalDate nextDueDate;

    @Version
    private long version;

    public UUID getId() {
        return id;
    }

    public String getLoanNumber() {
        return loanNumber;
    }

    public void setLoanNumber(String loanNumber) {
        this.loanNumber = loanNumber;
    }

    public LoanApplication getApplication() {
        return application;
    }

    public void setApplication(LoanApplication application) {
        this.application = application;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public LoanType getLoanType() {
        return loanType;
    }

    public void setLoanType(LoanType loanType) {
        this.loanType = loanType;
    }

    public BankAccount getDisbursementAccount() {
        return disbursementAccount;
    }

    public void setDisbursementAccount(BankAccount disbursementAccount) {
        this.disbursementAccount = disbursementAccount;
    }

    public BankAccount getRepaymentAccount() {
        return repaymentAccount;
    }

    public void setRepaymentAccount(BankAccount repaymentAccount) {
        this.repaymentAccount = repaymentAccount;
    }

    public String getLoanName() {
        return loanName;
    }

    public void setLoanName(String loanName) {
        this.loanName = loanName;
    }

    public BigDecimal getPrincipalAmount() {
        return principalAmount;
    }

    public void setPrincipalAmount(BigDecimal principalAmount) {
        this.principalAmount = principalAmount;
    }

    public BigDecimal getAnnualInterestRate() {
        return annualInterestRate;
    }

    public void setAnnualInterestRate(BigDecimal annualInterestRate) {
        this.annualInterestRate = annualInterestRate;
    }

    public int getTenureMonths() {
        return tenureMonths;
    }

    public void setTenureMonths(int tenureMonths) {
        this.tenureMonths = tenureMonths;
    }

    public BigDecimal getMonthlyEmi() {
        return monthlyEmi;
    }

    public void setMonthlyEmi(BigDecimal monthlyEmi) {
        this.monthlyEmi = monthlyEmi;
    }

    public BigDecimal getTotalInterestPayable() {
        return totalInterestPayable;
    }

    public void setTotalInterestPayable(BigDecimal totalInterestPayable) {
        this.totalInterestPayable = totalInterestPayable;
    }

    public BigDecimal getTotalPayable() {
        return totalPayable;
    }

    public void setTotalPayable(BigDecimal totalPayable) {
        this.totalPayable = totalPayable;
    }

    public BigDecimal getOutstandingPrincipal() {
        return outstandingPrincipal;
    }

    public void setOutstandingPrincipal(BigDecimal outstandingPrincipal) {
        this.outstandingPrincipal = outstandingPrincipal;
    }

    public BigDecimal getTotalPrincipalPaid() {
        return totalPrincipalPaid;
    }

    public void setTotalPrincipalPaid(BigDecimal totalPrincipalPaid) {
        this.totalPrincipalPaid = totalPrincipalPaid;
    }

    public BigDecimal getTotalInterestPaid() {
        return totalInterestPaid;
    }

    public void setTotalInterestPaid(BigDecimal totalInterestPaid) {
        this.totalInterestPaid = totalInterestPaid;
    }

    public BigDecimal getTotalPenaltyPaid() {
        return totalPenaltyPaid;
    }

    public void setTotalPenaltyPaid(BigDecimal totalPenaltyPaid) {
        this.totalPenaltyPaid = totalPenaltyPaid;
    }

    public LoanStatus getStatus() {
        return status;
    }

    public void setStatus(LoanStatus status) {
        this.status = status;
    }

    public boolean isAutoDebitEnabled() {
        return autoDebitEnabled;
    }

    public void setAutoDebitEnabled(boolean autoDebitEnabled) {
        this.autoDebitEnabled = autoDebitEnabled;
    }

    public Instant getAutoDebitConsentAt() {
        return autoDebitConsentAt;
    }

    public void setAutoDebitConsentAt(Instant autoDebitConsentAt) {
        this.autoDebitConsentAt = autoDebitConsentAt;
    }

    public UUID getDisbursedByUserId() {
        return disbursedByUserId;
    }

    public void setDisbursedByUserId(UUID disbursedByUserId) {
        this.disbursedByUserId = disbursedByUserId;
    }

    public UUID getDisbursementTransactionId() {
        return disbursementTransactionId;
    }

    public void setDisbursementTransactionId(UUID disbursementTransactionId) {
        this.disbursementTransactionId = disbursementTransactionId;
    }

    public Instant getDisbursedAt() {
        return disbursedAt;
    }

    public void setDisbursedAt(Instant disbursedAt) {
        this.disbursedAt = disbursedAt;
    }

    public Instant getClosedAt() {
        return closedAt;
    }

    public void setClosedAt(Instant closedAt) {
        this.closedAt = closedAt;
    }

    public String getClosureType() {
        return closureType;
    }

    public void setClosureType(String closureType) {
        this.closureType = closureType;
    }

    public LocalDate getNextDueDate() {
        return nextDueDate;
    }

    public void setNextDueDate(LocalDate nextDueDate) {
        this.nextDueDate = nextDueDate;
    }

    public long getVersion() {
        return version;
    }
}
