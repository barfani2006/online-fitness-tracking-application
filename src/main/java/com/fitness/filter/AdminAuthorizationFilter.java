package com.fitness.filter;

import com.fitness.dao.UserDAO;
import com.fitness.dao.impl.UserDAOImpl;
import com.fitness.model.User;
import com.fitness.util.CsrfUtil;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;

import java.io.IOException;
import java.util.Optional;

/**
 * Filter enforcing strict Role-Based Access Control (RBAC) against live database state
 * on all administrative endpoints.
 */
@WebFilter(filterName = "AdminAuthorizationFilter", urlPatterns = {"/admin/*"})
public class AdminAuthorizationFilter implements Filter {

    private final UserDAO userDAO;

    public AdminAuthorizationFilter() {
        this(new UserDAOImpl());
    }

    public AdminAuthorizationFilter(UserDAO userDAO) {
        this.userDAO = userDAO;
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse resp = (HttpServletResponse) response;

        HttpSession session = req.getSession(false);
        User sessionUser = (session != null) ? (User) session.getAttribute("currentUser") : null;

        if (sessionUser == null || sessionUser.getId() == null) {
            HttpSession newSession = req.getSession(true);
            newSession.setAttribute("flashError", "Administrative privileges required. Please sign in.");
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        Optional<User> freshUserOpt = userDAO.findById(sessionUser.getId());
        if (freshUserOpt.isEmpty() || !freshUserOpt.get().isActive()) {
            session.invalidate();
            HttpSession newSession = req.getSession(true);
            newSession.setAttribute("flashError", "Your account is inactive. Please sign in again.");
            resp.sendRedirect(req.getContextPath() + "/login");
            return;
        }

        User freshUser = freshUserOpt.get();
        session.setAttribute("currentUser", freshUser);

        if (!freshUser.isAdmin()) {
            resp.setStatus(HttpServletResponse.SC_FORBIDDEN);
            req.setAttribute("errorMessage", "Access Denied: You do not have administrative permission to access this resource.");
            req.getRequestDispatcher("/WEB-INF/views/error/403.jsp").forward(req, resp);
            return;
        }

        CsrfUtil.generateToken(session);
        resp.setHeader("Cache-Control", "no-cache, no-store, must-revalidate");
        resp.setHeader("Pragma", "no-cache");
        resp.setDateHeader("Expires", 0);

        chain.doFilter(request, response);
    }
}
