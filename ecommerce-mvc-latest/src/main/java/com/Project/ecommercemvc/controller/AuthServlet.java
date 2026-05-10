package com.omar.ecommercemvc.controller;

import com.omar.ecommercemvc.model.User;
import com.omar.ecommercemvc.service.AuthService;
import com.omar.ecommercemvc.util.JsonUtil;
import com.omar.ecommercemvc.util.JwtUtil;
import com.omar.ecommercemvc.util.ResponseUtil;
import com.omar.ecommercemvc.util.ValidationUtil;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@WebServlet("/api/auth/*")
public class AuthServlet extends HttpServlet {


    private final AuthService authService = new AuthService();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String pathInfo = request.getPathInfo();

        if ("/register".equals(pathInfo)) {
            register(request, response);
        } else if ("/login".equals(pathInfo)) {
            login(request, response);
        } else if ("/logout".equals(pathInfo)) {
            logout(request, response);
        } else {
            ResponseUtil.sendNotFound(response, "Endpoint not found");
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String pathInfo = request.getPathInfo();

        if (pathInfo == null || "/".equals(pathInfo)) {
            Long userId = (Long) request.getAttribute("userId");
            String role = (String) request.getAttribute("userRole");

            if (!"ADMIN".equals(role)) {
                ResponseUtil.sendForbidden(response, "Admin access required");
                return;
            }

            List<User> users = authService.getAllUsers();
            ResponseUtil.sendSuccess(response, users);
        } else {
            ResponseUtil.sendNotFound(response, "Endpoint not found");
        }
    }

    @Override
    protected void doDelete(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String pathInfo = request.getPathInfo();

        if (pathInfo != null && pathInfo.length() > 1) {
            Long userId = (Long) request.getAttribute("userId");
            String role = (String) request.getAttribute("userRole");

            if (!"ADMIN".equals(role)) {
                ResponseUtil.sendForbidden(response, "Admin access required");
                return;
            }

            try {
                Long targetId = Long.parseLong(pathInfo.substring(1));
                boolean deleted = authService.deleteUser(targetId);
                if (deleted) {
                    ResponseUtil.sendSuccess(response, "User deleted successfully");
                } else {
                    ResponseUtil.sendNotFound(response, "User not found");
                }
            } catch (NumberFormatException e) {
                ResponseUtil.sendBadRequest(response, "Invalid user ID");
            }
        } else {
            ResponseUtil.sendBadRequest(response, "User ID required");
        }
    }

    private void register(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Map<String, Object> body = readBody(request);
        String username = (String) body.get("username");
        String email = (String) body.get("email");
        String password = (String) body.get("password");
        String role = (String) body.get("role");

        List<String> errors = ValidationUtil.validateRegistration(username, email, password);
        if (!errors.isEmpty()) {
            ResponseUtil.sendBadRequest(response, String.join(", ", errors));
            return;
        }

        User user = new User();
        user.setUsername(username.trim());
        user.setEmail(email.trim());
        user.setPassword(password);
        user.setRole(role != null ? role.toUpperCase() : "USER");

        boolean registered = authService.register(user);
        if (registered) {
            ResponseUtil.sendCreated(response, "User registered successfully");
        } else {
            ResponseUtil.sendBadRequest(response, "Username or email already exists");
        }
    }

    private void login(HttpServletRequest request, HttpServletResponse response) throws IOException {
        Map<String, Object> body = readBody(request);
        String email = (String) body.get("email");
        String password = (String) body.get("password");

        List<String> errors = ValidationUtil.validateLogin(email, password);
        if (!errors.isEmpty()) {
            ResponseUtil.sendBadRequest(response, String.join(", ", errors));
            return;
        }

        User user = authService.login(email, password);
        if (user != null) {
            String token = JwtUtil.generateToken(user.getId(), user.getEmail(), user.getRole());
            Map<String, Object> data = new LinkedHashMap<>();
            data.put("token", token);
            data.put("user", user);
            ResponseUtil.sendSuccess(response, data);
        } else {
            ResponseUtil.sendUnauthorized(response, "Invalid email or password");
        }
    }

    private void logout(HttpServletRequest request, HttpServletResponse response) throws IOException {
        ResponseUtil.sendSuccess(response, "Logged out successfully");
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> readBody(HttpServletRequest request) throws IOException {
        String json = new String(request.getInputStream().readAllBytes());
        if (json.isEmpty()) {
            return new LinkedHashMap<>();
        }
        return JsonUtil.fromJson(json, Map.class);
    }
}
