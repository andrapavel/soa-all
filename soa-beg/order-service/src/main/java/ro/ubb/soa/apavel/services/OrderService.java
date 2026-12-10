package ro.ubb.soa.apavel.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import ro.ubb.soa.apavel.messaging.OrderEventPublisher;
import ro.ubb.soa.apavel.model.SneakerStoreOrder;
import ro.ubb.soa.apavel.repository.OrderItemRepository;
import ro.ubb.soa.apavel.repository.OrderRepository;
import ro.ubb.soa.apavel.services.interfaces.OrderServiceInterface;

import java.util.List;

@Service
public class OrderService implements OrderServiceInterface {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final OrderEventPublisher orderEventPublisher;

    @Autowired
    public OrderService(OrderRepository orderRepository, OrderItemRepository orderItemRepository,
                        OrderEventPublisher orderEventPublisher) {
        this.orderRepository = orderRepository;
        this.orderItemRepository = orderItemRepository;
        this.orderEventPublisher = orderEventPublisher;
    }

    @Override
    public List<SneakerStoreOrder> getAllOrders() {
        return orderRepository.getAllOrders();
    }

    @Override
    public List<SneakerStoreOrder> getOrdersForUser(String username) {
        return orderRepository.findByUsername(username);
    }

    @Override
    public void saveOrder(SneakerStoreOrder sneakerStoreOrder) {
        orderItemRepository.saveAll(sneakerStoreOrder.getItems());
        SneakerStoreOrder saved = orderRepository.save(sneakerStoreOrder);
        orderEventPublisher.publishOrderPlaced(saved);
    }
}
