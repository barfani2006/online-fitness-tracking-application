package com.fitness.servlet.admin;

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
import java.util.Optional;

/**
 * Controller for Administrator Fitness Content Moderation with validation, pagination, and audit logging.
 */
@WebServlet(name = "AdminContentServlet", urlPatterns = {"/admin/content", "/admin/content/*"})
public class AdminContentServlet extends HttpServlet {

    private static final Logger logger = LoggerFactory.getLogger(AdminContentServlet.class);
    private final ContentDAO contentDAO;

    public AdminContentServlet() {
        this(new ContentDAOImpl());
    }

    public AdminContentServlet(ContentDAO contentDAO) {
        this.contentDAO = contentDAO;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String action = req.getParameter("action");
        if ("new".equalsIgnoreCase(action)) {
            showNewForm(req, resp);
        } else if ("edit".equalsIgnoreCase(action)) {
            showEditForm(req, resp);
        } else {
            listContent(req, resp);
        }
    }

    private void listContent(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        String statusStr = req.getParameter("status");
        ContentStatus filterStatus = (statusStr != null && !statusStr.isEmpty() && !"ALL".equalsIgnoreCase(statusStr))
                ? ContentStatus.fromString(statusStr)
                : null;

        int page = 1;
        int pageSize = 10;
        Integer parsedPage = ValidationUtil.parsePositiveIntOrNull(req.getParameter("page"));
        if (parsedPage != null) {
            page = parsedPage;
        }

        int totalCount = contentDAO.countByStatus(filterStatus);
        int totalPages = (int) Math.ceil((double) totalCount / pageSize);
        if (totalPages > 0 && page > totalPages) {
            page = totalPages;
        }
        int offset = (page - 1) * pageSize;
        List<FitnessContent> contentList = contentDAO.findPaged(filterStatus, offset, pageSize);

        req.setAttribute("contentList", contentList);
        req.setAttribute("selectedStatus", filterStatus != null ? filterStatus.name() : "ALL");
        req.setAttribute("totalCount", totalCount);
        req.setAttribute("allCount", contentDAO.countByStatus(null));
        req.setAttribute("currentPage", page);
        req.setAttribute("totalPages", totalPages);
        req.setAttribute("pendingCount", contentDAO.countPendingContent());
        req.setAttribute("approvedCount", contentDAO.countApprovedContent());
        req.setAttribute("categories", ContentCategory.values());
        req.setAttribute("activeNav", "admin-content");
        req.setAttribute("pageTitle", "Content Moderation - Admin Console");
        req.setAttribute("pageHeading", "Fitness Content Review & Moderation");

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

        req.getRequestDispatcher("/WEB-INF/views/admin/content/manage.jsp").forward(req, resp);
    }

    private void showNewForm(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        req.setAttribute("categories", ContentCategory.values());
        req.setAttribute("activeNav", "admin-content");
        req.setAttribute("pageTitle", "Create Article - Admin Console");
        req.setAttribute("pageHeading", "Publish Educational Fitness Guide");
        CsrfUtil.generateToken(req.getSession(true));
        req.getRequestDispatcher("/WEB-INF/views/admin/content/form.jsp").forward(req, resp);
    }

    private void showEditForm(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        Integer id = ValidationUtil.parsePositiveIntOrNull(req.getParameter("id"));
        if (id == null) {
            resp.sendRedirect(req.getContextPath() + "/admin/content");
            return;
        }

        Optional<FitnessContent> opt = contentDAO.findById(id);
        if (opt.isEmpty()) {
            req.getSession().setAttribute("flashError", "Content record not found.");
            resp.sendRedirect(req.getContextPath() + "/admin/content");
            return;
        }

        req.setAttribute("article", opt.get());
        req.setAttribute("categories", ContentCategory.values());
        req.setAttribute("isEdit", true);
        req.setAttribute("activeNav", "admin-content");
        req.setAttribute("pageTitle", "Edit Content - Admin Console");
        req.setAttribute("pageHeading", "Modify Educational Guide");
        CsrfUtil.generateToken(req.getSession(true));
        req.getRequestDispatcher("/WEB-INF/views/admin/content/form.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        if (!CsrfUtil.isValidToken(req)) {
            if (session != null) {
                session.setAttribute("flashError", "Security validation failed. Please refresh and try again.");
            }
            resp.sendRedirect(req.getContextPath() + "/admin/content");
            return;
        }

        String action = req.getParameter("action");
        if ("approve".equalsIgnoreCase(action)) {
            handleApprove(req, resp);
        } else if ("reject".equalsIgnoreCase(action)) {
            handleReject(req, resp);
        } else if ("create".equalsIgnoreCase(action)) {
            handleCreate(req, resp);
        } else if ("update".equalsIgnoreCase(action)) {
            handleUpdate(req, resp);
        } else if ("delete".equalsIgnoreCase(action)) {
            handleDelete(req, resp);
        } else {
            resp.sendRedirect(req.getContextPath() + "/admin/content");
        }
    }

