package com.safal;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.safal.model.MenuItem;
import com.safal.repo.MenuItemRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class SafalApplication {
  private static final Set<String> OLD_GENERIC_IMAGES = Set.of(
      "/images/fries.jpg",
      "/images/coffee.jpg",
      "/images/chai.jpg",
      "/images/pasta.jpg",
      "/images/juice.jpg",
      "/images/shake.jpg",
      "/images/mojito.jpg");

  public static void main(String[] args) {
    SpringApplication.run(SafalApplication.class, args);
  }

  @Bean
  CommandLineRunner seedMenu(
      MenuItemRepository repo,
      ObjectMapper mapper,
      @Value("${safal.menu-file:../data/menu.json}") String menuFile) {
    return args -> {
      Path path = Path.of(menuFile);
      if (!Files.exists(path)) path = Path.of("data/menu.json");
      if (!Files.exists(path)) return;
      List<MenuItem> items = mapper.readValue(Files.readString(path), new TypeReference<>() {});
      Instant now = Instant.now();

      if (repo.count() == 0) {
        for (MenuItem item : items) item.setUpdatedAt(now);
        repo.saveAll(items);
        return;
      }

      // Safely upgrade old generic fallback images in existing MongoDB docs without touching prices/custom edits.
      Map<Integer, String> updatedImages = items.stream()
          .filter(m -> m.getImage() != null && !m.getImage().isBlank())
          .collect(Collectors.toMap(MenuItem::getId, MenuItem::getImage, (a, b) -> b));
      for (MenuItem existing : repo.findAll()) {
        String desired = updatedImages.get(existing.getId());
        String current = existing.getImage();
        if (desired != null
            && !desired.equals(current)
            && (current == null || current.isBlank() || OLD_GENERIC_IMAGES.contains(current))) {
          existing.setImage(desired);
          existing.setUpdatedAt(now);
          repo.save(existing);
        }
      }
    };
  }
}
