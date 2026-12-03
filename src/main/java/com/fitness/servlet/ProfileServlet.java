package com.fitness.servlet;

import com.fitness.exception.DatabaseException;
import com.fitness.exception.ValidationException;
import com.fitness.model.FitnessLevel;
import com.fitness.model.Gender;
import com.fitness.model.User;
import com.fitness.service.UserService;
import com.fitness.service.impl.UserServiceImpl;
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
import java.util.Optional;

/**
 * Controller managing member profile details, BMI calculation, and session-rotating password updates.
 */
@WebServlet(name = "ProfileServlet", urlPatterns = {"/profile", "/profile/*"})
public class ProfileServlet extends HttpServlet {

    private static final Logger logger = LoggerFactory.getLogger(ProfileServlet.class);
    private final UserService userService;

    public ProfileServlet() {
        this(new UserServiceImpl());
    }

    public ProfileServlet(UserService userService) {
        this.userService = userService;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        User sessionUser = (session != null) ? (User) session.getAttribute("currentUser") : null;
        if (sessionUser == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        Optional<User> freshUserOpt = userService.findById(sessionUser.getId());
        User user = freshUserOpt.orElse(sessionUser);
        session.setAttribute("currentUser", user);

        req.setAttribute("user", user);
        req.setAttribute("bmi", user.calculateBMI());
        req.setAttribute("fitnessLevels", FitnessLevel.values());
        req.setAttribute("genders", Gender.values());
        req.setAttribute("activeNav", "profile");
        req.setAttribute("pageTitle", "My Profile - PulseFit");
        req.setAttribute("pageHeading", "Profile & Health Settings");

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

        CsrfUtil.generateToken(session);
        req.getRequestDispatcher("/WEB-INF/views/user/profile.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        User user = (session != null) ? (User) session.getAttribute("currentUser") : null;
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        if (!CsrfUtil.isValidToken(req)) {
            session.setAttribute("flashError", "Security validation failed. Please refresh and try again.");
            resp.sendRedirect(req.getContextPath() + "/profile");
            return;
        }

        String action = req.getParameter("action");
        if ("update_profile".equalsIgnoreCase(action)) {
            handleUpdateProfile(req, resp, user);
        } else if ("change_password".equalsIgnoreCase(action)) {
            handleChangePassword(req, resp, user);
        } else {
            resp.sendRedirect(req.getContextPath() + "/profile");
        }
    }

    private void handleUpdateProfile(HttpServletRequest req, HttpServletResponse resp, User user) throws IOException {
        try {
            User updated = userService.updateProfile(
                    user.getId(),
                    req.getParameter("fullName"),
                    req.getParameter("age"),
                    req.getParameter("gender"),
                    req.getParameter("fitnessLevel"),
                    req.getParameter("weightKg"),
                    req.getParameter("heightCm")
            );
            req.getSession().setAttribute("currentUser", updated);
            req.getSession().setAttribute("flashSuccess", "Profile details updated successfully.");
            logger.info("User {} updated profile details", user.getId());
        } catch (ValidationException ve) {
            req.getSession().setAttribute("flashError", ve.getMessage());
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error updating profile for user={}", user.getId(), e);
            req.getSession().setAttribute("flashError", "Unable to update profile details. Please check your entries.");
        }
        resp.sendRedirect(req.getContextPath() + "/profile");
    }

    private void handleChangePassword(HttpServletRequest req, HttpServletResponse resp, User user) throws IOException {
        try {
            userService.changePassword(
                    user.getId(),
                    req.getParameter("currentPassword"),
                    req.getParameter("newPassword"),
                    req.getParameter("confirmNewPassword")
            );

            // Rotate session and CSRF token after password change
            HttpSession oldSession = req.getSession(false);
            if (oldSession != null) {
                oldSession.invalidate();
            }
            HttpSession newSession = req.getSession(true);
            User freshUser = userService.findById(user.getId()).orElse(user);
            newSession.setAttribute("currentUser", freshUser);
            CsrfUtil.generateToken(newSession);
            newSession.setAttribute("flashSuccess", "Password updated and session refreshed.");

            logger.info("User {} changed password successfully", user.getId());
            AsyncAuditLogger.getInstance().log(user.getId(), "PASSWORD_CHANGED", "User", user.getId(),
                    "User changed account password", req.getRemoteAddr());

        } catch (ValidationException ve) {
            req.getSession().setAttribute("flashError", ve.getMessage());
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error changing password for user={}", user.getId(), e);
            req.getSession().setAttribute("flashError", "Unable to change password right now.");
        }
        resp.sendRedirect(req.getContextPath() + "/profile");
    }
}
