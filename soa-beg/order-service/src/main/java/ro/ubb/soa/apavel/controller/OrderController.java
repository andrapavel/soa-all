package ro.ubb.soa.apavel.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import ro.ubb.soa.apavel.model.OrderItem;
import ro.ubb.soa.apavel.model.SneakerStoreOrder;
import ro.ubb.soa.apavel.services.OrderService;
import ro.ubb.soa.apavel.services.interfaces.OrderServiceInterface;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Called only through the gateway, which authenticates the user (JWT) and forwards the identity
 * in the X-User-Name / X-User-Roles headers.
 */
@RestController
public class OrderController {

    private static final String USER_NAME_HEADER = "X-User-Name";
    private static final String USER_ROLES_HEADER = "X-User-Roles";

    private final OrderServiceInterface orderService;

    @Autowired
    public OrderController(OrderService orderService) {
        this.orderService = orderService;
    }

    // Admins see every order, regular users only their own
    @RequestMapping(method = RequestMethod.GET)
    public List<SneakerStoreOrder> getAllOrders(@RequestHeader(value = USER_NAME_HEADER, required = false) String username,
                                                @RequestHeader(value = USER_ROLES_HEADER, required = false) String roles) {
        requireUser(username);
        if (roles != null && Arrays.asList(roles.split(",")).contains("ADMIN")) {
            return orderService.getAllOrders();
        }
        return orderService.getOrdersForUser(username);
    }

    @RequestMapping(method = RequestMethod.POST)
    public void placeOrder(@RequestHeader(value = USER_NAME_HEADER, required = false) String username,
                           @RequestBody SneakerStoreOrder order) {
        requireUser(username);
        // IDs are server-generated; the client may send "" which Hibernate 6 treats as an existing entity
        order.setOrderId(null);
        order.setUsername(username);
        order.setItems(order.getItems().stream().map(item -> {
            OrderItem orderItem = new OrderItem();
            orderItem.setName(item.getName());
            orderItem.setPrice(item.getPrice());

            return orderItem;
        }).collect(Collectors.toList()));

        orderService.saveOrder(order);
    }

    private static void requireUser(String username) {
        if (username == null || username.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Missing authenticated user");
        }
    }
}
