package com.omar.ecommercemvc.config;

import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.annotation.WebListener;

@WebListener
public class AppConfig implements ServletContextListener {


    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServletContext ctx = sce.getServletContext();

        ctx.setAttribute("dbUrl", "jdbc:mysql://localhost:3306/ecommerce-mvc");
        ctx.setAttribute("dbUsername", "root");
        ctx.setAttribute("dbPassword", "12345");
        ctx.setAttribute("redisHost", "localhost");
        ctx.setAttribute("redisPort", "6379");
        ctx.setAttribute("jwtExpirationHours", "24");

        try {
            DatabaseConfig.init(ctx);
        } catch (Exception e) {
            // Failed to initialize database config
        }

        if (!RedisConfig.isAvailable()) {
            // Redis is NOT available - caching will be skipped
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        // AppConfig destroyed - cleaning up resources
    }
}
