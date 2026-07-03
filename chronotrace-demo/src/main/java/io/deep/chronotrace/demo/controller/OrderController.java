package io.deep.chronotrace.demo.controller;

import io.deep.chronotrace.demo.model.CustomerOrder;
import io.deep.chronotrace.demo.service.OrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
public class OrderController {
    private final OrderService service;

    public OrderController(OrderService service) {
        this.service = service;
    }

    @PostMapping
    public CustomerOrder place(@RequestBody OrderService.CreateOrderRequest request) {
        return service.place(request);
    }

    @GetMapping("/user/{userId}")
    public List<CustomerOrder> byUser(@PathVariable("userId") Long userId) {
        return service.byUser(userId);
    }
}
