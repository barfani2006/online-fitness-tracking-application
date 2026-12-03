package com.fitness.servlet.admin;

import com.fitness.dao.SettingDAO;
import com.fitness.dao.impl.SettingDAOImpl;
import com.fitness.exception.DatabaseException;
import com.fitness.exception.ValidationException;
import com.fitness.model.AppSetting;
import com.fitness.model.User;
import com.fitness.util.AsyncAuditLogger;
import com.fitness.util.CsrfUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

/**
 * Controller for validated system configuration updates.
 */
@WebServlet(name = "AdminSettingsServlet", urlPatterns = {"/admin/settings"})
public class AdminSettingsServlet extends HttpServlet {

    private static final Logger logger = LoggerFactory.getLogger(AdminSettingsServlet.class);
    private final SettingDAO settingDAO;

    public AdminSettingsServlet() {
        this(new SettingDAOImpl());
    }

    public AdminSettingsServlet(SettingDAO settingDAO) {
        this.settingDAO = settingDAO;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        List<AppSetting> settings = settingDAO.findAll();
        req.setAttribute("settings", settings);
        req.setAttribute("activeNav", "admin-settings");
        req.setAttribute("pageTitle", "System Settings - Admin Console");
        req.setAttribute("pageHeading", "Application Configuration Parameters");

        HttpSession session = req.getSession(false);
        if (session != null) {
            CsrfUtil.generateToken(session);
            String flashSuccess = (String) session.getAttribute("flashSuccess");
            if (flashSuccess != null) {
                req.setAttribute("successMessage", flashSuccess);
                session.removeAttribute("flashSuccess");
            }
            String flashError = (String) session.getAttribute("flashError");
            if (flashError != null) {
                req.setAttribute("errorMessage", flashError);
                session.removeAttribute("flashError");
            }
        }

        req.getRequestDispatcher("/WEB-INF/views/admin/settings.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (!CsrfUtil.isValidToken(req)) {
            if (session != null) {
                session.setAttribute("flashError", "Security validation failed. Please refresh and try again.");
            }
            resp.sendRedirect(req.getContextPath() + "/admin/settings");
            return;
        }

        try {
            List<AppSetting> settings = settingDAO.findAll();
            for (AppSetting s : settings) {
                String newVal = req.getParameter(s.getKey());
                if (newVal != null) {
                    String validated = validateSettingValue(s.getKey(), newVal.trim());
                    settingDAO.updateSetting(s.getKey(), validated);
                }
            }
            logger.info("Admin updated system configuration settings");
            User admin = (User) session.getAttribute("currentUser");
            AsyncAuditLogger.getInstance().log(admin != null ? admin.getId() : null,
                    "SETTINGS_UPDATED", "AppSetting", null, "Admin updated platform configuration", req.getRemoteAddr());
            session.setAttribute("flashSuccess", "System configuration settings updated successfully.");

        } catch (ValidationException ve) {
            session.setAttribute("flashError", ve.getMessage());
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error updating system settings", e);
            session.setAttribute("flashError", "Failed to update configuration settings.");
        }
        resp.sendRedirect(req.getContextPath() + "/admin/settings");
    }

    private String validateSettingValue(String key, String value) {
        if (value.isEmpty() || value.length() > 255) {
            throw new ValidationException("Setting '" + key + "' must be between 1 and 255 characters.");
        }
        if ("app.registration.enabled".equals(key) || "app.maintenance.mode".equals(key)) {
            if (!"true".equalsIgnoreCase(value) && !"false".equalsIgnoreCase(value)) {
                throw new ValidationException("Setting '" + key + "' must be true or false.");
            }
            return value.toLowerCase();
        }
        if ("app.max.workout.duration".equals(key)) {
            try {
                int minutes = Integer.parseInt(value);
                if (minutes < 15 || minutes > 1440) {
                    throw new ValidationException("Maximum workout duration must be between 15 and 1440 minutes.");
                }
                return String.valueOf(minutes);
            } catch (NumberFormatException e) {
                throw new ValidationException("Maximum workout duration must be a valid whole number.");
            }
        }
        return value;
    }
}
