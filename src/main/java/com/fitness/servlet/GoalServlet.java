package com.fitness.servlet;

import com.fitness.exception.DatabaseException;
import com.fitness.exception.ValidationException;
import com.fitness.model.FitnessGoal;
import com.fitness.model.GoalStatus;
import com.fitness.model.GoalType;
import com.fitness.model.User;
import com.fitness.service.GoalService;
import com.fitness.service.impl.GoalServiceImpl;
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
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Controller managing personal fitness goals, pagination, validation, and progress updates via GoalService.
 */
@WebServlet(name = "GoalServlet", urlPatterns = {"/goals", "/goals/*"})
public class GoalServlet extends HttpServlet {

    private static final Logger logger = LoggerFactory.getLogger(GoalServlet.class);
    private final GoalService goalService;

    public GoalServlet() {
        this(new GoalServiceImpl());
    }

    public GoalServlet(GoalService goalService) {
        this.goalService = goalService;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        User user = (session != null) ? (User) session.getAttribute("currentUser") : null;
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        String action = req.getParameter("action");
        if (action == null) action = "list";

        switch (action) {
            case "new":
                showNewForm(req, resp);
                break;
            case "edit":
                showEditForm(req, resp, user.getId());
                break;
            default:
                listGoals(req, resp, user.getId());
                break;
        }
    }

    private void listGoals(HttpServletRequest req, HttpServletResponse resp, int userId) throws ServletException, IOException {
        int page = 1;
        int pageSize = 9;
        Integer parsedPage = ValidationUtil.parsePositiveIntOrNull(req.getParameter("page"));
        if (parsedPage != null) {
            page = parsedPage;
        }

        int totalCount = goalService.countUserGoals(userId);
        int totalPages = (int) Math.ceil((double) totalCount / pageSize);
        if (totalPages > 0 && page > totalPages) {
            page = totalPages;
        }
        int offset = (page - 1) * pageSize;

        List<FitnessGoal> goals = goalService.getUserGoals(userId, offset, pageSize);
        req.setAttribute("goals", goals);
        req.setAttribute("totalCount", totalCount);
        req.setAttribute("currentPage", page);
        req.setAttribute("totalPages", totalPages);
        req.setAttribute("activeNav", "goals");
        req.setAttribute("pageTitle", "Fitness Goals - PulseFit");
        req.setAttribute("pageHeading", "Personal Fitness Goals & Milestones");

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

        req.getRequestDispatcher("/WEB-INF/views/goal/list.jsp").forward(req, resp);
    }

    private void showNewForm(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("goalTypes", GoalType.values());
        req.setAttribute("todayDate", LocalDate.now().toString());
        req.setAttribute("activeNav", "goals");
        req.setAttribute("pageTitle", "Create Goal - PulseFit");
        req.setAttribute("pageHeading", "Set New Fitness Goal");
        CsrfUtil.generateToken(req.getSession(true));
        req.getRequestDispatcher("/WEB-INF/views/goal/form.jsp").forward(req, resp);
    }

    private void showEditForm(HttpServletRequest req, HttpServletResponse resp, int userId) throws ServletException, IOException {
        Integer goalId = ValidationUtil.parsePositiveIntOrNull(req.getParameter("id"));
        if (goalId == null) {
            resp.sendRedirect(req.getContextPath() + "/goals");
            return;
        }

        Optional<FitnessGoal> goalOpt = goalService.getOwnedGoal(userId, goalId);
        if (goalOpt.isEmpty()) {
            req.getSession().setAttribute("flashError", "Goal record not found or access denied.");
            resp.sendRedirect(req.getContextPath() + "/goals");
            return;
        }

        req.setAttribute("goal", goalOpt.get());
        req.setAttribute("goalTypes", GoalType.values());
        req.setAttribute("todayDate", LocalDate.now().toString());
        req.setAttribute("isEdit", true);
        req.setAttribute("activeNav", "goals");
        req.setAttribute("pageTitle", "Edit Goal - PulseFit");
        req.setAttribute("pageHeading", "Update Fitness Goal");
        CsrfUtil.generateToken(req.getSession(true));
        req.getRequestDispatcher("/WEB-INF/views/goal/form.jsp").forward(req, resp);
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
            resp.sendRedirect(req.getContextPath() + "/goals");
            return;
        }