    private void handleApprove(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Integer id = ValidationUtil.parsePositiveIntOrNull(req.getParameter("id"));
            if (id != null && contentDAO.updateStatus(id, ContentStatus.APPROVED, null)) {
                logger.info("Admin approved fitness content id={}", id);
                User admin = (User) req.getSession().getAttribute("currentUser");
                AsyncAuditLogger.getInstance().log(admin != null ? admin.getId() : null,
                        "CONTENT_APPROVED", "FitnessContent", id, "Approved guide #" + id, req.getRemoteAddr());
                req.getSession().setAttribute("flashSuccess", "Content approved and published.");
            } else {
                req.getSession().setAttribute("flashError", "Content record not found.");
            }
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error approving content", e);
            req.getSession().setAttribute("flashError", "Failed to approve content.");
        }
        resp.sendRedirect(req.getContextPath() + "/admin/content");
    }

    private void handleReject(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Integer id = ValidationUtil.parsePositiveIntOrNull(req.getParameter("id"));
            String reason = req.getParameter("rejectionReason");
            if (reason == null || reason.trim().isEmpty()) {
                reason = "Content does not meet editorial or safety guidelines.";
            } else if (reason.trim().length() > 250) {
                reason = reason.trim().substring(0, 250);
            } else {
                reason = reason.trim();
            }

            if (id != null && contentDAO.updateStatus(id, ContentStatus.REJECTED, reason)) {
                logger.info("Admin rejected fitness content id={}", id);
                User admin = (User) req.getSession().getAttribute("currentUser");
                AsyncAuditLogger.getInstance().log(admin != null ? admin.getId() : null,
                        "CONTENT_REJECTED", "FitnessContent", id, "Rejected guide #" + id, req.getRemoteAddr());
                req.getSession().setAttribute("flashSuccess", "Content rejected with review note.");
            } else {
                req.getSession().setAttribute("flashError", "Content record not found.");
            }
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error rejecting content", e);
            req.getSession().setAttribute("flashError", "Failed to reject content.");
        }
        resp.sendRedirect(req.getContextPath() + "/admin/content");
    }

    private void handleCreate(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            User admin = (User) req.getSession().getAttribute("currentUser");
            String title = req.getParameter("title");
            String categoryStr = req.getParameter("category");
            String content = req.getParameter("content");

            ValidationUtil.validateContent(title, content);

            FitnessContent fc = new FitnessContent();
            fc.setTitle(title.trim());
            fc.setContent(content.trim());
            fc.setCategory(ContentCategory.fromString(categoryStr));
            fc.setAuthorId(admin.getId());
            fc.setStatus(ContentStatus.APPROVED);

            contentDAO.save(fc);
            logger.info("Admin published guide id={}", fc.getId());
            AsyncAuditLogger.getInstance().log(admin.getId(),
                    "CONTENT_CREATED", "FitnessContent", fc.getId(), "Admin published guide #" + fc.getId(), req.getRemoteAddr());
            req.getSession().setAttribute("flashSuccess", "Article published successfully.");
        } catch (ValidationException ve) {
            req.getSession().setAttribute("flashError", ve.getMessage());
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error creating content", e);
            req.getSession().setAttribute("flashError", "Failed to publish article.");
        }
        resp.sendRedirect(req.getContextPath() + "/admin/content");
    }

    private void handleUpdate(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Integer id = ValidationUtil.parsePositiveIntOrNull(req.getParameter("id"));
            if (id == null) {
                req.getSession().setAttribute("flashError", "Invalid content identifier.");
                resp.sendRedirect(req.getContextPath() + "/admin/content");
                return;
            }
            Optional<FitnessContent> opt = contentDAO.findById(id);
            if (opt.isPresent()) {
                String title = req.getParameter("title");
                String content = req.getParameter("content");
                ValidationUtil.validateContent(title, content);

                FitnessContent fc = opt.get();
                fc.setTitle(title.trim());
                fc.setContent(content.trim());
                fc.setCategory(ContentCategory.fromString(req.getParameter("category")));
                contentDAO.update(fc);
                logger.info("Admin updated content id={}", id);
                User admin = (User) req.getSession().getAttribute("currentUser");
                AsyncAuditLogger.getInstance().log(admin != null ? admin.getId() : null,
                        "CONTENT_UPDATED", "FitnessContent", id, "Updated guide #" + id, req.getRemoteAddr());
                req.getSession().setAttribute("flashSuccess", "Article updated successfully.");
            } else {
                req.getSession().setAttribute("flashError", "Article not found.");
            }
        } catch (ValidationException ve) {
            req.getSession().setAttribute("flashError", ve.getMessage());
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error updating content", e);
            req.getSession().setAttribute("flashError", "Failed to update article.");
        }
        resp.sendRedirect(req.getContextPath() + "/admin/content");
    }

    private void handleDelete(HttpServletRequest req, HttpServletResponse resp) throws IOException {
        try {
            Integer id = ValidationUtil.parsePositiveIntOrNull(req.getParameter("id"));
            if (id != null && contentDAO.deleteById(id)) {
                logger.info("Admin deleted content id={}", id);
                User admin = (User) req.getSession().getAttribute("currentUser");
                AsyncAuditLogger.getInstance().log(admin != null ? admin.getId() : null,
                        "CONTENT_DELETED", "FitnessContent", id, "Deleted guide #" + id, req.getRemoteAddr());
                req.getSession().setAttribute("flashSuccess", "Content removed successfully.");
            } else {
                req.getSession().setAttribute("flashError", "Content record not found.");
            }
        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error deleting content", e);
            req.getSession().setAttribute("flashError", "Failed to delete content.");
        }
        resp.sendRedirect(req.getContextPath() + "/admin/content");
    }
}
