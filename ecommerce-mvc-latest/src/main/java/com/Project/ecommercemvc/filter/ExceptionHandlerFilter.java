package com.omar.ecommercemvc.filter;

import com.omar.ecommercemvc.util.ResponseUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebFilter({"/api/*"})
public class ExceptionHandlerFilter extends HttpFilter {

    @Override
    protected void doFilter(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws IOException, ServletException {

        try {
            chain.doFilter(request, response);
        } catch (Exception e) {

            String message = e.getMessage();
            if (e instanceof ServletException) {
                Throwable rootCause = ((ServletException) e).getRootCause();
                if (rootCause != null && rootCause.getMessage() != null) {
                    message = rootCause.getMessage();
                }
            }

            ResponseUtil.sendError(response, 500, message != null ? message : "An unexpected error occurred");
        }
    }
}
