package com.safal.controller;

import com.safal.model.CustomerOrder;
import com.safal.repo.CustomerOrderRepository;
import java.text.DecimalFormat;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class ReceiptController {
  private static final DateTimeFormatter IST_FMT =
      DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a").withZone(ZoneId.of("Asia/Kolkata"));
  private final CustomerOrderRepository orderRepo;

  public ReceiptController(CustomerOrderRepository orderRepo) {
    this.orderRepo = orderRepo;
  }

  @GetMapping(value = "/receipt/{orderId}", produces = MediaType.TEXT_HTML_VALUE)
  public ResponseEntity<String> receipt(@PathVariable String orderId) {
    if (orderId == null || !orderId.matches("^[A-Za-z0-9-]{3,40}$")) {
      return notFound();
    }
    CustomerOrder order = orderRepo.findByOrderId(orderId).orElse(null);
    if (order == null) {
      return notFound();
    }

    StringBuilder rows = new StringBuilder();
    if (order.getItems() != null) {
      for (CustomerOrder.OrderLine l : order.getItems()) {
        String size = "Regular".equals(l.variantLabel()) ? "" : " · " + esc(l.variantLabel());
        rows.append("<tr><td><strong>")
            .append(esc(l.name()))
            .append("</strong><br><small>")
            .append(l.quantity()).append(" × ").append(money(l.unitPrice())).append(size)
            .append("</small></td><td class=\"amt\">")
            .append(money(l.lineTotal()))
            .append("</td></tr>");
      }
    }

    String noteHtml = (order.getNote() == null || order.getNote().isBlank())
        ? ""
        : "<div class=\"note\"><strong>Note:</strong> " + esc(order.getNote()) + "</div>";
    String time = order.getCreatedAt() == null ? "" : IST_FMT.format(order.getCreatedAt()) + " IST";

    String html = """
        <!doctype html>
        <html lang="en">
        <head>
          <meta charset="UTF-8">
          <meta name="viewport" content="width=device-width,initial-scale=1">
          <title>%s · SAFAL Verified Receipt</title>
          <style>
            *{box-sizing:border-box}
            body{margin:0;padding:24px 16px;background:#f4f7f5;color:#253a58;font-family:-apple-system,BlinkMacSystemFont,'Segoe UI',Roboto,sans-serif}
            .card{max-width:460px;margin:0 auto;background:#fff;border:1px solid #d9e2dc;border-radius:14px;overflow:hidden;box-shadow:0 8px 28px rgba(24,84,61,.08)}
            .head{background:#18543d;color:#fff;padding:22px 24px}
            .badge{display:inline-block;background:rgba(255,255,255,.18);border-radius:999px;padding:4px 10px;font-size:11px;font-weight:700;letter-spacing:.04em;margin-bottom:10px}
            .head h1{margin:0;font-size:22px}
            .head p{margin:4px 0 0;opacity:.9;font-size:13px}
            .body{padding:20px 24px}
            .meta{display:grid;grid-template-columns:1fr 1fr;gap:10px;padding-bottom:14px;border-bottom:1px solid #e6ece8;font-size:13px}
            .meta span{display:block;color:#687485;font-size:11px;text-transform:uppercase;letter-spacing:.04em}
            .meta strong{font-size:14px;color:#253a58}
            table{width:100%%;border-collapse:collapse;margin:10px 0}
            td{padding:10px 0;border-bottom:1px dashed #e2e8e4;vertical-align:top;font-size:14px}
            td small{color:#687485;font-size:12px}
            td.amt{text-align:right;font-weight:600;white-space:nowrap}
            .note{margin-top:12px;background:#f8faf9;border-left:3px solid #18543d;padding:10px 12px;font-size:13px;border-radius:6px}
            .total{display:flex;justify-content:space-between;align-items:center;margin-top:16px;padding-top:14px;border-top:2px solid #253a58}
            .total span{font-size:16px;font-weight:700}
            .total strong{font-size:22px;color:#18543d}
            .foot{padding:14px 24px;background:#f8faf9;border-top:1px solid #e6ece8;font-size:12px;color:#687485;text-align:center}
          </style>
        </head>
        <body>
          <div class="card">
            <div class="head">
              <div class="badge">✓ VERIFIED ORDER RECEIPT</div>
              <h1>%s</h1>
              <p>SAFAL · NSUT Campus Café%s</p>
            </div>
            <div class="body">
              <div class="meta">
                <div><span>Customer</span><strong>%s</strong></div>
                <div><span>Phone</span><strong>%s</strong></div>
              </div>
              <table>%s</table>
              %s
              <div class="total"><span>Verified Total</span><strong>%s</strong></div>
            </div>
            <div class="foot">Loaded directly from SAFAL Café database · Cannot be edited</div>
          </div>
        </body>
        </html>
        """.formatted(
            esc(order.getOrderId()),
            esc(order.getOrderId()),
            time.isEmpty() ? "" : " · " + esc(time),
            esc(order.getCustomerName()),
            esc(order.getCustomerPhone()),
            rows,
            noteHtml,
            money(order.getTotal()));

    return ResponseEntity.ok()
        .contentType(MediaType.parseMediaType("text/html;charset=UTF-8"))
        .body(html);
  }

  private static ResponseEntity<String> notFound() {
    return ResponseEntity.status(HttpStatus.NOT_FOUND)
        .contentType(MediaType.parseMediaType("text/html;charset=UTF-8"))
        .body("<!doctype html><meta name=\"viewport\" content=\"width=device-width,initial-scale=1\">"
            + "<body style=\"font-family:sans-serif;text-align:center;padding:48px 16px;color:#253a58\">"
            + "<h2>Receipt not found</h2><p>Please check the order number.</p></body>");
  }

  private static String money(double amount) {
    DecimalFormat df = new DecimalFormat("0.##");
    return "₹" + df.format(amount);
  }

  private static String esc(String s) {
    if (s == null) return "";
    return s.replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("'", "&#39;");
  }
}
