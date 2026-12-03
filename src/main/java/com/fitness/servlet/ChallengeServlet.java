package com.fitness.servlet;

import com.fitness.exception.DatabaseException;
import com.fitness.exception.ValidationException;
import com.fitness.model.FitnessChallenge;
import com.fitness.model.User;
import com.fitness.model.UserChallenge;
import com.fitness.service.ChallengeService;
import com.fitness.service.impl.ChallengeServiceImpl;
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
import java.util.List;

/**
 * Controller managing community challenges browsing, joining, leaving, and history via ChallengeService.
 */
@WebServlet(name = "ChallengeServlet", urlPatterns = {"/challenges", "/challenges/*"})
public class ChallengeServlet extends HttpServlet {

    private static final Logger logger = LoggerFactory.getLogger(ChallengeServlet.class);
    private final ChallengeService challengeService;

    public ChallengeServlet() {
        this(new ChallengeServiceImpl());
    }

    public ChallengeServlet(ChallengeService challengeService) {
        this.challengeService = challengeService;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        User user = (session != null) ? (User) session.getAttribute("currentUser") : null;
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }
        CsrfUtil.generateToken(session);

        String view = req.getParameter("view");
        if ("history".equalsIgnoreCase(view)) {
            showChallengeHistory(req, resp, user.getId());
            return;
        }

        int page = 1;
        int pageSize = 9;
        Integer parsedPage = ValidationUtil.parsePositiveIntOrNull(req.getParameter("page"));
        if (parsedPage != null) {
            page = parsedPage;
        }

        int totalCount = challengeService.countChallenges();
        int totalPages = (int) Math.ceil((double) totalCount / pageSize);
        if (totalPages > 0 && page > totalPages) {
            page = totalPages;
        }
        int offset = (page - 1) * pageSize;

        List<FitnessChallenge> challenges = challengeService.listChallengesForMember(user.getId(), offset, pageSize);
        req.setAttribute("challenges", challenges);
        req.setAttribute("totalCount", totalCount);
        req.setAttribute("currentPage", page);
        req.setAttribute("totalPages", totalPages);
        req.setAttribute("activeNav", "challenges");
        req.setAttribute("pageTitle", "Challenges - PulseFit");
        req.setAttribute("pageHeading", "Community Fitness Challenges");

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

        req.getRequestDispatcher("/WEB-INF/views/challenge/browse.jsp").forward(req, resp);
    }

    private void showChallengeHistory(HttpServletRequest req, HttpServletResponse resp, int userId) throws ServletException, IOException {
        List<UserChallenge> history = challengeService.getMemberChallengeHistory(userId);
        req.setAttribute("history", history);
        req.setAttribute("activeNav", "challenges");
        req.setAttribute("pageTitle", "Challenge History - PulseFit");
        req.setAttribute("pageHeading", "My Challenge Participation History");
        req.getRequestDispatcher("/WEB-INF/views/challenge/history.jsp").forward(req, resp);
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
            resp.sendRedirect(req.getContextPath() + "/challenges");
            return;
        }

        String action = req.getParameter("action");
        Integer challengeId = ValidationUtil.parsePositiveIntOrNull(req.getParameter("challengeId"));
        if (challengeId == null) {
            session.setAttribute("flashError", "Invalid challenge selected.");
            resp.sendRedirect(req.getContextPath() + "/challenges");
            return;
        }

        try {
            if ("join".equalsIgnoreCase(action)) {
                boolean joined = challengeService.joinChallenge(user.getId(), challengeId);
                if (joined) {
                    logger.info("User {} joined challenge {}", user.getId(), challengeId);
                    session.setAttribute("flashSuccess", "Enrolled in challenge. Logged workouts will now update your progress.");
                } else {
                    session.setAttribute("flashError", "You are already enrolled in or have completed this challenge.");
                }
            } else if ("leave".equalsIgnoreCase(action)) {
                boolean left = challengeService.leaveChallenge(user.getId(), challengeId);
                if (left) {
                    logger.info("User {} left challenge {}", user.getId(), challengeId);
                    session.setAttribute("flashSuccess", "You have left the challenge.");
                } else {
                    session.setAttribute("flashError", "Challenge enrollment not found.");
                }
            }
        } catch (ValidationException ve) {
            session.setAttribute("flashError", ve.getMessage());
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error updating challenge participation user={} challenge={}", user.getId(), challengeId, e);
            session.setAttribute("flashError", "Unable to update challenge participation.");
        }

        resp.sendRedirect(req.getContextPath() + "/challenges");
    }
}
