# payguard-payments

Order payment API. Customers pay an order with a card token from the provider's checkout widget;
the service charges the card through the payment gateway and records every attempt.

Java 21, Spring Boot 3.5, Spring Data JPA, H2 (local and CI).

## Run

Open the project in your IDE and run `PaymentsApplication`, or use Maven's `spring-boot:run` goal.
The API starts on port 8080 with five demo orders (ids 1 to 5). The database console is at
http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:payguard`, user `sa`, no password).

Run the tests with Maven's `test` goal.

## API

| Method | Path | Notes |
|---|---|---|
| POST | `/api/orders` | `{"customerRef": "...", "total": 49.99, "currency": "USD"}` |
| GET | `/api/orders/{id}` | |
| POST | `/api/orders/{id}/cancel` | pending orders only |
| POST | `/api/orders/{id}/payments` | `{"amount": 49.99, "currency": "USD", "cardToken": "tok_visa_4242"}` → 201 captured, 402 declined, 409 already paid, 422 wrong amount/currency/cancelled |
| GET | `/api/orders/{id}/payments` | every attempt, oldest first |

Card tokens starting with `tok_declined` are declined by the simulated gateway; any other token is approved.
A declined attempt is kept and the order stays pending, so the customer can retry with another card.

## Open incident

**INC-482: customers charged twice for one order** (raised by Support, priority high)

> During the weekend sale, 37 customers wrote in saying their card was charged twice for a single order.
> In each case the order page shows the order as paid, as expected, but the provider dashboard shows two
> captured charges a fraction of a second apart. Most of the affected customers were on the mobile app, which
> retries the pay call when the first one is slow to answer, and a few said they double-tapped the Pay button.
> Finance is refunding by hand. Engineering could not reproduce it: paying the same order twice from
> Postman correctly returns 409, and the test suite is green.

Requirements from the payments lead for the fix:
- an order can be charged at most once, whatever the client does;
- a customer whose card was declined must still be able to retry;
- the pay endpoint must stay within its latency budget under sale-day load: p95 under 500 ms
  (the mobile app gives up after 2 s and retries, so slow answers cause more duplicate requests, not fewer).
