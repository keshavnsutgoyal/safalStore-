package com.safal.repo;

import com.safal.model.CustomerOrder;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface CustomerOrderRepository extends MongoRepository<CustomerOrder, String> {
  boolean existsByOrderId(String orderId);
}
