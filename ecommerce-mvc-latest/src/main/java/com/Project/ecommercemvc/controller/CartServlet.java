package com.omar.ecommercemvc.controller;

import com.omar.ecommercemvc.model.CartItem;
import com.omar.ecommercemvc.service.CartService;
import com.omar.ecommercemvc.util.ResponseUtil;
import com.omar.ecommercemvc.util.ValidationUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@WebServlet("/api/cart/*")
public class CartServlet extends HttpServlet {


    private final CartService cartService = new CartService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Long userId = (Long) request.getAttribute("userId");
        List<CartItem> items = cartService.getCartByUserId(userId);
        ResponseUtil.sendSuccess(response, items);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Long userId = (Long) request.getAttribute("userId");
        Map<String, Object> body = readBody(request);

        Object productIdObj = body.get("product_id");
        Object quantityObj = body.get("quantity");

        if (productIdObj == null) {
            ResponseUtil.sendBadRequest(response, "Product ID is required");
            return;
        }

        long productId;
        try {
            productId = Long.parseLong(productIdObj.toString());
        } catch (NumberFormatException e) {
            ResponseUtil.sendBadRequest(response, "Invalid product ID");
            return;
        }

        int quantity = 1;
        if (quantityObj != null) {
            try {
                quantity = Integer.parseInt(quantityObj.toString());
                if (quantity < 1) {
                    ResponseUtil.sendBadRequest(response, "Quantity must be at least 1");
                    return;
                }
            } catch (NumberFormatException e) {
                ResponseUtil.sendBadRequest(response, "Invalid quantity");
                return;
            }
        }

        boolean added = cartService.addToCart(userId, productId, quantity);
        if (added) {
            List<CartItem> items = cartService.getCartByUserId(userId);
            ResponseUtil.sendSuccess(response, items);
        } else {
            ResponseUtil.sendBadRequest(response, "Product not found");
        }
    }

    @Override
    protected void doPut(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Long userId = (Long) request.getAttribute("userId");
        String pathInfo = request.getPathInfo();

        if (pathInfo == null || "/".equals(pathInfo)) {
            ResponseUtil.sendBadRequest(response, "Cart item ID required");
            return;
        }

        Long cartItemId;
        try {
            cartItemId = Long.parseLong(pathInfo.substring(1));
        } catch (NumberFormatException e) {
            ResponseUtil.sendBadRequest(response, "Invalid cart item ID");
            return;
        }

        Map<String, Object> body = readBody(request);
        Object quantityObj = body.get("quantity");

        String quantityStr = quantityObj != null ? quantityObj.toString() : null;

        List<String> errors = ValidationUtil.validateCartItem(String.valueOf(cartItemId), quantityStr);
        if (!errors.isEmpty()) {
            ResponseUtil.sendBadRequest(response, String.join(", ", errors));
            return;
        }

        int quantity = Integer.parseInt(quantityStr);

        boolean updated = cartService.updateCartItemQuantity(cartItemId, userId, quantity);
        if (updated) {
            List<CartItem> items = cartService.getCartByUserId(userId);
            ResponseUtil.sendSuccess(response, items);
        } else {
            ResponseUtil.sendNotFound(response, "Cart item not found");
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Long userId = (Long) request.getAttribute("userId");
        String pathInfo = request.getPathInfo();

        if (pathInfo == null || "/".equals(pathInfo)) {
            boolean cleared = cartService.clearCart(userId);
            if (cleared) {
                ResponseUtil.sendSuccess(response, "Cart cleared successfully");
            } else {
                ResponseUtil.sendSuccess(response, "Cart is already empty");
            }
            return;
        }

        try {
            Long cartItemId = Long.parseLong(pathInfo.substring(1));
            boolean deleted = cartService.removeFromCart(cartItemId, userId);
            if (deleted) {
                ResponseUtil.sendSuccess(response, "Item removed from cart");
            } else {
                ResponseUtil.sendNotFound(response, "Cart item not found");
            }
        } catch (NumberFormatException e) {
            ResponseUtil.sendBadRequest(response, "Invalid cart item ID");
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
