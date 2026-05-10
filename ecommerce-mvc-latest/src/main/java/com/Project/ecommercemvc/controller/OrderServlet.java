package com.omar.ecommercemvc.controller;

import com.omar.ecommercemvc.model.Order;
import com.omar.ecommercemvc.service.OrderService;
import com.omar.ecommercemvc.util.ResponseUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@WebServlet("/api/orders/*")
public class OrderServlet extends HttpServlet {

    private static final Logger logger = LoggerFactory.getLogger(OrderServlet.class);

    private final OrderService orderService = new OrderService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String pathInfo = request.getPathInfo();
        String role = (String) request.getAttribute("userRole");
        Long userId = (Long) request.getAttribute("userId");

        if (pathInfo == null || "/".equals(pathInfo)) {
            if ("ADMIN".equals(role)) {
                List<Order> orders = orderService.getAllOrders();
                ResponseUtil.sendSuccess(response, orders);
            } else {
                List<Order> orders = orderService.getOrdersByUserId(userId);
                ResponseUtil.sendSuccess(response, orders);
            }
        } else {
            try {
                Long id = Long.parseLong(pathInfo.substring(1));
                Order order = orderService.getOrderById(id);
                if (order != null) {
                    if (!"ADMIN".equals(role) && !order.getUserId().equals(userId)) {
                        ResponseUtil.sendForbidden(response, "Access denied");
                        return;
                    }
                    ResponseUtil.sendSuccess(response, order);
                } else {
                    ResponseUtil.sendNotFound(response, "Order not found");
                }
            } catch (NumberFormatException e) {
                ResponseUtil.sendBadRequest(response, "Invalid order ID");
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Long userId = (Long) request.getAttribute("userId");
        Order order = orderService.placeOrder(userId);

        if (order != null) {
            ResponseUtil.sendCreated(response, order);
        } else {
            ResponseUtil.sendBadRequest(response, "Cannot place order - cart is empty");
        }
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String role = (String) request.getAttribute("userRole");
        if (!"ADMIN".equals(role)) {
            ResponseUtil.sendForbidden(response, "Admin access required");
            return;
        }

        String pathInfo = request.getPathInfo();
        if (pathInfo == null || "/".equals(pathInfo)) {
            ResponseUtil.sendBadRequest(response, "Order ID required");
            return;
        }

        Long id;
        try {
            id = Long.parseLong(pathInfo.substring(1));
        } catch (NumberFormatException e) {
            ResponseUtil.sendBadRequest(response, "Invalid order ID");
            return;
        }

        Map<String, Object> body = readBody(request);
        String status = (String) body.get("status");

        if (status == null || status.trim().isEmpty()) {
            ResponseUtil.sendBadRequest(response, "Status is required");
            return;
        }

        boolean updated = orderService.updateOrderStatus(id, status.toUpperCase());
        if (updated) {
            ResponseUtil.sendSuccess(response, "Order status updated");
        } else {
            ResponseUtil.sendNotFound(response, "Order not found");
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> readBody(HttpServletRequest request) throws IOException {
        String json = new String(request.getInputStream().readAllBytes());
        if (json.isEmpty()) {
            return Map.of();
        }
        return com.omar.ecommercemvc.util.JsonUtil.fromJson(json, Map.class);
    }
}
