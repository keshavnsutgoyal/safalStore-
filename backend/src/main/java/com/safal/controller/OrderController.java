package com.safal.controller;

import com.safal.model.CustomerOrder;
import com.safal.model.MenuItem;
import com.safal.repo.CustomerOrderRepository;
import com.safal.repo.MenuItemRepository;
import com.safal.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.DecimalFormat;
import java.time.Instant;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class OrderController {
  private final MenuItemRepository menuRepo;
  private final CustomerOrderRepository orderRepo;
  private final AuthService auth;
  private final String businessPhone;

  public OrderController(
      MenuItemRepository menuRepo,
      CustomerOrderRepository orderRepo,
      AuthService auth,
      @Value("${safal.business-phone}") String businessPhone) {
    this.menuRepo = menuRepo;
    this.orderRepo = orderRepo;
    this.auth = auth;
    this.businessPhone = businessPhone;
  }

  public record CartLineRequest(Integer id, Integer variantIndex, Integer quantity) {}
  public record OrderRequest(String customerName, String customerPhone, String note, List<CartLineRequest> items) {}

  @PostMapping("/orders")
  public ResponseEntity<Map<String, Object>> placeOrder(
      @RequestBody(required = false) OrderRequest body,
      HttpServletRequest req) {
    if (!auth.isSameOrigin(req)) return err(HttpStatus.FORBIDDEN, "Request origin rejected");
    if (body == null || body.items() == null || body.items().isEmpty()) {
      return err(HttpStatus.BAD_REQUEST, "Add at least one item to your cart.");
    }

    String name = body.customerName() == null ? "" : body.customerName().trim();
    if (name.isEmpty() || name.length() > 80) {
      return err(HttpStatus.BAD_REQUEST, "Enter your name (1–80 characters).");
    }

    String phone = body.customerPhone() == null ? "" : body.customerPhone().replaceAll("[^0-9]", "");
    if (!phone.matches("^[1-9]\\d{9,14}$")) {
      return err(HttpStatus.BAD_REQUEST, "Enter a valid 10-digit WhatsApp or mobile number.");
    }

    String note = body.note() == null ? "" : body.note().trim();
    if (note.length() > 300) {
      return err(HttpStatus.BAD_REQUEST, "Note must be 300 characters or fewer.");
    }

    List<CustomerOrder.OrderLine> lines = new ArrayList<>();
    long totalPaise = 0;

    for (CartLineRequest line : body.items()) {
      if (line == null || line.id() == null || line.variantIndex() == null || line.quantity() == null) {
        return err(HttpStatus.BAD_REQUEST, "Invalid cart item.");
      }
      int qty = line.quantity();
      if (qty < 1 || qty > 20) return err(HttpStatus.BAD_REQUEST, "Item quantity must be 1–20.");

      MenuItem dish = menuRepo.findById(line.id()).orElse(null);
      if (dish == null || !dish.isAvailable() || dish.getVariants() == null) {
        return err(HttpStatus.BAD_REQUEST, "One of your selected dishes is unavailable.");
      }
      int idx = line.variantIndex();
      if (idx < 0 || idx >= dish.getVariants().size()) {
        return err(HttpStatus.BAD_REQUEST, "Invalid size selected for " + dish.getName() + ".");
      }
      MenuItem.Variant variant = dish.getVariants().get(idx);
      long unitPaise = Math.round(variant.price() * 100.0);
      long linePaise = unitPaise * qty;
      totalPaise += linePaise;
      lines.add(new CustomerOrder.OrderLine(
          dish.getId(),
          dish.getName(),
          variant.label(),
          unitPaise / 100.0,
          qty,
          linePaise / 100.0));
    }

    double total = totalPaise / 100.0;
    long seq = 1001 + orderRepo.count();
    String orderId = "SAFAL-" + seq;
    while (orderRepo.existsByOrderId(orderId)) {
      orderId = "SAFAL-" + (++seq);
    }

    CustomerOrder order = new CustomerOrder();
    order.setOrderId(orderId);
    order.setCustomerName(name);
    order.setCustomerPhone(phone);
    order.setItems(lines);
    order.setTotal(total);
    order.setNote(note);
    order.setStatus("WHATSAPP_REDIRECTED");
    order.setCreatedAt(Instant.now());
    orderRepo.save(order);

    int port = req.getServerPort();
    String baseUrl = req.getScheme() + "://" + req.getServerName()
        + (port <= 0
            || (req.getScheme().equals("http") && port == 80)
            || (req.getScheme().equals("https") && port == 443)
            ? "" : ":" + port);
    String receiptUrl = baseUrl + "/receipt/" + orderId;

    String message = buildWhatsAppMessage(orderId, name, phone, lines, total, note, receiptUrl);
    String whatsappUrl = "https://wa.me/" + businessPhone + "?text="
        + URLEncoder.encode(message, StandardCharsets.UTF_8).replace("+", "%20");

    return ResponseEntity.ok(Map.of(
        "ok", true,
        "orderId", orderId,
        "total", total,
        "receiptUrl", receiptUrl,
        "whatsappUrl", whatsappUrl));
  }

  private static String buildWhatsAppMessage(
      String orderId,
      String customerName,
      String customerPhone,
      List<CustomerOrder.OrderLine> lines,
      double total,
      String note,
      String receiptUrl) {
    List<String> rows = new ArrayList<>();
    rows.add("Hello SAFAL · NSUT Café! Order " + orderId + ":");
    for (CustomerOrder.OrderLine l : lines) {
      String size = "Regular".equals(l.variantLabel()) ? "" : " — " + l.variantLabel();
      rows.add(l.quantity() + " × " + l.name() + size
          + " (" + money(l.unitPrice()) + " each) — " + money(l.lineTotal()));
    }
    rows.add("");
    rows.add("Estimated total: " + money(total));
    rows.add("Name: " + customerName);
    rows.add("Customer phone: " + customerPhone);
    if (!note.isEmpty()) rows.add("Note: " + note);
    rows.add("");
    rows.add("Verified receipt (cannot be edited):");
    rows.add(receiptUrl);
    rows.add("");
    rows.add("Please confirm availability and payment details.");
    return String.join("\n", rows);
  }

  private static String money(double amount) {
    DecimalFormat df = new DecimalFormat("0.##");
    return "₹" + df.format(amount);
  }

  private static ResponseEntity<Map<String, Object>> err(HttpStatus status, String msg) {
    return ResponseEntity.status(status).body(Map.of("error", msg));
  }
}
