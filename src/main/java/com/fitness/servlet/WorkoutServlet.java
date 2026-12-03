package com.fitness.servlet;

import com.fitness.exception.DatabaseException;
import com.fitness.exception.ValidationException;
import com.fitness.model.User;
import com.fitness.model.Workout;
import com.fitness.model.WorkoutIntensity;
import com.fitness.service.WorkoutService;
import com.fitness.service.impl.WorkoutServiceImpl;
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
 * Controller managing workout CRUD, detail inspection, search, sorting, and pagination via WorkoutService.
 */
@WebServlet(name = "WorkoutServlet", urlPatterns = {"/workouts", "/workouts/*"})
public class WorkoutServlet extends HttpServlet {

    private static final Logger logger = LoggerFactory.getLogger(WorkoutServlet.class);
    private final WorkoutService workoutService;

    public WorkoutServlet() {
        this(new WorkoutServiceImpl());
    }

    public WorkoutServlet(WorkoutService workoutService) {
        this.workoutService = workoutService;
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
            case "view":
                showDetailView(req, resp, user.getId());
                break;
            default:
                listWorkouts(req, resp, user.getId());
                break;
        }
    }

    private void listWorkouts(HttpServletRequest req, HttpServletResponse resp, int userId) throws ServletException, IOException {
        String keyword = req.getParameter("keyword");
        String categoryIdStr = req.getParameter("categoryId");
        String startDateStr = req.getParameter("startDate");
        String endDateStr = req.getParameter("endDate");
        String sortBy = req.getParameter("sortBy");
        String sortOrder = req.getParameter("sortOrder");
        String pageStr = req.getParameter("page");

        Integer categoryId = ValidationUtil.parsePositiveIntOrNull(categoryIdStr);
        LocalDate startDate = ValidationUtil.parseDateOrNull(startDateStr);
        LocalDate endDate = ValidationUtil.parseDateOrNull(endDateStr);

        int page = 1;
        int pageSize = 10;
        Integer parsedPage = ValidationUtil.parsePositiveIntOrNull(pageStr);
        if (parsedPage != null) {
            page = parsedPage;
        }

        int totalCount = workoutService.countWorkouts(userId, keyword, categoryId, startDate, endDate);
        int totalPages = (int) Math.ceil((double) totalCount / pageSize);
        if (totalPages > 0 && page > totalPages) {
            page = totalPages;
        }
        int offset = (page - 1) * pageSize;

        List<Workout> workouts = workoutService.searchWorkouts(userId, keyword, categoryId, startDate, endDate, sortBy, sortOrder, offset, pageSize);

        req.setAttribute("workouts", workouts);
        req.setAttribute("categories", workoutService.getAllCategories());
        req.setAttribute("totalCount", totalCount);
        req.setAttribute("currentPage", page);
        req.setAttribute("totalPages", totalPages);
        req.setAttribute("keyword", keyword);
        req.setAttribute("selectedCategoryId", categoryId);
        req.setAttribute("startDate", startDateStr);
        req.setAttribute("endDate", endDateStr);
        req.setAttribute("sortBy", sortBy);
        req.setAttribute("sortOrder", sortOrder);
        req.setAttribute("activeNav", "workouts");
        req.setAttribute("pageTitle", "My Workouts - PulseFit");
        req.setAttribute("pageHeading", "Workout Management & Log History");

        transferFlashMessages(req);
        req.getRequestDispatcher("/WEB-INF/views/workout/list.jsp").forward(req, resp);
    }

    private void showNewForm(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("categories", workoutService.getAllCategories());
        req.setAttribute("intensities", WorkoutIntensity.values());
        req.setAttribute("maxDuration", workoutService.getMaxWorkoutDuration());
        req.setAttribute("todayDate", LocalDate.now().toString());
        req.setAttribute("activeNav", "workouts");
        req.setAttribute("pageTitle", "Log Workout - PulseFit");
        req.setAttribute("pageHeading", "Record New Workout Activity");
        CsrfUtil.generateToken(req.getSession(true));
        req.getRequestDispatcher("/WEB-INF/views/workout/form.jsp").forward(req, resp);
    }

    private void showEditForm(HttpServletRequest req, HttpServletResponse resp, int userId) throws ServletException, IOException {
        Integer workoutId = ValidationUtil.parsePositiveIntOrNull(req.getParameter("id"));
        if (workoutId == null) {
            resp.sendRedirect(req.getContextPath() + "/workouts");
            return;
        }

        Optional<Workout> workoutOpt = workoutService.getOwnedWorkout(userId, workoutId);
        if (workoutOpt.isEmpty()) {
            req.getSession().setAttribute("flashError", "Workout record not found or access denied.");
            resp.sendRedirect(req.getContextPath() + "/workouts");
            return;
        }

        req.setAttribute("workout", workoutOpt.get());
        req.setAttribute("categories", workoutService.getAllCategories());
        req.setAttribute("intensities", WorkoutIntensity.values());
        req.setAttribute("maxDuration", workoutService.getMaxWorkoutDuration());
        req.setAttribute("todayDate", LocalDate.now().toString());
        req.setAttribute("isEdit", true);
        req.setAttribute("activeNav", "workouts");
        req.setAttribute("pageTitle", "Edit Workout - PulseFit");
        req.setAttribute("pageHeading", "Update Workout Record");
        CsrfUtil.generateToken(req.getSession(true));
        req.getRequestDispatcher("/WEB-INF/views/workout/form.jsp").forward(req, resp);
    }

    private void showDetailView(HttpServletRequest req, HttpServletResponse resp, int userId) throws ServletException, IOException {
        Integer workoutId = ValidationUtil.parsePositiveIntOrNull(req.getParameter("id"));
        if (workoutId == null) {
            resp.sendRedirect(req.getContextPath() + "/workouts");
            return;
        }

        Optional<Workout> workoutOpt = workoutService.getOwnedWorkout(userId, workoutId);
        if (workoutOpt.isEmpty()) {
            req.getSession().setAttribute("flashError", "Workout record not found or access denied.");
            resp.sendRedirect(req.getContextPath() + "/workouts");
            return;
        }

        req.setAttribute("workout", workoutOpt.get());
        req.setAttribute("activeNav", "workouts");
        req.setAttribute("pageTitle", "Workout Details - PulseFit");
        req.setAttribute("pageHeading", "Session Detail Summary");
        req.getRequestDispatcher("/WEB-INF/views/workout/detail.jsp").forward(req, resp);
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
            resp.sendRedirect(req.getContextPath() + "/workouts");
            return;
        }

        String action = req.getParameter("action");
        if ("create".equalsIgnoreCase(action)) {
            handleCreateWorkout(req, resp, user);
        } else if ("update".equalsIgnoreCase(action)) {
            handleUpdateWorkout(req, resp, user);
        } else if ("delete".equalsIgnoreCase(action)) {
            handleDeleteWorkout(req, resp, user);
        } else {
            resp.sendRedirect(req.getContextPath() + "/workouts");
        }
    }

    private void handleCreateWorkout(HttpServletRequest req, HttpServletResponse resp, User user) throws ServletException, IOException {
        String activityName = req.getParameter("activityName");
        String categoryIdStr = req.getParameter("categoryId");
        String workoutDateStr = req.getParameter("workoutDate");
        String durationMinutesStr = req.getParameter("durationMinutes");
        String intensityStr = req.getParameter("intensity");
        String caloriesBurnedStr = req.getParameter("caloriesBurned");
        String notes = req.getParameter("notes");

        try {
            Integer categoryId = ValidationUtil.parsePositiveIntOrNull(categoryIdStr);
            LocalDate workoutDate = ValidationUtil.parseDateOrNull(workoutDateStr);
            Integer duration = ValidationUtil.parsePositiveIntOrNull(durationMinutesStr);
            Integer calories = parseOptionalNonNegativeInt(caloriesBurnedStr);
            WorkoutIntensity intensity = WorkoutIntensity.fromString(intensityStr);

            Workout saved = workoutService.createWorkout(user.getId(), activityName, categoryId, workoutDate,
                    duration, intensity, calories, notes);

            logger.info("Workout logged: id={}, user={}", saved.getId(), user.getId());
            req.getSession().setAttribute("flashSuccess", "Workout recorded and goal/challenge progress updated.");
            resp.sendRedirect(req.getContextPath() + "/workouts");

        } catch (ValidationException ve) {
            req.setAttribute("errorMessage", ve.getMessage());
            showNewForm(req, resp);
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error creating workout for user={}", user.getId(), e);
            req.setAttribute("errorMessage", "Unable to save workout. Please verify all inputs.");
            showNewForm(req, resp);
        }
    }

    private void handleUpdateWorkout(HttpServletRequest req, HttpServletResponse resp, User user) throws IOException {
        try {
            Integer workoutId = ValidationUtil.parsePositiveIntOrNull(req.getParameter("id"));
            if (workoutId == null) {
                req.getSession().setAttribute("flashError", "Invalid workout identifier.");
                resp.sendRedirect(req.getContextPath() + "/workouts");
                return;
            }

            Integer categoryId = ValidationUtil.parsePositiveIntOrNull(req.getParameter("categoryId"));
            LocalDate workoutDate = ValidationUtil.parseDateOrNull(req.getParameter("workoutDate"));
            Integer duration = ValidationUtil.parsePositiveIntOrNull(req.getParameter("durationMinutes"));
            Integer calories = parseOptionalNonNegativeInt(req.getParameter("caloriesBurned"));
            WorkoutIntensity intensity = WorkoutIntensity.fromString(req.getParameter("intensity"));

            boolean updated = workoutService.updateWorkout(
                    user.getId(),
                    workoutId,
                    req.getParameter("activityName"),
                    categoryId,
                    workoutDate,
                    duration,
                    intensity,
                    calories,
                    req.getParameter("notes")
            );

            if (!updated) {
                req.getSession().setAttribute("flashError", "Workout not found or access denied.");
            } else {
                logger.info("Workout updated: id={}, user={}", workoutId, user.getId());
                req.getSession().setAttribute("flashSuccess", "Workout updated successfully.");
            }
        } catch (ValidationException ve) {
            req.getSession().setAttribute("flashError", ve.getMessage());
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error updating workout for user={}", user.getId(), e);
            req.getSession().setAttribute("flashError", "Unable to update workout record. Please check your inputs.");
        }
        resp.sendRedirect(req.getContextPath() + "/workouts");
    }

    private void handleDeleteWorkout(HttpServletRequest req, HttpServletResponse resp, User user) throws IOException {
        try {
            Integer workoutId = ValidationUtil.parsePositiveIntOrNull(req.getParameter("id"));
            boolean deleted = workoutId != null && workoutService.deleteWorkout(user.getId(), workoutId);
            if (deleted) {
                req.getSession().setAttribute("flashSuccess", "Workout deleted successfully.");
            } else {
                req.getSession().setAttribute("flashError", "Workout not found or access denied.");
            }
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error deleting workout for user={}", user.getId(), e);
            req.getSession().setAttribute("flashError", "Unable to delete workout right now.");
        }
        resp.sendRedirect(req.getContextPath() + "/workouts");
    }

    private Integer parseOptionalNonNegativeInt(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException e) {
            throw new ValidationException("Numeric value expected for calories burned.");
        }
    }

    private void transferFlashMessages(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session != null) {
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
}
