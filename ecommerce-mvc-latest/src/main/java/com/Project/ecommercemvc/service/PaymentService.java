package com.omar.ecommercemvc.service;

import com.omar.ecommercemvc.config.RedisConfig;
import com.omar.ecommercemvc.dao.OrderDAO;
import com.omar.ecommercemvc.dao.PaymentDAO;
import com.omar.ecommercemvc.model.Order;
import com.omar.ecommercemvc.model.Payment;
import com.omar.ecommercemvc.util.CacheConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.Jedis;

import java.math.BigDecimal;
import java.util.List;

public class PaymentService {

    private static final Logger logger = LoggerFactory.getLogger(PaymentService.class);

    private final PaymentDAO paymentDAO = new PaymentDAO();
    private final OrderDAO orderDAO = new OrderDAO();
    private final CacheService cacheService = new CacheService();

    private static final int PAYMENT_RATE_LIMIT_SECONDS = 60;
    private static final int MAX_PAYMENT_ATTEMPTS = 3;

    public Payment processPayment(Long orderId, String method, Long userId) {
        logger.info("Processing payment for order {} with method {}", orderId, method);

        Order order = orderDAO.findById(orderId);
        if (order == null) {
            logger.warn("Order not found: {}", orderId);
            return null;
        }

        if (!order.getUserId().equals(userId)) {
            logger.warn("User {} attempted to pay for order {} belonging to user {}",
                    userId, orderId, order.getUserId());
            return null;
        }

        if (!"PENDING".equals(order.getStatus())) {
            logger.warn("Order {} is not in PENDING status, current: {}", orderId, order.getStatus());
            return null;
        }

        Payment existingPayment = paymentDAO.findByOrderId(orderId);
        if (existingPayment != null) {
            logger.warn("Payment already exists for order {}: status={}", orderId, existingPayment.getStatus());
            return null;
        }

        if (!isPaymentMethodValid(method)) {
            logger.warn("Invalid payment method: {}", method);
            return null;
        }

        if (!checkPaymentRateLimit(userId, orderId)) {
            logger.warn("Payment rate limit exceeded for user {} on order {}", userId, orderId);
            return null;
        }

        Payment payment = new Payment();
        payment.setOrderId(orderId);
        payment.setAmount(order.getTotalAmount());
        payment.setMethod(method.toUpperCase());
        payment.setStatus("SUCCESS");

        Payment saved = paymentDAO.save(payment);

        orderDAO.updateStatus(orderId, "PAID");
        cacheService.delete(CacheConstants.ORDERS_CACHE_PREFIX + userId);

        logger.info("Payment {} successful for order {} - amount: {}",
                saved.getId(), orderId, saved.getAmount());
        return saved;
    }

    public Payment getPaymentByOrderId(Long orderId) {
        return paymentDAO.findByOrderId(orderId);
    }

    public Payment getPaymentById(Long id) {
        return paymentDAO.findById(id);
    }

    public List<Payment> getAllPayments() {
        return paymentDAO.findAll();
    }

    public boolean updatePaymentStatus(Long id, String status) {
        logger.info("Updating payment {} status to {}", id, status);
        return paymentDAO.updateStatus(id, status);
    }

    private boolean isPaymentMethodValid(String method) {
        if (method == null) return false;
        String upper = method.toUpperCase();
        return "CASH".equals(upper) || "CARD".equals(upper);
    }

    private boolean checkPaymentRateLimit(Long userId, Long orderId) {
        if (!RedisConfig.isAvailable()) {
            return true;
        }

        String key = "payment_limit:" + userId + ":order:" + orderId;
        try (Jedis jedis = RedisConfig.getResource()) {
            long attempts = jedis.incr(key);
            if (attempts == 1) {
                jedis.expire(key, PAYMENT_RATE_LIMIT_SECONDS);
            }
            if (attempts > MAX_PAYMENT_ATTEMPTS) {
                return false;
            }
            return true;
        } catch (Exception e) {
            return true;
        }
    }
}
