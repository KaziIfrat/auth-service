package org.picchi.auth.service;

import org.picchi.auth.domain.AuditLog;
import org.picchi.auth.domain.User;
import org.picchi.auth.repository.AuditLogRepository;
import org.picchi.auth.util.RequestContextUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuditService {

    private final AuditLogRepository auditLogRepository;

    public AuditService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    @Transactional
    public void logAuthEvent(User user, String action, String status, String details) {
        AuditLog log = AuditLog.builder()
                .user(user)
                .username(user != null ? user.getUsername() : "anonymous")
                .action(action)
                .status(status)
                .details(details)
                .ipAddress(RequestContextUtil.getClientIpAddress())
                .userAgent(RequestContextUtil.getUserAgent())
                .build();

        auditLogRepository.save(log);
    }

    @Transactional
    public void logAuthEvent(String username, String action, String status, String details) {
        AuditLog log = AuditLog.builder()
                .username(username)
                .action(action)
                .status(status)
                .details(details)
                .ipAddress(RequestContextUtil.getClientIpAddress())
                .userAgent(RequestContextUtil.getUserAgent())
                .build();

        auditLogRepository.save(log);
    }
}