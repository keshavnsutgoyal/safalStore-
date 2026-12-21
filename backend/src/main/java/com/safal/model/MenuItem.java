package com.safal.model;

import java.time.Instant;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "menu_items")
public class MenuItem {
  @Id
  private String mongoId;

  @Indexed(unique = true)
  private Integer id;
  private String name;
  private String category;
  private String group;
  private String portion;
  private String image;
  private boolean available = true;
  private List<Variant> variants;
  private Instant updatedAt;

  public record Variant(String label, double price) {}

  public String getMongoId() { return mongoId; }
  public void setMongoId(String mongoId) { this.mongoId = mongoId; }
  public Integer getId() { return id; }
  public void setId(Integer id) { this.id = id; }
  public String getName() { return name; }
  public void setName(String name) { this.name = name; }
  public String getCategory() { return category; }
  public void setCategory(String category) { this.category = category; }
  public String getGroup() { return group; }
  public void setGroup(String group) { this.group = group; }
  public String getPortion() { return portion; }
  public void setPortion(String portion) { this.portion = portion; }
  public String getImage() { return image; }
  public void setImage(String image) { this.image = image; }
  public boolean isAvailable() { return available; }
  public void setAvailable(boolean available) { this.available = available; }
  public List<Variant> getVariants() { return variants; }
  public void setVariants(List<Variant> variants) { this.variants = variants; }
  public Instant getUpdatedAt() { return updatedAt; }
  public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
