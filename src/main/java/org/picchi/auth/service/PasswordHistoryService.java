package org.picchi.auth.service;

import org.picchi.auth.domain.PasswordHistory;
import org.picchi.auth.domain.User;
import org.picchi.auth.repository.PasswordHistoryRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class PasswordHistoryService {

    private final PasswordHistoryRepository passwordHistoryRepository;
    private final PasswordEncoder passwordEncoder;

    private static final int PASSWORD_HISTORY_LIMIT = 5;
    private static final int PASSWORD_REUSE_MONTHS = 12;

    public PasswordHistoryService(PasswordHistoryRepository passwordHistoryRepository,
                                  PasswordEncoder passwordEncoder) {
        this.passwordHistoryRepository = passwordHistoryRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void savePasswordHistory(User user, String newPasswordHash) {
        PasswordHistory history = PasswordHistory.builder()
                .user(user)
                .passwordHash(newPasswordHash)
                .build();

        passwordHistoryRepository.save(history);

        List<PasswordHistory> histories = passwordHistoryRepository
                .findByUserOrderByChangedAtDesc(user);

        if (histories.size() > PASSWORD_HISTORY_LIMIT) {
            List<PasswordHistory> toDelete = histories
                    .subList(PASSWORD_HISTORY_LIMIT, histories.size());
            passwordHistoryRepository.deleteAll(toDelete);
        }
    }

    public boolean isPasswordReused(User user, String newPassword) {
        LocalDateTime cutoffDate = LocalDateTime.now()
                .minusMonths(PASSWORD_REUSE_MONTHS);

        List<PasswordHistory> recentPasswords = passwordHistoryRepository
                .findByUserAndChangedAtAfter(user, cutoffDate);

        for (PasswordHistory history : recentPasswords) {
            if (passwordEncoder.matches(newPassword, history.getPasswordHash())) {
                return true;
            }
        }

        return false;
    }
}