package com.fitness.servlet;

import com.fitness.dao.ContentDAO;
import com.fitness.dao.impl.ContentDAOImpl;
import com.fitness.exception.DatabaseException;
import com.fitness.exception.ValidationException;
import com.fitness.model.ContentCategory;
import com.fitness.model.ContentStatus;
import com.fitness.model.FitnessContent;
import com.fitness.model.User;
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
import java.util.List;

/**
 * Controller allowing authenticated members to submit educational fitness articles
 * into the moderation queue and inspect their submission statuses.
 */
@WebServlet(name = "ContentSubmissionServlet", urlPatterns = {"/content/submit"})
public class ContentSubmissionServlet extends HttpServlet {

    private static final Logger logger = LoggerFactory.getLogger(ContentSubmissionServlet.class);
    private final ContentDAO contentDAO;

    public ContentSubmissionServlet() {
        this(new ContentDAOImpl());
    }

    public ContentSubmissionServlet(ContentDAO contentDAO) {
        this.contentDAO = contentDAO;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        User user = (session != null) ? (User) session.getAttribute("currentUser") : null;
        if (user == null) {
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        List<FitnessContent> submissions = contentDAO.findByAuthorId(user.getId());
        req.setAttribute("submissions", submissions);
        req.setAttribute("categories", ContentCategory.values());
        req.setAttribute("activeNav", "recommendations");
        req.setAttribute("pageTitle", "Submit Guide - PulseFit");
        req.setAttribute("pageHeading", "Submit Community Fitness Guide");

        CsrfUtil.generateToken(session);
        transferFlashMessages(session, req);
        req.getRequestDispatcher("/WEB-INF/views/user/submit_content.jsp").forward(req, resp);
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
            resp.sendRedirect(req.getContextPath() + "/content/submit");
            return;
        }

        String title = req.getParameter("title");
        String categoryStr = req.getParameter("category");
        String body = req.getParameter("content");

        try {
            ValidationUtil.validateContent(title, body);

            FitnessContent fc = new FitnessContent();
            fc.setTitle(title.trim());
            fc.setCategory(ContentCategory.fromString(categoryStr));
            fc.setContent(body.trim());
            fc.setAuthorId(user.getId());
            fc.setStatus(ContentStatus.PENDING);

            contentDAO.save(fc);
            logger.info("Member {} submitted guide id={} for review", user.getId(), fc.getId());
            AsyncAuditLogger.getInstance().log(user.getId(), "CONTENT_SUBMITTED", "FitnessContent", fc.getId(),
                    "Member submitted article for moderation", req.getRemoteAddr());

            session.setAttribute("flashSuccess", "Your guide has been submitted to the moderation queue.");
            resp.sendRedirect(req.getContextPath() + "/content/submit");

        } catch (ValidationException ve) {
            req.setAttribute("errorMessage", ve.getMessage());
            req.setAttribute("formTitle", title);
            req.setAttribute("formCategory", categoryStr);
            req.setAttribute("formContent", body);
            req.setAttribute("submissions", contentDAO.findByAuthorId(user.getId()));
            req.setAttribute("categories", ContentCategory.values());
            req.setAttribute("activeNav", "recommendations");
            req.setAttribute("pageTitle", "Submit Guide - PulseFit");
            req.setAttribute("pageHeading", "Submit Community Fitness Guide");
            req.getRequestDispatcher("/WEB-INF/views/user/submit_content.jsp").forward(req, resp);
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error submitting member guide user={}", user.getId(), e);
            session.setAttribute("flashError", "Unable to submit guide right now.");
            resp.sendRedirect(req.getContextPath() + "/content/submit");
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
