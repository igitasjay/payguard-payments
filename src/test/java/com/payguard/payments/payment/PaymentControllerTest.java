package com.payguard.payments.payment;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;

import com.payguard.payments.order.CustomerOrder;
import com.payguard.payments.order.OrderRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class PaymentControllerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private OrderRepository orders;

    @Test
    void capturedPaymentReturns201() throws Exception {
        Long orderId = pendingOrder("49.99");

        mvc.perform(post("/api/orders/{id}/payments", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("49.99", "tok_visa_4242")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CAPTURED"))
                .andExpect(jsonPath("$.orderId").value(orderId));

        mvc.perform(get("/api/orders/{id}", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
    }

    @Test
    void payingTwiceReturns409() throws Exception {
        Long orderId = pendingOrder("49.99");

        mvc.perform(post("/api/orders/{id}/payments", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("49.99", "tok_visa_4242")))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/orders/{id}/payments", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("49.99", "tok_visa_4242")))
                .andExpect(status().isConflict());

        mvc.perform(get("/api/orders/{id}/payments", orderId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void declinedCardReturns402() throws Exception {
        Long orderId = pendingOrder("49.99");

        mvc.perform(post("/api/orders/{id}/payments", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("49.99", "tok_declined_expired")))
                .andExpect(status().isPaymentRequired())
                .andExpect(jsonPath("$.status").value("DECLINED"));
    }

    @Test
    void unknownOrderReturns404() throws Exception {
        mvc.perform(post("/api/orders/{id}/payments", 999_999L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body("49.99", "tok_visa_4242")))
                .andExpect(status().isNotFound());
    }

    @Test
    void missingCardTokenReturns400() throws Exception {
        Long orderId = pendingOrder("49.99");

        mvc.perform(post("/api/orders/{id}/payments", orderId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 49.99, \"currency\": \"USD\"}"))
                .andExpect(status().isBadRequest());
    }

    private Long pendingOrder(String total) {
        return orders.save(CustomerOrder.newPending("cust-test", new BigDecimal(total), "USD")).getId();
    }

    private static String body(String amount, String cardToken) {
        return "{\"amount\": " + amount + ", \"currency\": \"USD\", \"cardToken\": \"" + cardToken + "\"}";
    }
}
