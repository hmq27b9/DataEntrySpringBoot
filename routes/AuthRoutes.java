// routes/AuthRoutes.java
package routes;

import controllers.AuthController;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
public class AuthRoutes {
    private final AuthController ctrl;

    public AuthRoutes(AuthController ctrl) {
        this.ctrl = ctrl;
    }

    @GetMapping("/login")
    ResponseEntity<Object> loginPage() { return Views.read("starterPages/login.html"); }

    @GetMapping("/dashboard")
    ResponseEntity<Object> dashboardPage() { return Views.read("starterPages/dashboard.html"); }

    @PostMapping("/api/auth/login")
    ResponseEntity<Object> login(@RequestBody AuthController.LoginDto dto) { return ctrl.login(dto); }

    @PostMapping("/api/auth/logout")
    ResponseEntity<Object> logout() { return ctrl.logout(); }

    @GetMapping("/api/auth/me")
    ResponseEntity<Object> me(HttpServletRequest request) { return ctrl.me(request); }
}
