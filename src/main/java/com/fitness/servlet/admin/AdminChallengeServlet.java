package com.fitness.servlet.admin;

import com.fitness.exception.DatabaseException;
import com.fitness.exception.ValidationException;
import com.fitness.model.ChallengeMetric;
import com.fitness.model.FitnessChallenge;
import com.fitness.model.User;
import com.fitness.service.ChallengeService;
import com.fitness.service.impl.ChallengeServiceImpl;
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
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Controller for Administrator Community Challenge CRUD management.
 */
@WebServlet(name = "AdminChallengeServlet", urlPatterns = {"/admin/challenges", "/admin/challenges/*"})
public class AdminChallengeServlet extends HttpServlet {

    private static final Logger logger = LoggerFactory.getLogger(AdminChallengeServlet.class);
    private final ChallengeService challengeService;

    public AdminChallengeServlet() {
        this(new ChallengeServiceImpl());
    }

    public AdminChallengeServlet(ChallengeService challengeService) {
        this.challengeService = challengeService;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getParameter("action");
        if ("new".equalsIgnoreCase(action)) {
            showNewForm(req, resp);
        } else if ("edit".equalsIgnoreCase(action)) {
            showEditForm(req, resp);
        } else {
            listChallenges(req, resp);
        }
    }

    private void listChallenges(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        List<FitnessChallenge> challenges = challengeService.listAllChallenges();
        req.setAttribute("challenges", challenges);
        req.setAttribute("activeNav", "admin-challenges");
        req.setAttribute("pageTitle", "Challenge Management - Admin Console");
        req.setAttribute("pageHeading", "Community Challenges Administration");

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
        req.getRequestDispatcher("/WEB-INF/views/admin/challenges/manage.jsp").forward(req, resp);
    }

    private void showNewForm(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("metrics", ChallengeMetric.values());
        req.setAttribute("todayDate", LocalDate.now().toString());
        req.setAttribute("defaultEndDate", LocalDate.now().plusDays(30).toString());
        req.setAttribute("activeNav", "admin-challenges");
        req.setAttribute("pageTitle", "Create Challenge - Admin Console");
        req.setAttribute("pageHeading", "Create Community Challenge");
        CsrfUtil.generateToken(req.getSession(true));
        req.getRequestDispatcher("/WEB-INF/views/admin/challenges/form.jsp").forward(req, resp);
    }

    private void showEditForm(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Integer id = ValidationUtil.parsePositiveIntOrNull(req.getParameter("id"));
        if (id == null) {
            resp.sendRedirect(req.getContextPath() + "/admin/challenges");
            return;
        }
        Optional<FitnessChallenge> opt = challengeService.getChallengeById(id);
        if (opt.isEmpty()) {
            req.getSession().setAttribute("flashError", "Challenge not found.");
            resp.sendRedirect(req.getContextPath() + "/admin/challenges");
            return;
        }

        req.setAttribute("challenge", opt.get());
        req.setAttribute("isEdit", true);
        req.setAttribute("metrics", ChallengeMetric.values());
        req.setAttribute("activeNav", "admin-challenges");
        req.setAttribute("pageTitle", "Edit Challenge - Admin Console");
        req.setAttribute("pageHeading", "Modify Community Challenge");
        CsrfUtil.generateToken(req.getSession(true));
        req.getRequestDispatcher("/WEB-INF/views/admin/challenges/form.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (!CsrfUtil.isValidToken(req)) {
            if (session != null) {
                session.setAttribute("flashError", "Security validation failed. Please refresh and try again.");
            }
            resp.sendRedirect(req.getContextPath() + "/admin/challenges");
            return;
        }

        User admin = session != null ? (User) session.getAttribute("currentUser") : null;
        String action = req.getParameter("action");

        if ("create".equalsIgnoreCase(action)) {
            handleCreate(req, resp, admin);
        } else if ("update".equalsIgnoreCase(action)) {
            handleUpdate(req, resp, admin);
        } else if ("delete".equalsIgnoreCase(action)) {
            handleDelete(req, resp, admin);
        } else {
            resp.sendRedirect(req.getContextPath() + "/admin/challenges");
        }
    }

