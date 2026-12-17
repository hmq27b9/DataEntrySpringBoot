// controllers/AuthController.java
package controllers;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.exceptions.JWTVerificationException;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.springframework.jdbc.core.simple.JdbcClient;
import models.User;
import org.bouncycastle.crypto.generators.Argon2BytesGenerator;
import org.bouncycastle.crypto.params.Argon2Parameters;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import org.springframework.core.env.Environment;
import org.springframework.dao.DataAccessException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

@Component
public class AuthController implements HandlerInterceptor {
    private static final long TOKEN_TTL_SECS = 3600;

    public record LoginDto(String email, String password) {}

    private final JdbcClient pg;
    private final Algorithm algorithm;
    private final String issuer;
    private final String audience;
    private final boolean secureCookie;

    public AuthController(JdbcClient pg, Environment env) {
        this.pg = pg;
        String secret = env.getProperty("JWT_SECRET", "");
        if (secret.isEmpty()) throw new IllegalStateException("JWT_SECRET missing from .env");
        this.algorithm = Algorithm.HMAC256(secret);
        this.issuer = env.getProperty("JWT_ISSUER", "DataEntryApp");
        this.audience = env.getProperty("JWT_AUDIENCE", "DataEntryApp");
        // Set COOKIE_SECURE=true when serving over HTTPS.
        this.secureCookie = "true".equals(env.getProperty("COOKIE_SECURE"));
    }

    public ResponseEntity<Object> login(LoginDto dto) {
        if (dto.email() == null || dto.email().isBlank()
                || dto.password() == null || dto.password().isBlank()) {
            return error(400, "Email and password required");
        }

        User user;
        try {
            user = pg
                    .sql("SELECT id, username, email, password_hash FROM users WHERE email = ?")
                    .param(dto.email())
                    .query((rs, n) -> new User(rs.getInt("id"), rs.getString("username"),
                            rs.getString("email"), rs.getString("password_hash")))
                    .optional()
                    .orElse(null);
        } catch (DataAccessException e) {
            System.err.println("login query failed: " + e.getMessage());
            return error(500, "database error");
        }

        if (user == null || !verifyArgon2(user.passwordHash(), dto.password())) {
            return error(401, "invalid email or password");
        }

        String token = signToken(user);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, tokenCookie(token, TOKEN_TTL_SECS))
                .body(Map.of(
                        "user", Map.of("id", user.id(), "username", user.username(), "email", user.email()),
                        "token", token));
    }

    public ResponseEntity<Object> me(HttpServletRequest request) {
        DecodedJWT claims = verifyToken(request);
        if (claims == null) return ResponseEntity.status(401).build();

        var user = new HashMap<String, String>();
        for (String key : new String[] {"id", "username", "email"}) {
            user.put(key, claims.getClaim(key).asString());
        }
        return ResponseEntity.ok(Map.of("user", user));
    }

    public ResponseEntity<Object> logout() {
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, tokenCookie("", 0))
                .body(Map.of("message", "Logged out"));
    }

    /** Middleware: rejects requests that don't carry a valid token. */
    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws IOException {
        if (verifyToken(req) != null) return true;
        res.setStatus(401);
        res.setContentType("application/json");
        res.getWriter().write("{\"error\":\"unauthorized\"}");
        return false;
    }

    private DecodedJWT verifyToken(HttpServletRequest request) {
        String token = extractToken(request);
        if (token == null) return null;
        try {
            return JWT.require(algorithm)
                    .withIssuer(issuer)
                    .withAudience(audience)
                    .withClaimPresence("exp")
                    .acceptLeeway(60)
                    .build()
                    .verify(token);
        } catch (JWTVerificationException e) {
            return null;
        }
    }

    private String extractToken(HttpServletRequest request) {
        String bearer = request.getHeader(HttpHeaders.AUTHORIZATION);
        if (bearer != null && bearer.startsWith("Bearer ")) return bearer.substring(7);

        String cookie = request.getHeader(HttpHeaders.COOKIE);
        if (cookie == null) return null;
        for (String part : cookie.split(";")) {
            if (part.trim().startsWith("token=")) return part.trim().substring(6);
        }
        return null;
    }

    // PHC string: $argon2id$v=19$m=65536,t=3,p=4$<salt>$<hash>, parameters in any order.
    static boolean verifyArgon2(String phc, String password) {
        String[] parts = phc.strip().split("\\$");
        if (parts.length != 6) return false;
        try {
            int type = switch (parts[1]) {
                case "argon2id" -> Argon2Parameters.ARGON2_id;
                case "argon2i" -> Argon2Parameters.ARGON2_i;
                case "argon2d" -> Argon2Parameters.ARGON2_d;
                default -> throw new IllegalArgumentException("unknown variant");
            };
            int m = 65536, t = 3, p = 4;
            for (String param : parts[3].split(",")) {
                String[] kv = param.split("=", 2);
                if (kv.length != 2) continue;
                switch (kv[0].strip()) {
                    case "m" -> m = Integer.parseInt(kv[1].strip());
                    case "t" -> t = Integer.parseInt(kv[1].strip());
                    case "p" -> p = Integer.parseInt(kv[1].strip());
                    default -> {}
                }
            }
            byte[] salt = Base64.getDecoder().decode(parts[4]);
            byte[] expected = Base64.getDecoder().decode(parts[5]);

            var generator = new Argon2BytesGenerator();
            generator.init(new Argon2Parameters.Builder(type)
                    .withVersion(Argon2Parameters.ARGON2_VERSION_13)
                    .withMemoryAsKB(m)
                    .withIterations(t)
                    .withParallelism(p)
                    .withSalt(salt)
                    .build());
            byte[] out = new byte[expected.length];
            generator.generateBytes(password.getBytes(StandardCharsets.UTF_8), out);
            return MessageDigest.isEqual(out, expected); // constant-time
        } catch (RuntimeException e) {
            System.err.println("password hash could not be verified: " + e.getMessage());
            return false;
        }
    }

    private String signToken(User u) {
        return JWT.create()
                .withClaim("id", String.valueOf(u.id()))
                .withClaim("email", u.email())
                .withClaim("username", u.username())
                .withExpiresAt(Instant.now().plusSeconds(TOKEN_TTL_SECS))
                .withIssuer(issuer)
                .withAudience(audience)
                .sign(algorithm);
    }

    private String tokenCookie(String value, long maxAge) {
        return "token=" + value + "; HttpOnly; SameSite=Lax; Path=/; Max-Age=" + maxAge
                + (secureCookie ? "; Secure" : "");
    }

    private static ResponseEntity<Object> error(int status, String message) {
        return ResponseEntity.status(status).body(Map.of("error", message));
    }
}
