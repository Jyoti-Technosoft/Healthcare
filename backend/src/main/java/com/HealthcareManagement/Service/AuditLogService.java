package com.HealthcareManagement.Service;

import com.HealthcareManagement.Model.AuditLog;
import com.HealthcareManagement.Repository.AuditLogRepository;
import com.HealthcareManagement.Service.impl.UserInfoDetails;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class AuditLogService {

    private static final Logger log = LoggerFactory.getLogger(AuditLogService.class);

    @Autowired
    private AuditLogRepository auditLogRepository;

    public void log(String action, String targetType, String targetId, String details) {
        String actorEmail = "anonymous";
        String actorRole = "ANONYMOUS";
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserInfoDetails principal) {
            actorEmail = principal.getUsername();
            actorRole = principal.getAuthorities().stream()
                    .map(GrantedAuthority::getAuthority)
                    .collect(Collectors.joining(","));
        }
        logAs(actorEmail, actorRole, action, targetType, targetId, details);
    }

    public void logAs(String actorEmail, String actorRole, String action,
                      String targetType, String targetId, String details) {
        try {
            AuditLog entry = new AuditLog();
            entry.setActorEmail(truncate(actorEmail, 250));
            entry.setActorRole(truncate(actorRole, 100));
            entry.setAction(truncate(action, 100));
            entry.setTargetType(truncate(targetType, 100));
            entry.setTargetId(truncate(targetId, 100));
            entry.setDetails(truncate(details, 250));
            entry.setIpAddress(truncate(resolveClientIp(), 64));
            entry.setCreatedTime(LocalDateTime.now());
            auditLogRepository.save(entry);
        } catch (Exception ex) {
            log.warn("Failed to persist audit log entry for action {}: {}", action, ex.getMessage());
        }
    }

    public List<AuditLog> getRecentLogs() {
        return auditLogRepository.findTop100ByOrderByIdDesc();
    }

    private String resolveClientIp() {
        try {
            ServletRequestAttributes attrs = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attrs == null) return "system";
            HttpServletRequest request = attrs.getRequest();
            String forwarded = request.getHeader("X-Forwarded-For");
            if (forwarded != null && !forwarded.isBlank()) {
                return forwarded.split(",")[0].trim();
            }
            return request.getRemoteAddr();
        } catch (Exception ex) {
            return "unknown";
        }
    }

    private String truncate(String val, int maxLen) {
        if (val == null) return null;
        return val.length() <= maxLen ? val : val.substring(0, maxLen);
    }
}