    private void handleCreate(HttpServletRequest req, HttpServletResponse resp, User admin) throws IOException {
        try {
            ChallengeMetric metric = ChallengeMetric.fromString(req.getParameter("targetMetric"));
            Integer targetGoal = ValidationUtil.parsePositiveIntOrNull(req.getParameter("targetGoal"));
            LocalDate startDate = ValidationUtil.parseDateOrNull(req.getParameter("startDate"));
            LocalDate endDate = ValidationUtil.parseDateOrNull(req.getParameter("endDate"));

            FitnessChallenge created = challengeService.createChallenge(
                    req.getParameter("title"),
                    req.getParameter("description"),
                    metric,
                    targetGoal != null ? targetGoal : -1,
                    req.getParameter("badgeName"),
                    startDate,
                    endDate,
                    admin != null ? admin.getId() : null
            );

            logger.info("Admin created challenge id={}", created.getId());
            AsyncAuditLogger.getInstance().log(admin != null ? admin.getId() : null,
                    "CHALLENGE_CREATED", "FitnessChallenge", created.getId(),
                    "Admin created community challenge #" + created.getId(), req.getRemoteAddr());
            req.getSession().setAttribute("flashSuccess", "Challenge created successfully.");
        } catch (ValidationException ve) {
            req.getSession().setAttribute("flashError", ve.getMessage());
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error creating challenge", e);
            req.getSession().setAttribute("flashError", "Failed to create challenge.");
        }
        resp.sendRedirect(req.getContextPath() + "/admin/challenges");
    }

    private void handleUpdate(HttpServletRequest req, HttpServletResponse resp, User admin) throws IOException {
        try {
            Integer id = ValidationUtil.parsePositiveIntOrNull(req.getParameter("id"));
            if (id == null) {
                req.getSession().setAttribute("flashError", "Invalid challenge identifier.");
                resp.sendRedirect(req.getContextPath() + "/admin/challenges");
                return;
            }
            ChallengeMetric metric = ChallengeMetric.fromString(req.getParameter("targetMetric"));
            Integer targetGoal = ValidationUtil.parsePositiveIntOrNull(req.getParameter("targetGoal"));
            LocalDate startDate = ValidationUtil.parseDateOrNull(req.getParameter("startDate"));
            LocalDate endDate = ValidationUtil.parseDateOrNull(req.getParameter("endDate"));

            boolean ok = challengeService.updateChallenge(
                    id,
                    req.getParameter("title"),
                    req.getParameter("description"),
                    metric,
                    targetGoal != null ? targetGoal : -1,
                    req.getParameter("badgeName"),
                    startDate,
                    endDate
            );

            if (ok) {
                logger.info("Admin updated challenge id={}", id);
                AsyncAuditLogger.getInstance().log(admin != null ? admin.getId() : null,
                        "CHALLENGE_UPDATED", "FitnessChallenge", id,
                        "Admin updated community challenge #" + id, req.getRemoteAddr());
                req.getSession().setAttribute("flashSuccess", "Challenge updated successfully.");
            } else {
                req.getSession().setAttribute("flashError", "Challenge not found.");
            }
        } catch (ValidationException ve) {
            req.getSession().setAttribute("flashError", ve.getMessage());
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error updating challenge", e);
            req.getSession().setAttribute("flashError", "Failed to update challenge.");
        }
        resp.sendRedirect(req.getContextPath() + "/admin/challenges");
    }

    private void handleDelete(HttpServletRequest req, HttpServletResponse resp, User admin) throws IOException {
        try {
            Integer id = ValidationUtil.parsePositiveIntOrNull(req.getParameter("id"));
            boolean ok = id != null && challengeService.deleteChallenge(id);
            if (ok) {
                logger.info("Admin deleted challenge id={}", id);
                AsyncAuditLogger.getInstance().log(admin != null ? admin.getId() : null,
                        "CHALLENGE_DELETED", "FitnessChallenge", id,
                        "Admin deleted challenge #" + id, req.getRemoteAddr());
                req.getSession().setAttribute("flashSuccess", "Challenge removed successfully.");
            } else {
                req.getSession().setAttribute("flashError", "Challenge not found.");
            }
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error deleting challenge", e);
            req.getSession().setAttribute("flashError", "Failed to delete challenge.");
        }
        resp.sendRedirect(req.getContextPath() + "/admin/challenges");
    }
}
