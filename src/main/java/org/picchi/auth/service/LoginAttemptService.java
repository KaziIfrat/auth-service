package org.picchi.auth.service;

import org.picchi.auth.domain.LoginAttempt;
import org.picchi.auth.repository.LoginAttemptRepository;
import org.picchi.auth.util.RequestContextUtil;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Service
public class LoginAttemptService {

    private final LoginAttemptRepository loginAttemptRepository;

    public LoginAttemptService(LoginAttemptRepository loginAttemptRepository) {
        this.loginAttemptRepository = loginAttemptRepository;
    }

    @Transactional
    public void recordLoginAttempt(String username, boolean success, String failureReason) {
        LoginAttempt attempt = LoginAttempt.builder()
                .username(username)
                .ipAddress(RequestContextUtil.getClientIpAddress())
                .success(success)
                .failureReason(failureReason)
                .build();

        loginAttemptRepository.save(attempt);
    }

    public long getRecentFailedAttempts(String username, int minutesAgo) {
        LocalDateTime cutoff = LocalDateTime.now().minusMinutes(minutesAgo);
        return loginAttemptRepository.countByUsernameAndSuccessAndAttemptTimeAfter(
                username, false, cutoff);
    }
}