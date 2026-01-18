-- This migration is optional and should only be used in development
-- Comment out or delete for production

-- Create a test admin user
-- Password: Admin@123 (BCrypt hash)
INSERT INTO users (username, email, password, enabled, mfa_enabled)
VALUES (
           'admin',
           'admin@picchi.org',
           '$2a$12$LQv3c1yqBWVHxkd0LHAkCOYz6TtxMQJqhN8/LewY5GyYIr8gDwvDG',
           true,
           false
       );

-- Assign admin role
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u
         CROSS JOIN roles r
WHERE u.username = 'admin'
  AND r.name = 'ROLE_ADMIN';

-- Create a test regular user
-- Password: User@123
INSERT INTO users (username, email, password, enabled, mfa_enabled)
VALUES (
           'testuser',
           'user@picchi.org',
           '$2a$12$YQpJvV5K3JJ4V5K3JJ4V5uX5K3JJ4V5K3JJ4V5K3JJ4V5K3JJ4V5K',
           true,
           false
       );

-- Assign user role
INSERT INTO user_roles (user_id, role_id)
SELECT u.id, r.id
FROM users u
         CROSS JOIN roles r
WHERE u.username = 'testuser'
  AND r.name = 'ROLE_USER';

COMMENT ON TABLE users IS 'Test users created: admin (Admin@123), testuser (User@123)';