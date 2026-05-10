package com.omar.ecommercemvc.controller;

import com.omar.ecommercemvc.model.Payment;
import com.omar.ecommercemvc.service.PaymentService;
import com.omar.ecommercemvc.util.ResponseUtil;
import com.omar.ecommercemvc.util.ValidationUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@WebServlet("/api/payments/*")
public class PaymentServlet extends HttpServlet {

    private final PaymentService paymentService = new PaymentService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String pathInfo = request.getPathInfo();
        String role = (String) request.getAttribute("userRole");

        if (pathInfo == null || "/".equals(pathInfo)) {
            if ("ADMIN".equals(role)) {
                List<Payment> payments = paymentService.getAllPayments();
                ResponseUtil.sendSuccess(response, payments);
            } else {
                ResponseUtil.sendForbidden(response, "Admin access required");
            }
        } else if (pathInfo.startsWith("/order/")) {
            try {
                Long orderId = Long.parseLong(pathInfo.substring("/order/".length()));
                Payment payment = paymentService.getPaymentByOrderId(orderId);
                if (payment != null) {
                    ResponseUtil.sendSuccess(response, payment);
                } else {
                    ResponseUtil.sendNotFound(response, "Payment not found for this order");
                }
            } catch (NumberFormatException e) {
                ResponseUtil.sendBadRequest(response, "Invalid order ID");
            }
        } else {
            try {
                Long id = Long.parseLong(pathInfo.substring(1));
                Payment payment = paymentService.getPaymentById(id);
                if (payment != null) {
                    ResponseUtil.sendSuccess(response, payment);
                } else {
                    ResponseUtil.sendNotFound(response, "Payment not found");
                }
            } catch (NumberFormatException e) {
                ResponseUtil.sendBadRequest(response, "Invalid payment ID");
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Long userId = (Long) request.getAttribute("userId");
        Map<String, Object> body = readBody(request);

        Object orderIdObj = body.get("order_id");
        String method = (String) body.get("method");

        String orderIdStr = orderIdObj != null ? orderIdObj.toString() : null;

        List<String> errors = ValidationUtil.validatePayment(orderIdStr, method);
        if (!errors.isEmpty()) {
            ResponseUtil.sendBadRequest(response, String.join(", ", errors));
            return;
        }

        Long orderId = Long.parseLong(orderIdStr);

        Payment payment = paymentService.processPayment(orderId, method, userId);
        if (payment != null) {
            ResponseUtil.sendCreated(response, payment);
        } else {
            ResponseUtil.sendBadRequest(response, "Payment failed - check order status, ownership, or rate limit");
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
            ResponseUtil.sendBadRequest(response, "Payment ID required");
            return;
        }

        Long id;
        try {
            id = Long.parseLong(pathInfo.substring(1));
        } catch (NumberFormatException e) {
            ResponseUtil.sendBadRequest(response, "Invalid payment ID");
            return;
        }

        Map<String, Object> body = readBody(request);
        String status = (String) body.get("status");

        if (status == null || status.trim().isEmpty()) {
            ResponseUtil.sendBadRequest(response, "Status is required");
            return;
        }

        boolean updated = paymentService.updatePaymentStatus(id, status.toUpperCase());
        if (updated) {
            ResponseUtil.sendSuccess(response, "Payment status updated");
        } else {
            ResponseUtil.sendNotFound(response, "Payment not found");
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
