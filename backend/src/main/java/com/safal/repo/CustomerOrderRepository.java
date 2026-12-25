package com.safal.repo;

import com.safal.model.CustomerOrder;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface CustomerOrderRepository extends MongoRepository<CustomerOrder, String> {
  boolean existsByOrderId(String orderId);
  Optional<CustomerOrder> findByOrderId(String orderId);
}
