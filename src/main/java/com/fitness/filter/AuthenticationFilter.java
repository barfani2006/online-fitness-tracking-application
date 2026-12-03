package com.fitness.filter;

import com.fitness.dao.SettingDAO;
import com.fitness.dao.UserDAO;
import com.fitness.dao.impl.SettingDAOImpl;
import com.fitness.dao.impl.UserDAOImpl;
import com.fitness.model.User;
import com.fitness.util.CsrfUtil;
import com.fitness.util.ValidationUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Optional;

/**
 * Filter enforcing active-account authentication, maintenance-mode checks,
 * safe post-login redirect capture, and cache-control for protected member routes.
 */
@WebFilter(filterName = "AuthenticationFilter", urlPatterns = {
        "/dashboard",
        "/workouts",
        "/workouts/*",
        "/goals",
        "/goals/*",
        "/challenges",
        "/challenges/*",
        "/profile",
        "/profile/*",
        "/recommendations",
        "/content/submit",
        "/content/submit/*"
})
public class AuthenticationFilter implements Filter {

    private final UserDAO userDAO;
    private final SettingDAO settingDAO;

    public AuthenticationFilter() {
        this(new UserDAOImpl(), new SettingDAOImpl());
    }

    public AuthenticationFilter(UserDAO userDAO, SettingDAO settingDAO) {
        this.userDAO = userDAO;
        this.settingDAO = settingDAO;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        HttpSession session = req.getSession(false);
        User sessionUser = (session != null) ? (User) session.getAttribute("currentUser") : null;

        if (sessionUser == null || sessionUser.getId() == null) {
            redirectToLogin(req, resp, "Please sign in to access that page.");
            return;
        }

        // Re-verify account status from database so deactivated accounts cannot retain access
        Optional<User> freshUserOpt = userDAO.findById(sessionUser.getId());
        if (freshUserOpt.isEmpty() || !freshUserOpt.get().isActive()) {
            session.invalidate();
            redirectToLogin(req, resp, "Your session is no longer active. Please sign in again.");
            return;
        }
        User freshUser = freshUserOpt.get();
        session.setAttribute("currentUser", freshUser);
        CsrfUtil.generateToken(session);

        // Enforce maintenance mode for non-administrators
        if (!freshUser.isAdmin()) {
            Optional<String> maint = settingDAO.getSettingValue("app.maintenance.mode");
            if (maint.isPresent() && "true".equalsIgnoreCase(maint.get().trim())) {
                resp.setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
                req.setAttribute("maintenanceMessage", "PulseFit is temporarily undergoing scheduled maintenance. Please check back shortly.");
                req.getRequestDispatcher("/WEB-INF/views/error/db-unavailable.jsp").forward(req, resp);
                return;
            }
        }

        resp.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        resp.setHeader("Pragma", "no-cache");
        resp.setDateHeader("Expires", 0);

        chain.doFilter(request, response);
    }

    private void redirectToLogin(HttpServletRequest req, HttpServletResponse resp, String message) throws IOException {
        HttpSession newSession = req.getSession(true);
        if ("GET".equalsIgnoreCase(req.getMethod())) {
            String target = req.getRequestURI();
            String query = req.getQueryString();
            if (query != null && !query.isEmpty()) {
                target += "?" + query;
            }
            if (ValidationUtil.isSafeRelativeRedirect(req, target)) {
                newSession.setAttribute("targetAfterLogin", target);
            }
        }
        newSession.setAttribute("flashError", message);
        resp.sendRedirect(req.getContextPath() + "/login");
    }
}
