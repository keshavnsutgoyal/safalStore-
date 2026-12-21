package com.safal.service;

import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Service;

@Service
public class AuthService {
  private static final long SESSION_TTL_SECONDS = 8 * 60 * 60L;
  private static final long WINDOW_MS = 15 * 60 * 1000L;

  private final String adminEmail;
  private final String adminPassword;
  private final byte[] secretKey;
  private final Map<String, long[]> attempts = new ConcurrentHashMap<>();

  public AuthService(
      @Value("${safal.admin-email}") String adminEmail,
      @Value("${safal.admin-password}") String adminPassword,
      @Value("${safal.auth-secret:}") String configuredSecret) {
    this.adminEmail = adminEmail.trim().toLowerCase();
    this.adminPassword = adminPassword;
    String secret = configuredSecret == null || configuredSecret.isBlank()
        ? randomHex(32)
        : configuredSecret.trim();
    this.secretKey = secret.getBytes(StandardCharsets.UTF_8);
  }

  public boolean isThrottled(String clientIp) {
    long now = System.currentTimeMillis();
    long[] entry = attempts.compute(clientIp, (k, v) -> {
      if (v == null || v[0] < now - WINDOW_MS) return new long[] { now, 1L };
      v[1]++;
      return v;
    });
    return entry[1] > 5;
  }

  public void clearThrottle(String clientIp) {
    attempts.remove(clientIp);
  }

  public boolean verifyCredentials(String email, String password) {
    if (email == null || password == null) return false;
    return constantTimeEquals(email.trim().toLowerCase(), adminEmail)
        && constantTimeEquals(password, adminPassword);
  }

  public boolean isAuthenticated(HttpServletRequest req) {
    Cookie[] cookies = req.getCookies();
    if (cookies == null) return false;
    String name = cookieName(req);
    for (Cookie c : cookies) {
      if (name.equals(c.getName())) return verifyToken(c.getValue());
    }
    return false;
  }

  public ResponseCookie createSessionCookie(HttpServletRequest req) {
    long exp = System.currentTimeMillis() + SESSION_TTL_SECONDS * 1000L;
    String payload = Base64.getUrlEncoder().withoutPadding()
        .encodeToString((adminEmail + ":" + exp).getBytes(StandardCharsets.UTF_8));
    String token = payload + "." + sign(payload);
    return buildCookie(req, token, SESSION_TTL_SECONDS);
  }

  public ResponseCookie clearSessionCookie(HttpServletRequest req) {
    return buildCookie(req, "", 0);
  }

  public boolean isSameOrigin(HttpServletRequest req) {
    String origin = req.getHeader("Origin");
    if (origin == null || origin.isBlank()) return true;
    String expected = req.getScheme() + "://" + req.getServerName()
        + ((req.getScheme().equals("http") && req.getServerPort() == 80)
            || (req.getScheme().equals("https") && req.getServerPort() == 443)
            ? ""
            : ":" + req.getServerPort());
    return expected.equalsIgnoreCase(origin);
  }

  public String clientIp(HttpServletRequest req) {
    String forwarded = req.getHeader("X-Forwarded-For");
    if (forwarded != null && !forwarded.isBlank()) return forwarded.split(",")[0].trim();
    return req.getRemoteAddr() != null ? req.getRemoteAddr() : "unknown";
  }

  private ResponseCookie buildCookie(HttpServletRequest req, String value, long maxAge) {
    return ResponseCookie.from(cookieName(req), value)
        .path("/")
        .httpOnly(true)
        .secure(req.isSecure())
        .sameSite("Strict")
        .maxAge(maxAge)
        .build();
  }

  private String cookieName(HttpServletRequest req) {
    return req.isSecure() ? "__Host-safal_admin" : "safal_admin";
  }

  private boolean verifyToken(String token) {
    if (token == null) return false;
    int dot = token.indexOf('.');
    if (dot <= 0 || dot == token.length() - 1) return false;
    String payload = token.substring(0, dot);
    String sig = token.substring(dot + 1);
    if (!constantTimeEquals(sig, sign(payload))) return false;
    try {
      String decoded = new String(Base64.getUrlDecoder().decode(payload), StandardCharsets.UTF_8);
      int colon = decoded.lastIndexOf(':');
      if (colon <= 0) return false;
      String email = decoded.substring(0, colon);
      long exp = Long.parseLong(decoded.substring(colon + 1));
      return constantTimeEquals(email, adminEmail) && exp > System.currentTimeMillis();
    } catch (IllegalArgumentException e) {
      return false;
    }
  }

  private String sign(String data) {
    try {
      Mac mac = Mac.getInstance("HmacSHA256");
      mac.init(new SecretKeySpec(secretKey, "HmacSHA256"));
      byte[] raw = mac.doFinal(data.getBytes(StandardCharsets.UTF_8));
      return Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
    } catch (Exception e) {
      throw new IllegalStateException("HMAC failure", e);
    }
  }

  private static boolean constantTimeEquals(String a, String b) {
    return MessageDigest.isEqual(
        a.getBytes(StandardCharsets.UTF_8),
        b.getBytes(StandardCharsets.UTF_8));
  }

  private static String randomHex(int bytes) {
    byte[] buf = new byte[bytes];
    new SecureRandom().nextBytes(buf);
    return HexFormat.of().formatHex(buf);
  }
}
