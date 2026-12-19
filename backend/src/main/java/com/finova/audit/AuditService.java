package com.finova.audit;

import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional(propagation = Propagation.REQUIRED)
    public void record(
            UUID actorUserId,
            String actorEmail,
            String action,
            String entityType,
            String entityId,
            AuditOutcome outcome,
            String description,
            String ipAddress
    ) {
        saveEntry(actorUserId, actorEmail, action, entityType, entityId, outcome, description, ipAddress);
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void recordIndependent(
            UUID actorUserId,
            String actorEmail,
            String action,
            String entityType,
            String entityId,
            AuditOutcome outcome,
            String description,
            String ipAddress
    ) {
        saveEntry(actorUserId, actorEmail, action, entityType, entityId, outcome, description, ipAddress);
    }

    private void saveEntry(
            UUID actorUserId,
            String actorEmail,
            String action,
            String entityType,
            String entityId,
            AuditOutcome outcome,
            String description,
            String ipAddress
    ) {
        AuditLog entry = new AuditLog();
        entry.setActorUserId(actorUserId);
        entry.setActorEmail(actorEmail);
        entry.setAction(action);
        entry.setEntityType(entityType);
        entry.setEntityId(entityId);
        entry.setOutcome(outcome);
        entry.setDescription(description != null && description.length() > 500
                ? description.substring(0, 500)
                : description);
        entry.setIpAddress(ipAddress);
        auditLogRepository.save(entry);
    }
}
