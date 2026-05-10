package com.omar.ecommercemvc.controller;

import com.omar.ecommercemvc.model.Category;
import com.omar.ecommercemvc.service.CategoryService;
import com.omar.ecommercemvc.util.ResponseUtil;
import com.omar.ecommercemvc.util.ValidationUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.omar.ecommercemvc.util.JsonUtil;

import java.io.IOException;
import java.util.List;
import java.util.Map;

@WebServlet("/api/categories/*")
public class CategoryServlet extends HttpServlet {

    private static final Logger logger = LoggerFactory.getLogger(CategoryServlet.class);

    private final CategoryService categoryService = new CategoryService();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String pathInfo = request.getPathInfo();

        if (pathInfo == null || "/".equals(pathInfo)) {
            List<Category> categories = categoryService.getAllCategories();
            ResponseUtil.sendSuccess(response, categories);
        } else {
            try {
                Long id = Long.parseLong(pathInfo.substring(1));
                Category category = categoryService.getCategoryById(id);
                if (category != null) {
                    ResponseUtil.sendSuccess(response, category);
                } else {
                    ResponseUtil.sendNotFound(response, "Category not found");
                }
            } catch (NumberFormatException e) {
                ResponseUtil.sendBadRequest(response, "Invalid category ID");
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

        List<String> errors = ValidationUtil.validateCategory(name);
        if (!errors.isEmpty()) {
            ResponseUtil.sendBadRequest(response, String.join(", ", errors));
            return;
        }

        Category category = new Category();
        category.setName(name.trim());
        category.setDescription(description != null ? description.trim() : "");

        categoryService.addCategory(category);
        ResponseUtil.sendCreated(response, category);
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
            ResponseUtil.sendBadRequest(response, "Category ID required");
            return;
        }

        Long id;
        try {
            id = Long.parseLong(pathInfo.substring(1));
        } catch (NumberFormatException e) {
            ResponseUtil.sendBadRequest(response, "Invalid category ID");
            return;
        }

        Category existing = categoryService.getCategoryById(id);
        if (existing == null) {
            ResponseUtil.sendNotFound(response, "Category not found");
            return;
        }

        Map<String, Object> body = readBody(request);
        String name = (String) body.get("name");
        String description = (String) body.get("description");

        List<String> errors = ValidationUtil.validateCategory(name);
        if (!errors.isEmpty()) {
            ResponseUtil.sendBadRequest(response, String.join(", ", errors));
            return;
        }

        Category category = new Category();
        category.setId(id);
        category.setName(name.trim());
        category.setDescription(description != null ? description.trim() : "");

        boolean updated = categoryService.updateCategory(category);
        if (updated) {
            ResponseUtil.sendSuccess(response, category);
        } else {
            ResponseUtil.sendError(response, 500, "Failed to update category");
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
            ResponseUtil.sendBadRequest(response, "Category ID required");
            return;
        }

        try {
            Long id = Long.parseLong(pathInfo.substring(1));
            boolean deleted = categoryService.deleteCategory(id);
            if (deleted) {
                ResponseUtil.sendSuccess(response, "Category deleted successfully");
            } else {
                ResponseUtil.sendNotFound(response, "Category not found");
            }
        } catch (NumberFormatException e) {
            ResponseUtil.sendBadRequest(response, "Invalid category ID");
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> readBody(HttpServletRequest request) throws IOException {
        String json = new String(request.getInputStream().readAllBytes());
        if (json.isEmpty()) {
            return Map.of();
        }
        return JsonUtil.fromJson(json, Map.class);
    }
}
