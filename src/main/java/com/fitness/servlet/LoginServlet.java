package com.fitness.servlet;

import com.fitness.exception.AuthenticationException;
import com.fitness.model.User;
import com.fitness.service.UserService;
import com.fitness.service.impl.UserServiceImpl;
import com.fitness.util.AsyncAuditLogger;
import com.fitness.util.CsrfUtil;
import com.fitness.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.Optional;

/**
 * Controller handling user authentication, session rotation, and safe post-login redirects.
 */
@WebServlet(name = "LoginServlet", urlPatterns = {"/login"})
public class LoginServlet extends HttpServlet {

    private static final Logger logger = LoggerFactory.getLogger(LoginServlet.class);
    private final UserService userService;

    public LoginServlet() {
        this(new UserServiceImpl());
    }

    public LoginServlet(UserService userService) {
        this.userService = userService;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(true);
        User existing = (User) session.getAttribute("currentUser");
        if (existing != null) {
            resp.sendRedirect(req.getContextPath() + (existing.isAdmin() ? "/admin/dashboard" : "/dashboard"));
            return;
        }

        transferFlashMessages(session, req);
        CsrfUtil.generateToken(session);
        req.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(true);

        if (!CsrfUtil.isValidToken(req)) {
            CsrfUtil.generateToken(session);
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            req.setAttribute("errorMessage", "Security validation failed. Please refresh and try again.");
            req.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(req, resp);
            return;
        }

        String email = req.getParameter("email");
        String password = req.getParameter("password");

        if (email == null || email.trim().isEmpty() || password == null || password.isEmpty()) {
            req.setAttribute("errorMessage", "Email address and password are required.");
            req.setAttribute("formEmail", email);
            req.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(req, resp);
            return;
        }

        String maskedEmail = ValidationUtil.maskEmailForLog(email.trim());

        try {
            Optional<User> userOpt = userService.authenticate(email, password);
            if (userOpt.isEmpty()) {
                logger.warn("Failed login attempt for {}", maskedEmail);
                AsyncAuditLogger.getInstance().log(null, "LOGIN_FAILURE", "User", null,
                        "Failed authentication attempt for " + maskedEmail, req.getRemoteAddr());
                req.setAttribute("errorMessage", "Invalid email address or password.");
                req.setAttribute("formEmail", email.trim());
                req.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(req, resp);
                return;
            }

            User user = userOpt.get();
            String savedTarget = (String) session.getAttribute("targetAfterLogin");

            // Rotate session to prevent session fixation
            session.invalidate();
            HttpSession newSession = req.getSession(true);
            newSession.setAttribute("currentUser", user);
            CsrfUtil.generateToken(newSession);

            logger.info("User authenticated: id={}, role={}", user.getId(), user.getRole());
            AsyncAuditLogger.getInstance().log(user.getId(), "LOGIN_SUCCESS", "User", user.getId(),
                    "Authenticated session started (" + user.getRole() + ")", req.getRemoteAddr());

            if (ValidationUtil.isSafeRelativeRedirect(req, savedTarget)) {
                resp.sendRedirect(savedTarget);
                return;
            }

            resp.sendRedirect(req.getContextPath() + (user.isAdmin() ? "/admin/dashboard" : "/dashboard"));

        } catch (AuthenticationException ae) {
            logger.warn("Inactive account login attempt for {}", maskedEmail);
            AsyncAuditLogger.getInstance().log(null, "LOGIN_FAILURE", "User", null,
                    "Deactivated account login blocked for " + maskedEmail, req.getRemoteAddr());
            req.setAttribute("errorMessage", ae.getMessage());
            req.setAttribute("formEmail", email.trim());
            req.getRequestDispatcher("/WEB-INF/views/auth/login.jsp").forward(req, resp);
        }
    }

    private void transferFlashMessages(HttpSession session, HttpServletRequest req) {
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
}
