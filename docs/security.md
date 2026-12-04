# Xiao An authentication

The security structure follows the local jobportal project: BCrypt passwords,
custom AuthenticationProvider → ProviderManager, JWT validation before Basic
Authentication, cookie CSRF protection, and localhost:5173 CORS.
There is no role table in Xiao An; authenticated users receive ROLE_USER.

Endpoints (version 1):

- GET /api/1/csrf-token/public returns the CSRF token and sets XSRF-TOKEN.
- POST /api/1/auth/register/public accepts name, email, password, optional mobileNumber.
- POST /api/1/auth/login/public accepts username (email) and password;
  returns message, user, jwtToken. The user response contains no password hash.

Keep the CSRF cookie from the GET request and send its value as X-XSRF-TOKEN
on POST/PUT/PATCH/DELETE, including registration and login. Browser fetch calls
from localhost:5173 need credentials: 'include'. Send Authorization: Bearer <jwtToken>
for protected API calls. Tokens expire after 24 hours; there is no refresh endpoint.
HTTP Basic remains enabled as in jobportal. Unknown paths are denied.

The ignored .env.local file supplies a generated local JWT_SECRET, loaded through
spring.config.import. Deployment should supply JWT_SECRET through the environment
(at least 32 UTF-8 bytes). Keep the key stable across restarts. Replacing it invalidates
existing tokens. Never reuse the local development key in a deployment.

Registration uses the same HaveIBeenPwned password checker as jobportal and makes
an outbound request. It initializes totalStudyTime to zero and rejects duplicate email.
Mobile numbers are optional and are not unique in the current Xiao An schema.

Run ./mvnw test for isolated MVC/security tests. These use a mocked user repository
and password breach checker, so do not verify MySQL persistence or the external service.
