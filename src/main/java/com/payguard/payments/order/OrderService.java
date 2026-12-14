package com.payguard.payments.order;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {

    private final OrderRepository orders;

    public OrderService(OrderRepository orders) {
        this.orders = orders;
    }

    @Transactional
    public OrderResponse create(CreateOrderRequest request) {
        CustomerOrder order = CustomerOrder.newPending(request.customerRef(), request.total(), request.currency());
        return OrderResponse.from(orders.save(order));
    }

    @Transactional(readOnly = true)
    public OrderResponse get(Long orderId) {
        return OrderResponse.from(load(orderId));
    }

    @Transactional
    public OrderResponse cancel(Long orderId) {
        CustomerOrder order = load(orderId);
        if (order.getStatus() != OrderStatus.PENDING) {
            throw new OrderStateException("Order " + order.getReference() + " is " + order.getStatus() + " and cannot be cancelled");
        }
        order.cancel();
        return OrderResponse.from(order);
    }

    private CustomerOrder load(Long orderId) {
        return orders.findById(orderId).orElseThrow(() -> new OrderNotFoundException(orderId));
    }
}
