package com.finova.beneficiary.dto;

import com.finova.account.AccountStatus;
import com.finova.beneficiary.Beneficiary;
import java.time.Instant;
import java.util.UUID;

public record BeneficiaryResponse(
        UUID id,
        String beneficiaryName,
        String accountNumber,
        String ifscCode,
        String nickname,
        AccountStatus targetAccountStatus,
        Instant createdAt
) {
    public static BeneficiaryResponse from(Beneficiary b, AccountStatus status) {
        return new BeneficiaryResponse(
                b.getId(),
                b.getBeneficiaryName(),
                b.getAccountNumber(),
                b.getIfscCode(),
                b.getNickname(),
                status,
                b.getCreatedAt()
        );
    }
}
