# Authentication Service

A comprehensive Spring Boot microservice for authentication, authorization, and identity security with JWT tokens, MFA, rate limiting, Redis-based token management, and Flyway database migrations.

## Features

### Core Authentication
- **User Registration & Login** with password hashing (BCrypt)
- **JWT Access Tokens** with configurable expiration (1 hour default)
- **Refresh Tokens** stored in DB (7 days default)
- **Token Revocation** with Redis blacklist
- **Secure Logout** with token invalidation

### Token Introspection for Microservices

The `/api/auth/introspect` endpoint is designed for internal microservices to validate tokens. This endpoint:

- **Does not require authentication** (publicly accessible for service-to-service calls)
- Returns detailed token information if valid and active
- Returns `{"active": false}` for invalid, expired, or blacklisted tokens
- Should be called by API gateways or other microservices to validate user tokens

### Usage in Microservices

```java
// Example: Calling from another microservice
public boolean validateUserToken(String token) {
    RestTemplate restTemplate = new RestTemplate();
    
    TokenIntrospectionRequest request = new TokenIntrospectionRequest();
    request.setToken(token);
    
    TokenIntrospectionResponse response = restTemplate.postForObject(
        "http://auth-service:8081/api/auth/introspect",
        request,
        TokenIntrospectionResponse.class
    );
    
    return response != null && response.isActive();
}
```

### Security Considerations for Introspection

1. **Network Isolation**: Deploy auth-service on an internal network
2. **Service Mesh**: Use tools like Istio for service-to-service authentication
3. **API Key**: Consider adding API key validation for introspection endpoint
4. **Rate Limiting**: Implement rate limiting for introspection calls
5. **Caching**: Cache introspection results with short TTL to reduce load

## Security Features
- **Multi-Factor Authentication (MFA)** using TOTP (Time-based One-Time Password)
- **Role-Based Access Control (RBAC)** with Spring Security
- **Rate Limiting** to prevent brute force attacks (5 attempts per 5 minutes)
- **Account Lockout** after failed login attempts (configurable)
- **Password Rotation** with timestamp tracking
- **Password History** to prevent reuse of recent passwords
- **Session Security** with stateless JWT approach

### Audit & Monitoring
- **Comprehensive Audit Logging** for all auth events
- **Login Attempt Tracking** with IP address logging
- **Failed Login Monitoring** for security alerts
- **Automated Token Cleanup** scheduled tasks

### Database Management
- **Flyway Migrations** for version-controlled schema changes
- **Automatic Rollback Support** for safe deployments
- **Database Views** for reporting and analytics
- **Triggers & Functions** for automated data management

## Technology Stack

- **Java 21**
- **Spring Boot 4.0.1**
- **Spring Security 6**
- **Spring Data JPA**
- **Flyway 9.x** for database migrations
- **PostgreSQL** for persistent storage
- **Redis** for token blacklist and rate limiting
- **JWT (JJWT 0.12.3)** for token generation
- **TOTP Library** for MFA implementation
- **Lombok** for boilerplate reduction

## Prerequisites

- Java 21 or higher
- Maven 3.9+
- Docker & Docker Compose (recommended)
- PostgreSQL 15+ (if running locally)
- Redis 7+ (if running locally)

## Quick Start

### Using Docker Compose (Recommended)

```bash
# Clone the repository
git clone git@github.com:KaziIfrat/auth-service.git
cd auth-service

# Start all services
docker-compose up -d

# Check service health
docker-compose ps

# View logs
docker-compose logs -f auth-service
```

The service will be available at `http://localhost:8081`

### Manual Setup

1. **Start PostgreSQL and Redis**

```bash
# Using Docker
docker run -d --name auth-postgres \
  -e POSTGRES_DB=auth_db \
  -e POSTGRES_PASSWORD=postgres \
  -p 5432:5432 postgres:15-alpine

docker run -d --name auth-redis \
  -p 6379:6379 redis:7-alpine
```

2. **Configure Application**

Copy `.env.example` to `.env` and update values:

```bash
cp .env.example .env
# Edit .env with your configurations
```

3. **Run Flyway Migrations**

```bash
# Migrations run automatically on application startup
# To run manually:
mvn flyway:migrate

# To see migration status:
mvn flyway:info

# To clean and re-run (CAUTION: deletes all data):
mvn flyway:clean flyway:migrate
```

4. **Build and Run**

```bash
mvn clean package
java -jar target/auth-service-1.0.0.jar
```

## Database Migrations

### Flyway Migration Files

Migrations are located in `src/main/resources/db/migration/`:

- **V1** - Create roles table
- **V2** - Create users table
- **V3** - Create user_roles junction table
- **V4** - Create refresh_tokens table
- **V5** - Create audit_logs table
- **V6** - Create password_history table
- **V7** - Create login_attempts table
- **V8** - Create database functions and triggers
- **V9** - Create views for reporting
- **V10** - Insert test data (development only)

