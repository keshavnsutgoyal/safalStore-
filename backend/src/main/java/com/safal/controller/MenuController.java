package com.safal.controller;

import com.safal.model.MenuItem;
import com.safal.repo.MenuItemRepository;
import com.safal.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Sort;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class MenuController {
  private static final Set<String> CATEGORIES = Set.of("Food", "Drinks", "Mojitos");
  private final MenuItemRepository menuRepo;
  private final AuthService auth;
  private final String businessPhone;

  public MenuController(
      MenuItemRepository menuRepo,
      AuthService auth,
      @Value("${safal.business-phone}") String businessPhone) {
    this.menuRepo = menuRepo;
    this.auth = auth;
    this.businessPhone = businessPhone;
  }

  public record DishRequest(
      String name,
      String category,
      String portion,
      Boolean available,
      String image,
      List<MenuItem.Variant> variants) {}

  @GetMapping("/menu")
  public Map<String, Object> listMenu(HttpServletRequest req) {
    return Map.of(
        "menu", menuRepo.findAll(Sort.by("id")),
        "phone", businessPhone,
        "isAdmin", auth.isAuthenticated(req));
  }

  @PostMapping("/admin/menu")
  public ResponseEntity<Map<String, Object>> addDish(
      @RequestBody(required = false) DishRequest body,
      HttpServletRequest req) {
    if (!auth.isSameOrigin(req)) return err(HttpStatus.FORBIDDEN, "Request origin rejected");
    if (!auth.isAuthenticated(req)) return err(HttpStatus.UNAUTHORIZED, "Please log in as the café admin.");
    String problem = validate(body);
    if (problem != null) return err(HttpStatus.BAD_REQUEST, problem);

    int nextId = menuRepo.findTopByOrderByIdDesc()
        .map(m -> m.getId() + 1)
        .orElse(101);
    MenuItem item = new MenuItem();
    item.setId(nextId);
    applyDish(item, body, defaultGroup(body.category()));
    menuRepo.save(item);
    return ResponseEntity.ok(Map.of("ok", true, "id", nextId));
  }

  @PutMapping("/admin/menu/{id}")
  public ResponseEntity<Map<String, Object>> editDish(
      @PathVariable int id,
      @RequestBody(required = false) DishRequest body,
      HttpServletRequest req) {
    if (!auth.isSameOrigin(req)) return err(HttpStatus.FORBIDDEN, "Request origin rejected");
    if (!auth.isAuthenticated(req)) return err(HttpStatus.UNAUTHORIZED, "Please log in as the café admin.");
    String problem = validate(body);
    if (problem != null) return err(HttpStatus.BAD_REQUEST, problem);

    MenuItem item = menuRepo.findById(id).orElse(null);
    if (item == null) return err(HttpStatus.NOT_FOUND, "Dish not found");
    String group = body.category().equals(item.getCategory())
        ? item.getGroup()
        : defaultGroup(body.category());
    applyDish(item, body, group);
    menuRepo.save(item);
    return ResponseEntity.ok(Map.of("ok", true, "id", id));
  }

  private static void applyDish(MenuItem item, DishRequest body, String group) {
    String name = body.name().trim();
    item.setName(name);
    item.setCategory(body.category());
    item.setGroup(group);
    item.setPortion(body.portion() == null ? "" : body.portion().trim());
    item.setAvailable(Boolean.TRUE.equals(body.available()));
    item.setVariants(body.variants().stream()
        .map(v -> new MenuItem.Variant(v.label().trim(), Math.round(v.price() * 100.0) / 100.0))
        .toList());
    item.setImage(resolveImage(body.image(), name, group, body.category()));
    item.setUpdatedAt(Instant.now());
  }

  private static String validate(DishRequest b) {
    if (b == null || b.name() == null || b.name().trim().isEmpty() || b.name().length() > 100) {
      return "Check the dish name.";
    }
    if (b.category() == null || !CATEGORIES.contains(b.category()) || b.available() == null) {
      return "Check the dish category and availability.";
    }
    if (b.portion() != null && b.portion().length() > 60) {
      return "Portion note must be at most 60 characters.";
    }
    if (b.variants() == null || b.variants().isEmpty() || b.variants().size() > 4) {
      return "Add between 1 and 4 price options.";
    }
    Set<String> seen = new HashSet<>();
    for (MenuItem.Variant v : b.variants()) {
      if (v == null || v.label() == null || v.label().trim().isEmpty() || v.label().length() > 30) {
        return "Check the size labels.";
      }
      if (!seen.add(v.label().trim())) return "Size labels must be unique.";
      if (!Double.isFinite(v.price()) || v.price() < 1 || v.price() > 10000) {
        return "Check the dish prices (₹1–₹10,000).";
      }
    }
    if (b.image() != null && !b.image().isBlank() && !isAllowedImage(b.image().trim())) {
      return "Image must be a local /images/*.jpg path or an https:// URL.";
    }
    return null;
  }

  private static boolean isAllowedImage(String img) {
    return img.matches("^/images/[a-z0-9-]+\\.jpg$") || img.startsWith("https://");
  }

  private static String resolveImage(String requested, String name, String group, String cat) {
    if (requested != null && !requested.isBlank() && isAllowedImage(requested.trim())) {
      return requested.trim();
    }
    String n = name.toLowerCase(), g = group == null ? "" : group;
    if ("Mojitos".equals(cat) || n.contains("mojito") || n.contains("soda")) return "/images/mojito.jpg";
    if ("Shakes".equals(g) || n.contains("shake")) return "/images/shake.jpg";
    if ("Juices".equals(g) || n.contains("juice")) return "/images/juice.jpg";
    if ("Tea & coffee".equals(g) || n.contains("coffee") || n.contains("tea") || n.contains("chai")) return "/images/coffee.jpg";
    if ("Maggi".equals(g) || "Yippee noodles".equals(g) || n.contains("maggi") || n.contains("yippee")) return "/images/maggi.jpg";
    if ("Pasta".equals(g) || n.contains("pasta")) return "/images/pasta.jpg";
    if ("Sandwiches".equals(g) || n.contains("sandwich")) return "/images/sandwich.jpg";
    if (n.contains("momo")) return "/images/momos.jpg";
    if (n.contains("potato")) return "/images/chilli-potato.jpg";
    if ("Burgers".equals(g) || n.contains("burger")) return "/images/burger.jpg";
    if (n.contains("noodle")) return "/images/noodles.jpg";
    return "/images/fries.jpg";
  }

  private static String defaultGroup(String category) {
    return switch (category) {
      case "Food" -> "More food";
      case "Drinks" -> "More drinks";
      default -> "Mojitos";
    };
  }

  private static ResponseEntity<Map<String, Object>> err(HttpStatus status, String msg) {
    return ResponseEntity.status(status).body(Map.of("error", msg));
  }
}
