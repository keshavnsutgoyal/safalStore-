package com.safal.repo;

import com.safal.model.MenuItem;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface MenuItemRepository extends MongoRepository<MenuItem, String> {
  Optional<MenuItem> findById(Integer id);
  Optional<MenuItem> findTopByOrderByIdDesc();
}
