package com.omar.ecommercemvc.service;

import com.omar.ecommercemvc.dao.CartDAO;
import com.omar.ecommercemvc.dao.OrderDAO;
import com.omar.ecommercemvc.model.CartItem;
import com.omar.ecommercemvc.model.Order;
import com.omar.ecommercemvc.model.OrderItem;
import com.omar.ecommercemvc.util.CacheConstants;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

public class OrderService {

    private static final Logger logger = LoggerFactory.getLogger(OrderService.class);

    private final OrderDAO orderDAO = new OrderDAO();
    private final CartDAO cartDAO = new CartDAO();
    private final CacheService cacheService = new CacheService();

    public List<Order> getOrdersByUserId(Long userId) {
        logger.info("Fetching orders for user id: {}", userId);
        String cacheKey = CacheConstants.ORDERS_CACHE_PREFIX + userId;
        List<Order> cached = cacheService.getList(cacheKey, Order.class);
        if (cached != null) {
            return cached;
        }
        List<Order> orders = orderDAO.findByUserId(userId);
        cacheService.set(cacheKey, orders);
        return orders;
    }

    public Order getOrderById(Long id) {
        logger.info("Fetching order with id: {}", id);
        return orderDAO.findById(id);
    }

    public List<Order> getAllOrders() {
        logger.info("Fetching all orders");
        return orderDAO.findAll();
    }

    public Order placeOrder(Long userId) {
        logger.info("Placing order for user id: {}", userId);

        List<CartItem> cartItems = cartDAO.findByUserId(userId);
        if (cartItems.isEmpty()) {
            logger.warn("Cannot place order - cart is empty for user: {}", userId);
            return null;
        }

        BigDecimal totalAmount = BigDecimal.ZERO;
        List<OrderItem> orderItems = new ArrayList<>();

        for (CartItem cartItem : cartItems) {
            BigDecimal itemTotal = cartItem.getProductPrice().multiply(BigDecimal.valueOf(cartItem.getQuantity()));
            totalAmount = totalAmount.add(itemTotal);

            OrderItem orderItem = new OrderItem();
            orderItem.setProductId(cartItem.getProductId());
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setUnitPrice(cartItem.getProductPrice());
            orderItems.add(orderItem);
        }

        Order order = new Order();
        order.setUserId(userId);
        order.setTotalAmount(totalAmount);
        order.setStatus("PENDING");
        order.setItems(orderItems);

        Order created = orderDAO.create(order);

        cartDAO.deleteByUserId(userId);
        cacheService.delete(CacheConstants.CART_CACHE_PREFIX + userId);
        cacheService.delete(CacheConstants.ORDERS_CACHE_PREFIX + userId);

        return created;
    }

    public boolean updateOrderStatus(Long orderId, String status) {
        boolean updated = orderDAO.updateStatus(orderId, status);
        if (updated) {
            Order order = orderDAO.findById(orderId);
            if (order != null) {
                cacheService.delete(CacheConstants.ORDERS_CACHE_PREFIX + order.getUserId());
            }
        }
        return updated;
    }
}
