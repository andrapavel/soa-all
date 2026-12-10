package ro.ubb.soa.apavel.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ro.ubb.soa.apavel.model.OrderItem;

public interface OrderItemRepository extends JpaRepository<OrderItem, String> {
}
