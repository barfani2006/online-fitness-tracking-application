package com.fitness.servlet.admin;

import com.fitness.dao.AuditLogDAO;
import com.fitness.dao.impl.AuditLogDAOImpl;
import com.fitness.exception.DatabaseException;
import com.fitness.model.AuditLog;
import com.fitness.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.util.List;

/**
 * Controller for Administrator System Activity and paginated Audit Monitoring.
 */
@WebServlet(name = "AdminActivityServlet", urlPatterns = {"/admin/activity"})
public class AdminActivityServlet extends HttpServlet {

    private static final Logger logger = LoggerFactory.getLogger(AdminActivityServlet.class);
    private final AuditLogDAO auditLogDAO;

    public AdminActivityServlet() {
        this(new AuditLogDAOImpl());
    }

    public AdminActivityServlet(AuditLogDAO auditLogDAO) {
        this.auditLogDAO = auditLogDAO;
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp) throws ServletException, IOException {
        try {
            String actionFilter = req.getParameter("action");
            int page = 1;
            int pageSize = 25;
            Integer parsedPage = ValidationUtil.parsePositiveIntOrNull(req.getParameter("page"));
            if (parsedPage != null) {
                page = parsedPage;
            }

            int filteredCount = auditLogDAO.countLogs(actionFilter);
            int totalPages = (int) Math.ceil((double) filteredCount / pageSize);
            if (totalPages > 0 && page > totalPages) {
                page = totalPages;
            }
            int offset = (page - 1) * pageSize;

            List<AuditLog> logs = auditLogDAO.findPaged(actionFilter, offset, pageSize);
            int totalLogs = auditLogDAO.countTotalLogs();

            req.setAttribute("logs", logs);
            req.setAttribute("totalCount", totalLogs);
            req.setAttribute("filteredCount", filteredCount);
            req.setAttribute("currentPage", page);
            req.setAttribute("totalPages", totalPages);
            req.setAttribute("selectedAction", actionFilter);
            req.setAttribute("activeNav", "admin-activity");
            req.setAttribute("pageTitle", "Activity Audit Logs - Admin Console");
            req.setAttribute("pageHeading", "Administrative & Security Audit Logs");

            req.getRequestDispatcher("/WEB-INF/views/admin/activity.jsp").forward(req, resp);

        } catch (DatabaseException de) {
            throw de;
        } catch (Exception e) {
            logger.error("Error loading activity audit logs", e);
            req.setAttribute("errorMessage", "Unable to retrieve activity logs right now.");
            req.getRequestDispatcher("/WEB-INF/views/error/500.jsp").forward(req, resp);
        }
    }
}