### Creating New Migrations

```bash
# Create a new migration file
# Format: VX__Description_here.sql
touch src/main/resources/db/migration/V11__Add_new_feature.sql
```

### Migration Commands

```bash
# View migration status
mvn flyway:info

# Run pending migrations
mvn flyway:migrate

# Validate migrations
mvn flyway:validate

# Repair migration history (if needed)
mvn flyway:repair

# Generate baseline (for existing databases)
mvn flyway:baseline
```

## Project Structure

```
org.picchi.auth/
├── AuthServiceApplication.java       # Main application entry point
├── config/                           # Configuration classes
│   ├── SecurityConfig.java           # Spring Security configuration
│   ├── RedisConfig.java              # Redis configuration
│   └── filter/                       # Security filters
│       └── JwtAuthenticationFilter.java
├── controller/                       # REST API controllers
│   ├── AuthController.java           # Authentication endpoints
│   └── HealthController.java         # Health check endpoint
├── domain/                           # Domain entities
│   ├── User.java
│   ├── Role.java
│   ├── RefreshToken.java
│   ├── AuditLog.java
│   ├── PasswordHistory.java
│   └── LoginAttempt.java
├── dto/                               # Data Transfer Objects
│   ├── LoginRequest.java
│   ├── RegisterRequest.java
│   ├── AuthResponse.java
│   ├── RefreshTokenRequest.java
│   ├── TokenIntrospectionRequest.java
│   ├── TokenIntrospectionResponse.java
│   ├── MfaEnableResponse.java
│   ├── ErrorResponse.java
│   └── ApiResponse.java
├── exception/                         # Custom exceptions
│   ├── InvalidCredentialsException.java
│   ├── TokenRefreshException.java
│   ├── UserAlreadyExistsException.java
│   ├── AccountLockedException.java
│   ├── RateLimitExceededException.java
│   └── GlobalExceptionHandler.java
├── repository/                        # Data access layer
│   ├── UserRepository.java
│   ├── RoleRepository.java
│   ├── RefreshTokenRepository.java
│   ├── AuditLogRepository.java
│   ├── PasswordHistoryRepository.java
│   └── LoginAttemptRepository.java
├── service/                           # Business logic
│   ├── AuthService.java
│   ├── JwtService.java
│   ├── CustomUserDetailsService.java
│   ├── TokenBlacklistService.java
│   ├── MfaService.java
│   ├── RateLimitService.java
│   ├── AuditService.java
│   ├── PasswordHistoryService.java
│   ├── LoginAttemptService.java
│   └── TokenCleanupScheduler.java
└── util/                              # Helper utilities
    ├── RequestContextUtil.java
    ├── PasswordValidator.java
    ├── JwtTokenUtil.java
    └── DateTimeUtil.java
```

## API Endpoints

### Authentication

#### Register New User
```http
POST /api/auth/register
Content-Type: application/json

{
  "username": "john_doe",
  "email": "john@example.com",
  "password": "SecurePass123!"
}

Response: 200 OK
{
  "success": true,
  "message": "User registered successfully",
  "data": {
    "accessToken": "eyJhbGc...",
    "refreshToken": "550e8400-e29b-41d4-a716-446655440000",
    "tokenType": "Bearer",
    "expiresIn": 3600
  }
}
```

#### Login
```http
POST /api/auth/login
Content-Type: application/json

{
  "username": "john_doe",
  "password": "SecurePass123!",
  "otpCode": "123456"  // Optional, required if MFA is enabled
}

Response: 200 OK
{
  "success": true,
  "message": "Login successful",
  "data": {
    "accessToken": "eyJhbGc...",
    "refreshToken": "550e8400-e29b-41d4-a716-446655440000",
    "tokenType": "Bearer",
    "expiresIn": 3600,
    "username": "john_doe",
    "roles": ["ROLE_USER"],
    "mfaRequired": false
  }
}
```

#### Refresh Token
```http
POST /api/auth/refresh
Content-Type: application/json

{
  "refreshToken": "550e8400-e29b-41d4-a716-446655440000"
}

Response: 200 OK
{
  "success": true,
  "message": "Token refreshed successfully",
  "data": {
    "accessToken": "eyJhbGc...",
    "refreshToken": "550e8400-e29b-41d4-a716-446655440000",
    "tokenType": "Bearer",
    "expiresIn": 3600
  }
}
```

#### Logout
```http
POST /api/auth/logout
Authorization: Bearer eyJhbGc...

Response: 200 OK
{
  "success": true,
  "message": "Logged out successfully",
  "data": null
}
```

