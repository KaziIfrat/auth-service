-- View for user summary with role information
CREATE OR REPLACE VIEW v_user_summary AS
SELECT
    u.id,
    u.username,
    u.email,
    u.mfa_enabled,
    u.account_locked,
    u.enabled,
    u.created_at,
    u.last_password_change,
    STRING_AGG(r.name, ', ') AS roles,
    COUNT(rt.id) AS active_sessions
FROM users u
         LEFT JOIN user_roles ur ON u.id = ur.user_id
         LEFT JOIN roles r ON ur.role_id = r.id
         LEFT JOIN refresh_tokens rt ON u.id = rt.user_id AND rt.expiry_date > CURRENT_TIMESTAMP
GROUP BY u.id, u.username, u.email, u.mfa_enabled, u.account_locked, u.enabled, u.created_at, u.last_password_change;

COMMENT ON VIEW v_user_summary IS 'Comprehensive user information with roles and session count';

-- View for recent failed login attempts
CREATE OR REPLACE VIEW v_failed_login_summary AS
SELECT
    username,
    ip_address,
    COUNT(*) AS failed_attempts,
    MAX(attempt_time) AS last_failed_attempt,
    MIN(attempt_time) AS first_failed_attempt
FROM login_attempts
WHERE success = FALSE
  AND attempt_time > CURRENT_TIMESTAMP - INTERVAL '1 hour'
GROUP BY username, ip_address
HAVING COUNT(*) >= 3
ORDER BY failed_attempts DESC;

COMMENT ON VIEW v_failed_login_summary IS 'Recent failed login attempts for security monitoring';

-- View for active sessions
CREATE OR REPLACE VIEW v_active_sessions AS
SELECT
    u.id AS user_id,
    u.username,
    u.email,
    rt.token,
    rt.created_at AS session_started,
    rt.expiry_date AS session_expires,
    rt.ip_address,
    rt.user_agent
FROM refresh_tokens rt
         JOIN users u ON rt.user_id = u.id
WHERE rt.expiry_date > CURRENT_TIMESTAMP
ORDER BY rt.created_at DESC;

COMMENT ON VIEW v_active_sessions IS 'Currently active user sessions';
