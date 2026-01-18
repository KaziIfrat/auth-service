package org.picchi.auth.service;

import org.picchi.auth.repository.RefreshTokenRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDateTime;

@Component
public class TokenCleanupScheduler {

    private static final Logger logger = LoggerFactory.getLogger(TokenCleanupScheduler.class);
    private final RefreshTokenRepository refreshTokenRepository;

    public TokenCleanupScheduler(RefreshTokenRepository refreshTokenRepository) {
        this.refreshTokenRepository = refreshTokenRepository;
    }

    @Scheduled(cron = "0 0 2 * * ?")
    @Transactional
    public void cleanupExpiredTokens() {
        logger.info("Starting cleanup of expired refresh tokens");

        try {
            long deletedCount = refreshTokenRepository
                    .deleteByExpiryDateBefore(LocalDateTime.now());

            logger.info("Cleaned up {} expired refresh tokens", deletedCount);
        } catch (Exception e) {
            logger.error("Error during token cleanup", e);
        }
    }
}