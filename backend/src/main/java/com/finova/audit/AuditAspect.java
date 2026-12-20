package com.finova.audit;

import com.finova.security.FinovaUserPrincipal;
import java.util.UUID;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/**
 * Spring AOP interceptor that records sanitized audit trails for annotated domain operations
 * without exposing passwords, JWT tokens, or sensitive document payloads.
 */
@Aspect
@Component
public class AuditAspect {

    private final AuditService auditService;

    public AuditAspect(AuditService auditService) {
        this.auditService = auditService;
    }

    @Around("@annotation(auditedAction)")
    public Object logAnnotatedAction(ProceedingJoinPoint pjp, AuditedAction auditedAction) throws Throwable {
        UUID actorId = null;
        String actorEmail = "SYSTEM";
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof FinovaUserPrincipal principal) {
            actorId = principal.getUserId();
            actorEmail = principal.getEmail();
        } else if (auth != null && auth.getName() != null) {
            actorEmail = auth.getName();
        }

        String entityId = extractFirstUuid(pjp.getArgs());
        String methodName = pjp.getSignature().getName();
        try {
            Object result = pjp.proceed();
            auditService.recordIndependent(
                    actorId,
                    actorEmail,
                    auditedAction.action(),
                    auditedAction.entityType(),
                    entityId,
                    AuditOutcome.SUCCESS,
                    "AOP audited operation: " + methodName,
                    null
            );
            return result;
        } catch (Throwable ex) {
            auditService.recordIndependent(
                    actorId,
                    actorEmail,
                    auditedAction.action(),
                    auditedAction.entityType(),
                    entityId,
                    AuditOutcome.FAILURE,
                    "AOP audited failure in " + methodName + ": " + sanitizeMessage(ex.getMessage()),
                    null
            );
            throw ex;
        }
    }

    private String extractFirstUuid(Object[] args) {
        if (args == null) {
            return null;
        }
        for (Object arg : args) {
            if (arg instanceof UUID uuid) {
                return uuid.toString();
            }
        }
        return null;
    }

    private String sanitizeMessage(String raw) {
        if (raw == null || raw.isBlank()) {
            return "Operation failed";
        }
        return raw.replaceAll("(?i)(password|token|secret)=[^\\s,;]+", "$1=[REDACTED]");
    }
}
