package org.picchi.auth.repository;

import org.picchi.auth.domain.PasswordHistory;
import org.picchi.auth.domain.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface PasswordHistoryRepository extends JpaRepository<PasswordHistory, Long> {
    List<PasswordHistory> findByUserOrderByChangedAtDesc(User user);
    List<PasswordHistory> findByUserAndChangedAtAfter(User user, LocalDateTime date);
}