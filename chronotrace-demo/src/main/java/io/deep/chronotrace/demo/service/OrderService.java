package io.deep.chronotrace.demo.service;

import io.deep.chronotrace.demo.model.CustomerOrder;
import io.deep.chronotrace.demo.repository.CustomerOrderRepository;
import io.deep.chronotrace.demo.repository.ProductRepository;
import io.deep.chronotrace.demo.repository.UserAccountRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class OrderService {
    private final CustomerOrderRepository orders;
    private final UserAccountRepository users;
    private final ProductRepository products;

    public OrderService(CustomerOrderRepository orders, UserAccountRepository users, ProductRepository products) {
        this.orders = orders;
        this.users = users;
        this.products = products;
    }

    public CustomerOrder place(CreateOrderRequest request) {
        users.findById(request.userId()).orElseThrow(() -> new IllegalArgumentException("User not found"));
        products.findById(request.productId()).orElseThrow(() -> new IllegalArgumentException("Product not found"));
        return orders.save(new CustomerOrder(null, request.userId(), request.productId(), request.quantity()));
    }

    public List<CustomerOrder> byUser(Long userId) {
        return orders.findByUserId(userId);
    }

    public record CreateOrderRequest(Long userId, Long productId, int quantity) {
    }
}