#### Token Introspection (For Internal Services)
```http
POST /api/auth/introspect
Content-Type: application/json

{
  "token": "eyJhbGc..."
}

Response: 200 OK
{
  "active": true,
  "username": "john_doe",
  "subject": "john_doe",
  "userId": 1,
  "roles": ["ROLE_USER"],
  "authorities": ["ROLE_USER"],
  "issuedAt": "2025-01-17T10:30:00",
  "expiresAt": "2025-01-17T11:30:00",
  "tokenType": "Bearer"
}

// Inactive token response
{
  "active": false
}
```

### Multi-Factor Authentication

#### Enable MFA
```http
POST /api/auth/mfa/enable
Authorization: Bearer eyJhbGc...

Response: 200 OK
{
  "success": true,
  "message": "MFA enabled successfully",
  "data": {
    "secret": "JBSWY3DPEHPK3PXP",
    "qrCodeUrl": "data:image/png;base64,iVBORw0KGg...",
    "message": "Scan this QR code with your authenticator app"
  }
}
```

#### Verify MFA
```http
POST /api/auth/mfa/verify?code=123456
Authorization: Bearer eyJhbGc...

Response: 200 OK
{
  "success": true,
  "message": "MFA code verified",
  "data": true
}
```

## Security Features

### Password Requirements
- Minimum 8 characters
- At least one uppercase letter
- At least one lowercase letter
- At least one number
- At least one special character

### Rate Limiting
- Login endpoint: 5 attempts per 5 minutes per username
- Failed attempts trigger exponential backoff
- Account lockout after 5 consecutive failures

### Token Management
- Access tokens expire in 1 hour
- Refresh tokens expire in 7 days
- Tokens are blacklisted on logout
- Expired tokens are cleaned up daily at 2 AM

### Audit Trail
All authentication events are logged:
- User registration
- Login attempts (success/failure)
- Logout events
- Password changes
- MFA enablement/verification
- Token refreshes

## Database Schema

### Core Tables
- `users` - User accounts with security settings
- `roles` - System roles for RBAC
- `user_roles` - Many-to-many user-role mapping
- `refresh_tokens` - Active refresh tokens
- `audit_logs` - Security event logging
- `password_history` - Historical password hashes
- `login_attempts` - Login attempt tracking

### Views
- `v_user_summary` - User information with roles and sessions
- `v_failed_login_summary` - Recent failed login attempts
- `v_active_sessions` - Currently active user sessions

## Monitoring & Health Checks

### Actuator Endpoints
```bash
# Health check
curl http://localhost:8081/actuator/health

# Metrics
curl http://localhost:8081/actuator/metrics
```

### Logs
```bash
# View application logs
docker-compose logs -f auth-service

# View specific log level
docker-compose logs -f auth-service | grep ERROR
```

## Testing

### Run Tests
```bash
mvn test
```

### Test Users (Development Only)
If V10 migration is enabled:
- **Admin**: `admin` / `Admin@123`
- **User**: `testuser` / `User@123`

## Production Deployment

### Environment Variables
```bash
# Required
DATABASE_URL=jdbc:postgresql://prod-db:5432/auth_db
DATABASE_USERNAME=auth_user
DATABASE_PASSWORD=<secure-password>
REDIS_HOST=prod-redis
REDIS_PASSWORD=<secure-password>
JWT_SECRET=<256-bit-secret-key>

# Optional
MAX_FAILED_ATTEMPTS=5
LOCKOUT_DURATION_MINUTES=30
JWT_EXPIRATION=3600000
JWT_REFRESH_EXPIRATION=604800000
```

### Security Checklist
- [ ] Change default JWT secret
- [ ] Use strong database passwords
- [ ] Enable Redis password authentication
- [ ] Remove V10 test data migration
- [ ] Set `spring.jpa.hibernate.ddl-auto=validate`
- [ ] Enable HTTPS/TLS
- [ ] Configure CORS properly
- [ ] Set up database backups
- [ ] Enable application monitoring
- [ ] Configure log aggregation

## Troubleshooting

### Migration Failures
```bash
# Check migration status
mvn flyway:info

# Repair checksum mismatches
mvn flyway:repair

# Force baseline (for existing DB)
mvn flyway:baseline -Dflyway.baselineVersion=0
```

### Common Issues

**"Table already exists"**
- Set `spring.jpa.hibernate.ddl-auto=validate`
- Run `mvn flyway:baseline` for existing databases

**"Token blacklisted"**
- Restart Redis: `docker restart auth-redis`
- Clear Redis: `redis-cli FLUSHALL`

**"Account locked"**
- Manually unlock: `UPDATE users SET account_locked=false WHERE username='user'`
- Or wait for lockout duration to expire

## Contributing

1. Create a feature branch
2. Write/update tests
3. Create migration if schema changes
4. Update documentation
5. Submit pull request

## License

MIT License