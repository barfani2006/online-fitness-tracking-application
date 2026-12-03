package com.fitness.servlet;

import com.fitness.util.DBConnectionManager;
import com.google.gson.Gson;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Health check endpoint verifying live database connectivity without exposing secrets or environment configuration.
 */
@WebServlet(name = "HealthServlet", urlPatterns = {"/health"})
public class HealthServlet extends HttpServlet {

    private final DBConnectionManager dbManager;
    private final Gson gson = new Gson();

    public HealthServlet() {
        this(null);
    }

    public HealthServlet(DBConnectionManager dbManager) {
        this.dbManager = dbManager;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        resp.setContentType("application/json;charset=UTF-8");
        resp.setHeader("Cache-Control", "no-store");

        boolean dbUp = false;
        try {
            DBConnectionManager manager = dbManager != null ? dbManager : DBConnectionManager.getInstance();
            dbUp = manager.isHealthy();
        } catch (Exception ignored) {
            dbUp = false;
        }

        Map<String, String> payload = new LinkedHashMap<>();
        payload.put("status", dbUp ? "UP" : "DOWN");
        payload.put("database", dbUp ? "UP" : "DOWN");

        resp.setStatus(dbUp ? HttpServletResponse.SC_OK : HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        resp.getWriter().write(gson.toJson(payload));
    }
}
