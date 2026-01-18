package org.picchi.auth.repository;

import org.picchi.auth.domain.LoginAttempt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface LoginAttemptRepository extends JpaRepository<LoginAttempt, Long> {
    List<LoginAttempt> findByUsernameAndAttemptTimeAfterOrderByAttemptTimeDesc(
            String username, LocalDateTime after);
    List<LoginAttempt> findByIpAddressAndAttemptTimeAfterOrderByAttemptTimeDesc(
            String ipAddress, LocalDateTime after);
    long countByUsernameAndSuccessAndAttemptTimeAfter(
            String username, Boolean success, LocalDateTime after);
}