package com.omar.ecommercemvc.controller;

import com.omar.ecommercemvc.model.Product;
import com.omar.ecommercemvc.service.ProductService;
import com.omar.ecommercemvc.util.ResponseUtil;
import com.omar.ecommercemvc.util.ValidationUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@WebServlet("/api/products/*")
public class ProductServlet extends HttpServlet {

    private final ProductService productService = new ProductService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String pathInfo = request.getPathInfo();

        if (pathInfo == null || "/".equals(pathInfo)) {
            List<Product> products = productService.getAllProducts();
            ResponseUtil.sendSuccess(response, products);
        } else {
            try {
                Long id = Long.parseLong(pathInfo.substring(1));
                Product product = productService.getProductById(id);
                if (product != null) {
                    ResponseUtil.sendSuccess(response, product);
                } else {
                    ResponseUtil.sendNotFound(response, "Product not found");
                }
            } catch (NumberFormatException e) {
                ResponseUtil.sendBadRequest(response, "Invalid product ID");
            }
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String role = (String) request.getAttribute("userRole");
        if (!"ADMIN".equals(role)) {
            ResponseUtil.sendForbidden(response, "Admin access required");
            return;
        }

        Map<String, Object> body = readBody(request);
        String name = (String) body.get("name");
        String description = (String) body.get("description");
        String priceStr = body.get("price") != null ? body.get("price").toString() : null;
        String imageUrl = (String) body.get("image_url");
        Object categoryIdObj = body.get("category_id");

        List<String> errors = ValidationUtil.validateProduct(name, priceStr);
        if (!errors.isEmpty()) {
            ResponseUtil.sendBadRequest(response, String.join(", ", errors));
            return;
        }

        Product product = new Product();
        product.setName(name.trim());
        product.setDescription(description != null ? description.trim() : "");
        product.setPrice(new BigDecimal(priceStr));
        product.setImageUrl(imageUrl != null ? imageUrl.trim() : "");
        if (categoryIdObj != null) {
            try {
                product.setCategoryId(Long.parseLong(categoryIdObj.toString()));
            } catch (NumberFormatException ignored) {
            }
        }

        productService.addProduct(product);
        ResponseUtil.sendCreated(response, product);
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
            ResponseUtil.sendBadRequest(response, "Product ID required");
            return;
        }

        Long id;
        try {
            id = Long.parseLong(pathInfo.substring(1));
        } catch (NumberFormatException e) {
            ResponseUtil.sendBadRequest(response, "Invalid product ID");
            return;
        }

        Product existing = productService.getProductById(id);
        if (existing == null) {
            ResponseUtil.sendNotFound(response, "Product not found");
            return;
        }

        Map<String, Object> body = readBody(request);
        String name = (String) body.get("name");
        String description = (String) body.get("description");
        String priceStr = body.get("price") != null ? body.get("price").toString() : null;
        String imageUrl = (String) body.get("image_url");
        Object categoryIdObj = body.get("category_id");

        List<String> errors = ValidationUtil.validateProduct(name, priceStr);
        if (!errors.isEmpty()) {
            ResponseUtil.sendBadRequest(response, String.join(", ", errors));
            return;
        }

        Product product = new Product();
        product.setId(id);
        product.setName(name.trim());
        product.setDescription(description != null ? description.trim() : "");
        product.setPrice(new BigDecimal(priceStr));
        product.setImageUrl(imageUrl != null ? imageUrl.trim() : "");
        if (categoryIdObj != null) {
            try {
                product.setCategoryId(Long.parseLong(categoryIdObj.toString()));
            } catch (NumberFormatException ignored) {
            }
        }

        boolean updated = productService.updateProduct(product);
        if (updated) {
            ResponseUtil.sendSuccess(response, product);
        } else {
            ResponseUtil.sendError(response, 500, "Failed to update product");
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String role = (String) request.getAttribute("userRole");
        if (!"ADMIN".equals(role)) {
            ResponseUtil.sendForbidden(response, "Admin access required");
            return;
        }

        String pathInfo = request.getPathInfo();
        if (pathInfo == null || "/".equals(pathInfo)) {
            ResponseUtil.sendBadRequest(response, "Product ID required");
            return;
        }

        try {
            Long id = Long.parseLong(pathInfo.substring(1));
            boolean deleted = productService.deleteProduct(id);
            if (deleted) {
                ResponseUtil.sendSuccess(response, "Product deleted successfully");
            } else {
                ResponseUtil.sendNotFound(response, "Product not found");
            }
        } catch (NumberFormatException e) {
            ResponseUtil.sendBadRequest(response, "Invalid product ID");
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
