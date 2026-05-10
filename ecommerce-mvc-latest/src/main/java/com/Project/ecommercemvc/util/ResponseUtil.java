package com.omar.ecommercemvc.util;

import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

public class ResponseUtil {

    private ResponseUtil() {
    }

    public static void sendJson(HttpServletResponse response, int status, Object data) throws IOException {
        response.setStatus(status);
        response.setContentType("application/json");
        response.setCharacterEncoding("UTF-8");
        response.getWriter().write(JsonUtil.toJson(data));
    }

    public static void sendSuccess(HttpServletResponse response, Object data) throws IOException {
        Map<String, Object> wrapper = new LinkedHashMap<>();
        wrapper.put("success", true);
        wrapper.put("data", data);
        sendJson(response, HttpServletResponse.SC_OK, wrapper);
    }

    public static void sendCreated(HttpServletResponse response, Object data) throws IOException {
        Map<String, Object> wrapper = new LinkedHashMap<>();
        wrapper.put("success", true);
        wrapper.put("data", data);
        sendJson(response, HttpServletResponse.SC_CREATED, wrapper);
    }

    public static void sendError(HttpServletResponse response, int status, String message) throws IOException {
        Map<String, Object> wrapper = new LinkedHashMap<>();
        wrapper.put("success", false);
        wrapper.put("error", message);
        sendJson(response, status, wrapper);
    }

    public static void sendUnauthorized(HttpServletResponse response, String message) throws IOException {
        sendError(response, HttpServletResponse.SC_UNAUTHORIZED, message);
    }

    public static void sendForbidden(HttpServletResponse response, String message) throws IOException {
        sendError(response, HttpServletResponse.SC_FORBIDDEN, message);
    }

    public static void sendNotFound(HttpServletResponse response, String message) throws IOException {
        sendError(response, HttpServletResponse.SC_NOT_FOUND, message);
    }

    public static void sendBadRequest(HttpServletResponse response, String message) throws IOException {
        sendError(response, HttpServletResponse.SC_BAD_REQUEST, message);
    }
}
