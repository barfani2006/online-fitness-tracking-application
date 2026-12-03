package com.fitness.listener;

import com.fitness.util.AsyncAuditLogger;
import com.fitness.util.DBConnectionManager;
import jakarta.servlet.ServletContext;
import jakarta.servlet.ServletContextEvent;
import jakarta.servlet.ServletContextListener;
import jakarta.servlet.SessionCookieConfig;
import jakarta.servlet.annotation.WebListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Application Lifecycle Listener managing HTTPS-aware session cookie hardening,
 * database startup verification, and graceful shutdown of pool and async audit worker.
 */
@WebListener
public class AppLifecycleListener implements ServletContextListener {

    public static final String CTX_DB_AVAILABLE = "pulsefit.dbAvailable";
    public static final String CTX_APP_ENV = "pulsefit.appEnv";

    private static final Logger logger = LoggerFactory.getLogger(AppLifecycleListener.class);

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        ServletContext ctx = sce.getServletContext();
        String appEnv = resolveSetting("APP_ENV", "development").toLowerCase();
        boolean production = "production".equalsIgnoreCase(appEnv);
        ctx.setAttribute(CTX_APP_ENV, appEnv);

        configureSessionCookies(ctx, production);
        logger.info("Initializing PulseFit Online Fitness Tracking Application (env={})...", appEnv);

        try {
            DBConnectionManager db = DBConnectionManager.getInstance();
            boolean healthy = db.isHealthy();
            ctx.setAttribute(CTX_DB_AVAILABLE, healthy);

            if (!healthy) {
                logger.error("Application initialized with unavailable database (env={}).", appEnv);
            } else {
                logger.info("Database verified (env={}, h2Fallback={}).", appEnv, db.isUsingH2Fallback());
            }

            AsyncAuditLogger.getInstance();
            logger.info("AsyncAuditLogger worker started.");
        } catch (Exception e) {
            ctx.setAttribute(CTX_DB_AVAILABLE, false);
            logger.error("Critical database startup failure: {}", e.getMessage());
            if ("true".equalsIgnoreCase(resolveSetting("FAIL_FAST_ON_DB_ERROR", "false"))) {
                throw new IllegalStateException("Startup aborted because database initialization failed.", e);
            }
        }
    }

    private void configureSessionCookies(ServletContext ctx, boolean production) {
        SessionCookieConfig cookieConfig = ctx.getSessionCookieConfig();
        cookieConfig.setHttpOnly(true);
        String cookieSecure = resolveSetting("COOKIE_SECURE", production ? "true" : "false");
        boolean secure = "auto".equalsIgnoreCase(cookieSecure) ? production : "true".equalsIgnoreCase(cookieSecure);
        cookieConfig.setSecure(secure);
        logger.debug("Configured session cookies (httpOnly=true, secure={}).", secure);
    }

    private String resolveSetting(String key, String fallback) {
        String val = System.getenv(key);
        if (val != null && !val.trim().isEmpty()) {
            return val.trim();
        }
        val = System.getProperty(key);
        if (val != null && !val.trim().isEmpty()) {
            return val.trim();
        }
        return fallback;
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        logger.info("Shutting down PulseFit Online Fitness Tracking Application...");

        try {
            AsyncAuditLogger.getInstance().shutdown();
            logger.info("AsyncAuditLogger shutdown complete.");
        } catch (Exception e) {
            logger.error("Error shutting down AsyncAuditLogger: {}", e.getMessage());
        }

        try {
            DBConnectionManager.getInstance().shutdown();
            logger.info("Database connection pool closed.");
        } catch (Exception e) {
            logger.error("Error closing DBConnectionManager: {}", e.getMessage());
        }
    }
}
