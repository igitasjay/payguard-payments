package com.payguard.payments.config;

import java.math.BigDecimal;

import com.payguard.payments.order.CustomerOrder;
import com.payguard.payments.order.OrderRepository;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

/** Seeds a few pending orders so the API can be tried locally. */
@Component
@ConditionalOnProperty(name = "payguard.demo-data.enabled", havingValue = "true")
public class DemoDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final OrderRepository orders;

    public DemoDataSeeder(OrderRepository orders) {
        this.orders = orders;
    }

    @Override
    public void run(String... args) {
        if (orders.count() > 0) {
            return;
        }
        orders.save(CustomerOrder.newPending("cust-1001", new BigDecimal("49.99"), "USD"));
        orders.save(CustomerOrder.newPending("cust-1002", new BigDecimal("129.00"), "USD"));
        orders.save(CustomerOrder.newPending("cust-1003", new BigDecimal("18.50"), "EUR"));
        orders.save(CustomerOrder.newPending("cust-1004", new BigDecimal("310.75"), "USD"));
        orders.save(CustomerOrder.newPending("cust-1005", new BigDecimal("5.00"), "GBP"));
        log.info("Seeded {} demo orders", orders.count());
    }
}
