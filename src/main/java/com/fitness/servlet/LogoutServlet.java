package com.fitness.servlet;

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

/**
 * Controller enforcing CSRF-protected POST logout and safe session invalidation.
 */
@WebServlet(name = "LogoutServlet", urlPatterns = {"/logout"})
public class LogoutServlet extends HttpServlet {

    private static final Logger logger = LoggerFactory.getLogger(LogoutServlet.class);

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        resp.setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);
        req.setAttribute("errorMessage", "Logout requires a confirmed form submission for security.");
        req.getRequestDispatcher("/WEB-INF/views/error/405.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (session == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        if (!CsrfUtil.isValidToken(req)) {
            session.setAttribute("flashError", "Security validation failed while signing out. Please try again.");
            User user = (User) session.getAttribute("currentUser");
            resp.sendRedirect(req.getContextPath() + (user != null && user.isAdmin() ? "/admin/dashboard" : "/dashboard"));
            return;
        }

        User user = (User) session.getAttribute("currentUser");
        if (user != null) {
            logger.info("User logged out: id={}", user.getId());
            AsyncAuditLogger.getInstance().log(user.getId(), "LOGOUT", "User", user.getId(),
                    "User signed out safely", req.getRemoteAddr());
        }

        session.invalidate();
        HttpSession newSession = req.getSession(true);
        CsrfUtil.generateToken(newSession);
        newSession.setAttribute("flashSuccess", "You have been signed out safely.");
        resp.sendRedirect(req.getContextPath() + "/login");
    }
}
