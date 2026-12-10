package ro.ubb.soa.apavel.services.interfaces;

import org.springframework.stereotype.Service;
import ro.ubb.soa.apavel.model.SneakerStoreOrder;

import java.util.List;

@Service
public interface OrderServiceInterface {

    List<SneakerStoreOrder> getAllOrders();

    List<SneakerStoreOrder> getOrdersForUser(String username);

    void saveOrder(SneakerStoreOrder sneakerStoreOrder);
}
