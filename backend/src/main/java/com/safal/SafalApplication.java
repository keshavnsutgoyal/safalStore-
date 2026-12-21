package com.safal;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.safal.model.MenuItem;
import com.safal.repo.MenuItemRepository;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class SafalApplication {

  public static void main(String[] args) {
    SpringApplication.run(SafalApplication.class, args);
  }

  @Bean
  CommandLineRunner seedMenu(
      MenuItemRepository repo,
      ObjectMapper mapper,
      @Value("${safal.menu-file:../data/menu.json}") String menuFile) {
    return args -> {
      if (repo.count() > 0) return;
      Path path = Path.of(menuFile);
      if (!Files.exists(path)) path = Path.of("data/menu.json");
      if (!Files.exists(path)) return;
      List<MenuItem> items = mapper.readValue(Files.readString(path), new TypeReference<>() {});
      Instant now = Instant.now();
      for (MenuItem item : items) item.setUpdatedAt(now);
      repo.saveAll(items);
    };
  }
}