        String action = req.getParameter("action");
        if ("create".equalsIgnoreCase(action)) {
            handleCreateGoal(req, resp, user);
        } else if ("update".equalsIgnoreCase(action)) {
            handleUpdateGoal(req, resp, user);
        } else if ("update_progress".equalsIgnoreCase(action)) {
            handleUpdateProgress(req, resp, user);
        } else if ("delete".equalsIgnoreCase(action)) {
            handleDeleteGoal(req, resp, user);
        } else {
            resp.sendRedirect(req.getContextPath() + "/goals");
        }
    }

    private void handleCreateGoal(HttpServletRequest req, HttpServletResponse resp, User user) throws ServletException, IOException {
        try {
            GoalType goalType = GoalType.fromString(req.getParameter("goalType"));
            BigDecimal targetValue = parseDecimalOrThrow(req.getParameter("targetValue"), "Target value");
            LocalDate startDate = ValidationUtil.parseDateOrNull(req.getParameter("startDate"));
            LocalDate targetDate = ValidationUtil.parseDateOrNull(req.getParameter("targetDate"));

            FitnessGoal goal = goalService.createGoal(user.getId(), req.getParameter("title"),
                    goalType, targetValue, req.getParameter("unit"), startDate, targetDate);

            logger.info("Goal created: id={}, user={}", goal.getId(), user.getId());
            req.getSession().setAttribute("flashSuccess", "Fitness goal created successfully.");
            resp.sendRedirect(req.getContextPath() + "/goals");

        } catch (ValidationException ve) {
            req.setAttribute("errorMessage", ve.getMessage());
            showNewForm(req, resp);
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error creating goal for user={}", user.getId(), e);
            req.setAttribute("errorMessage", "Unable to create goal. Please check your entries.");
            showNewForm(req, resp);
        }
    }

    private void handleUpdateGoal(HttpServletRequest req, HttpServletResponse resp, User user) throws IOException {
        try {
            Integer goalId = ValidationUtil.parsePositiveIntOrNull(req.getParameter("id"));
            if (goalId == null) {
                req.getSession().setAttribute("flashError", "Invalid goal identifier.");
                resp.sendRedirect(req.getContextPath() + "/goals");
                return;
            }

            BigDecimal targetValue = parseDecimalOrThrow(req.getParameter("targetValue"), "Target value");
            LocalDate targetDate = ValidationUtil.parseDateOrNull(req.getParameter("targetDate"));
            String statusStr = req.getParameter("status");
            GoalStatus status = (statusStr != null && !statusStr.trim().isEmpty()) ? GoalStatus.fromString(statusStr) : null;

            boolean updated = goalService.updateGoal(user.getId(), goalId, req.getParameter("title"),
                    targetValue, req.getParameter("unit"), targetDate, status);

            if (!updated) {
                req.getSession().setAttribute("flashError", "Goal not found or access denied.");
            } else {
                logger.info("Goal updated: id={}, user={}", goalId, user.getId());
                req.getSession().setAttribute("flashSuccess", "Goal updated successfully.");
            }
        } catch (ValidationException ve) {
            req.getSession().setAttribute("flashError", ve.getMessage());
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error updating goal for user={}", user.getId(), e);
            req.getSession().setAttribute("flashError", "Unable to update goal. Please verify all inputs.");
        }
        resp.sendRedirect(req.getContextPath() + "/goals");
    }

    private void handleUpdateProgress(HttpServletRequest req, HttpServletResponse resp, User user) throws IOException {
        try {
            Integer goalId = ValidationUtil.parsePositiveIntOrNull(req.getParameter("id"));
            if (goalId == null) {
                req.getSession().setAttribute("flashError", "Invalid goal identifier.");
                resp.sendRedirect(req.getContextPath() + "/goals");
                return;
            }
            BigDecimal newCurrent = parseDecimalOrThrow(req.getParameter("currentValue"), "Current progress");
            boolean updated = goalService.updateGoalProgress(user.getId(), goalId, newCurrent);
            if (updated) {
                req.getSession().setAttribute("flashSuccess", "Goal progress updated.");
            } else {
                req.getSession().setAttribute("flashError", "Goal not found or access denied.");
            }
        } catch (ValidationException ve) {
            req.getSession().setAttribute("flashError", ve.getMessage());
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error updating goal progress for user={}", user.getId(), e);
            req.getSession().setAttribute("flashError", "Unable to update goal progress.");
        }
        resp.sendRedirect(req.getContextPath() + "/goals");
    }

    private void handleDeleteGoal(HttpServletRequest req, HttpServletResponse resp, User user) throws IOException {
        try {
            Integer goalId = ValidationUtil.parsePositiveIntOrNull(req.getParameter("id"));
            boolean deleted = goalId != null && goalService.deleteGoal(user.getId(), goalId);
            if (deleted) {
                req.getSession().setAttribute("flashSuccess", "Goal deleted successfully.");
            } else {
                req.getSession().setAttribute("flashError", "Goal not found or access denied.");
            }
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error deleting goal for user={}", user.getId(), e);
            req.getSession().setAttribute("flashError", "Unable to delete goal.");
        }
        resp.sendRedirect(req.getContextPath() + "/goals");
    }

    private BigDecimal parseDecimalOrThrow(String raw, String fieldLabel) {
        if (raw == null || raw.trim().isEmpty()) {
            throw new ValidationException(fieldLabel + " is required.");
        }
        try {
            return new BigDecimal(raw.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException(fieldLabel + " must be a valid number.");
        }
    }
}
