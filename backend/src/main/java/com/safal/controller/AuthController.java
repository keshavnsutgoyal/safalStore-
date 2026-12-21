package com.safal.controller;

import com.safal.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Map;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
  private final AuthService auth;

  public AuthController(AuthService auth) {
    this.auth = auth;
  }

  public record LoginBody(String email, String password) {}

  @GetMapping("/status")
  public Map<String, Object> status(HttpServletRequest req) {
    return Map.of("configured", true, "authenticated", auth.isAuthenticated(req));
  }

  @PostMapping("/login")
  public ResponseEntity<Map<String, Object>> login(
      @RequestBody(required = false) LoginBody body,
      HttpServletRequest req) {
    if (!auth.isSameOrigin(req)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN)
          .body(Map.of("error", "Request origin rejected"));
    }
    String ip = auth.clientIp(req);
    if (auth.isThrottled(ip)) {
      return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
          .body(Map.of("error", "Too many login attempts. Try again in 15 minutes."));
    }
    if (body == null || !auth.verifyCredentials(body.email(), body.password())) {
      return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
          .body(Map.of("error", "Email or password is incorrect."));
    }
    auth.clearThrottle(ip);
    return ResponseEntity.ok()
        .header(HttpHeaders.SET_COOKIE, auth.createSessionCookie(req).toString())
        .body(Map.of("ok", true));
  }

  @PostMapping("/logout")
  public ResponseEntity<Map<String, Object>> logout(HttpServletRequest req) {
    if (!auth.isSameOrigin(req)) {
      return ResponseEntity.status(HttpStatus.FORBIDDEN)
          .body(Map.of("error", "Request origin rejected"));
    }
    return ResponseEntity.ok()
        .header(HttpHeaders.SET_COOKIE, auth.clearSessionCookie(req).toString())
        .body(Map.of("ok", true));
  }
}
