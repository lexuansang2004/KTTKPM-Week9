package com.example.payment_service.service;

import com.example.payment_service.model.Payment;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.List;

@Service
public class PaymentService {

    private final RestTemplate restTemplate;
    private final List<Payment> history = new ArrayList<>();

    public PaymentService(RestTemplate restTemplate) {
        this.restTemplate = restTemplate;
    }

    @CircuitBreaker(name = "paymentCircuit", fallbackMethod = "processFallback")
    @Retry(name = "paymentRetry")
    @RateLimiter(name = "paymentRateLimiter")
    public void process(Payment payment) {

        // gọi order service
        String url = "http://order.local:8083/orders/" + payment.getOrderId() + "/paid";
        restTemplate.postForObject(url, null, Object.class);

        payment.setStatus("SUCCESS");

        // lưu lịch sử
        history.add(payment);

        // notification
        System.out.println("🔥 Thanh toán đơn #" + payment.getOrderId() + " thành công");
    }

    public void processFallback(Payment payment, Throwable t) {
        payment.setStatus("FAILED");
        history.add(payment);
        System.out.println("Fallback: payment failed for order " + payment.getOrderId() + ": " + t.getMessage());
    }

    public List<Payment> getHistory() {
        return history;
    }
}