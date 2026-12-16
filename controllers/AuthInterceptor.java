// controllers/AuthInterceptor.java
package controllers;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;

/** Rejects requests that don't carry a valid token. */
@Component
public class AuthInterceptor implements HandlerInterceptor {
    private final AuthController auth;

    public AuthInterceptor(AuthController auth) {
        this.auth = auth;
    }

    @Override
    public boolean preHandle(HttpServletRequest req, HttpServletResponse res, Object handler) throws IOException {
        if (auth.verifyToken(req) != null) return true;
        res.setStatus(401);
        res.setContentType("application/json");
        res.getWriter().write("{\"error\":\"unauthorized\"}");
        return false;
    }
}
