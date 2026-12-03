# SAHAYAAK

Sahaayak is a user-friendly digital assistance portal designed to help elderly users access communication, reminders, memories, entertainment, emergency assistance and essential digital services through one simple and accessible interface.

## Authentication implementation (feature/secure-otp-auth)

The frontend uses phone-number OTP verification and a Spring Security server-side HTTP session. It does not issue JWTs. The authenticated principal is stored in the Spring Security context and persisted in the HTTP session. The browser receives a session cookie configured HttpOnly and SameSite=Lax. CSRF protection uses a readable XSRF-TOKEN cookie and X-XSRF-TOKEN header.

### Flow

1. React calls GET /api/auth/csrf to obtain a CSRF token.
2. React sends POST /api/auth/otp/request with an E.164 phone number.
3. The backend generates a six-digit OTP. OtpService stores only an HMAC-SHA256 digest with a five-minute expiry and limits verification to five attempts.
4. OtpDeliveryService logs the OTP only in the explicitly configured local development mode. A real SMS provider must be integrated before production.
5. React submits POST /api/auth/otp/verify.
6. The backend validates the OTP, creates an authenticated SecurityContext and saves it to the HTTP session.
7. GET /api/auth/me returns the authenticated phone number; POST /api/auth/logout invalidates the session.

### Local setup

Requirements: Java 21, Maven wrapper, Node.js, PostgreSQL.

Backend:
```bash
cd backend
export SAHAYAAK_OTP_HMAC_SECRET="$(openssl rand -base64 48)"
export SAHAYAAK_OTP_DELIVERY=console
export SPRING_DATASOURCE_URL=jdbc:postgresql://localhost:5432/sahaayak
export SPRING_DATASOURCE_USERNAME=postgres
export SPRING_DATASOURCE_PASSWORD=your_local_password
./mvnw spring-boot:run
```

In another terminal:
```bash
cd frontend
npm install
npm run dev
```

In development, retrieve the OTP from the backend console. This delivery mode is for local testing only.

### Security limitations before production

- Implement a real SMS provider and fail closed if it is unavailable.
- Replace the in-memory OTP store with Redis or a database and add persistent rate limiting by phone and IP.
- A minimal persistent user table is initialized from backend/src/main/resources/schema.sql. A successful first phone verification creates an account automatically; add explicit invitation/registration policy if the service should be restricted to invited users.
- Configure production cookie Secure=true, HTTPS, trusted CORS origins and deployment-specific SameSite policy.
- Store database and HMAC secrets in a secrets manager, never in Git.
- Add integration tests for CSRF, session fixation, OTP expiry/replay/brute force, logout and protected endpoints.

The OTP console sender and in-memory challenge store are development-only. Do not deploy this branch as production authentication until the listed controls and a real SMS provider are implemented.
