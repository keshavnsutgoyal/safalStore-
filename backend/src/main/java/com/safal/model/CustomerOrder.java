package com.safal.model;

import java.time.Instant;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "orders")
public class CustomerOrder {
  @Id
  private String mongoId;

  @Indexed(unique = true)
  private String orderId;
  private String customerName;
  private String customerPhone;
  private List<OrderLine> items;
  private double total;
  private String note;
  private String status;
  private Instant createdAt;

  public record OrderLine(
      int itemId,
      String name,
      String variantLabel,
      double unitPrice,
      int quantity,
      double lineTotal) {}

  public String getMongoId() { return mongoId; }
  public void setMongoId(String mongoId) { this.mongoId = mongoId; }
  public String getOrderId() { return orderId; }
  public void setOrderId(String orderId) { this.orderId = orderId; }
  public String getCustomerName() { return customerName; }
  public void setCustomerName(String customerName) { this.customerName = customerName; }
  public String getCustomerPhone() { return customerPhone; }
  public void setCustomerPhone(String customerPhone) { this.customerPhone = customerPhone; }
  public List<OrderLine> getItems() { return items; }
  public void setItems(List<OrderLine> items) { this.items = items; }
  public double getTotal() { return total; }
  public void setTotal(double total) { this.total = total; }
  public String getNote() { return note; }
  public void setNote(String note) { this.note = note; }
  public String getStatus() { return status; }
  public void setStatus(String status) { this.status = status; }
  public Instant getCreatedAt() { return createdAt; }
  public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
}
