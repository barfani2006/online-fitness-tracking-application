package com.fitness.servlet;

import com.fitness.exception.DatabaseException;
import com.fitness.exception.ValidationException;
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

/**
 * Controller handling public user registration with setting policy enforcement and validation.
 */
@WebServlet(name = "RegisterServlet", urlPatterns = {"/register"})
public class RegisterServlet extends HttpServlet {

    private static final Logger logger = LoggerFactory.getLogger(RegisterServlet.class);
    private final UserService userService;

    public RegisterServlet() {
        this(new UserServiceImpl());
    }

    public RegisterServlet(UserService userService) {
        this.userService = userService;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(true);
        if (session.getAttribute("currentUser") != null) {
            resp.sendRedirect(req.getContextPath() + "/dashboard");
            return;
        }
        req.setAttribute("registrationEnabled", userService.isRegistrationEnabled());
        CsrfUtil.generateToken(session);
        req.getRequestDispatcher("/WEB-INF/views/auth/register.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(true);
        req.setAttribute("registrationEnabled", userService.isRegistrationEnabled());

        if (!CsrfUtil.isValidToken(req)) {
            CsrfUtil.generateToken(session);
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            req.setAttribute("errorMessage", "Security validation failed. Please refresh and try again.");
            req.getRequestDispatcher("/WEB-INF/views/auth/register.jsp").forward(req, resp);
            return;
        }

        String fullName = req.getParameter("fullName");
        String email = req.getParameter("email");
        String password = req.getParameter("password");
        String confirmPassword = req.getParameter("confirmPassword");
        String ageStr = req.getParameter("age");
        String genderStr = req.getParameter("gender");
        String fitnessLevelStr = req.getParameter("fitnessLevel");
        String weightStr = req.getParameter("weightKg");
        String heightStr = req.getParameter("heightCm");

        try {
            User user = userService.registerMember(fullName, email, password, confirmPassword,
                    ageStr, genderStr, fitnessLevelStr, weightStr, heightStr);

            logger.info("New member registered: id={}", user.getId());
            AsyncAuditLogger.getInstance().log(user.getId(), "USER_REGISTER", "User", user.getId(),
                    "Registered member account (" + ValidationUtil.maskEmailForLog(user.getEmail()) + ")", req.getRemoteAddr());

            session.setAttribute("flashSuccess", "Account created successfully! Please sign in to continue.");
            resp.sendRedirect(req.getContextPath() + "/login");

        } catch (ValidationException ve) {
            populateFormValues(req, fullName, email, ageStr, genderStr, fitnessLevelStr, weightStr, heightStr);
            req.setAttribute("errorMessage", ve.getMessage());
            req.getRequestDispatcher("/WEB-INF/views/auth/register.jsp").forward(req, resp);
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Unexpected error during registration", e);
            populateFormValues(req, fullName, email, ageStr, genderStr, fitnessLevelStr, weightStr, heightStr);
            req.setAttribute("errorMessage", "Unable to complete registration right now. Please verify your entries and try again.");
            req.getRequestDispatcher("/WEB-INF/views/auth/register.jsp").forward(req, resp);
        }
    }

    private void populateFormValues(HttpServletRequest req, String fullName, String email, String ageStr,
                                    String genderStr, String fitnessLevelStr, String weightStr, String heightStr) {
        req.setAttribute("formFullName", fullName);
        req.setAttribute("formEmail", email);
        req.setAttribute("formAge", ageStr);
        req.setAttribute("formGender", genderStr);
        req.setAttribute("formFitnessLevel", fitnessLevelStr);
        req.setAttribute("formWeightKg", weightStr);
        req.setAttribute("formHeightCm", heightStr);
    }
}
