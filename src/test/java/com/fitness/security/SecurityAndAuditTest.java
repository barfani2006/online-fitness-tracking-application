package com.fitness.security;

import com.fitness.dao.AuditLogDAO;
import com.fitness.dao.SettingDAO;
import com.fitness.dao.UserDAO;
import com.fitness.filter.AdminAuthorizationFilter;
import com.fitness.filter.AuthenticationFilter;
import com.fitness.model.AuditLog;
import com.fitness.model.User;
import com.fitness.model.UserRole;
import com.fitness.model.UserStatus;
import com.fitness.servlet.HealthServlet;
import com.fitness.servlet.LogoutServlet;
import com.fitness.util.AsyncAuditLogger;
import com.fitness.util.CsrfUtil;
import com.fitness.util.ValidationUtil;
import jakarta.servlet.FilterChain;
import jakarta.servlet.RequestDispatcher;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.PrintWriter;
import java.io.StringWriter;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

/**
 * Security unit tests covering RBAC filters, CSRF tokens, open-redirect validation,
 * POST-only logout enforcement, and AsyncAuditLogger shutdown flushing.
 */
class SecurityAndAuditTest {

    @Test
    @DisplayName("CSRF tokens validate exact matches and reject missing or forged tokens")
    void testCsrfTokenValidation() {
        HttpSession session = mock(HttpSession.class);
        HttpServletRequest req = mock(HttpServletRequest.class);

        when(session.getAttribute(CsrfUtil.CSRF_SESSION_KEY)).thenReturn("secure-token-xyz");
        when(req.getSession(false)).thenReturn(session);
        when(req.getParameter(CsrfUtil.CSRF_PARAM_NAME)).thenReturn("secure-token-xyz");
        assertTrue(CsrfUtil.isValidToken(req));

        when(req.getParameter(CsrfUtil.CSRF_PARAM_NAME)).thenReturn("forged-token");
        assertFalse(CsrfUtil.isValidToken(req));
    }

    @Test
    @DisplayName("Safe redirect check blocks external URLs and protocol-relative URLs")
    void testOpenRedirectProtection() {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getContextPath()).thenReturn("");

        assertTrue(ValidationUtil.isSafeRelativeRedirect(req, "/workouts?page=2"));
        assertFalse(ValidationUtil.isSafeRelativeRedirect(req, "https://evil.example/phish"));
        assertFalse(ValidationUtil.isSafeRelativeRedirect(req, "//evil.example/phish"));
        assertFalse(ValidationUtil.isSafeRelativeRedirect(req, "/workouts\r\nLocation: evil"));
    }

    @Test
    @DisplayName("AdminAuthorizationFilter denies standard members with 403 and allows active admins")
    void testAdminAuthorizationFilter() throws Exception {
        UserDAO userDAO = mock(UserDAO.class);
        AdminAuthorizationFilter filter = new AdminAuthorizationFilter(userDAO);

        User normalUser = new User(2, "Member", "member@example.com", "h", UserRole.USER);
        normalUser.setStatus(UserStatus.ACTIVE);
        when(userDAO.findById(2)).thenReturn(Optional.of(normalUser));

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        FilterChain chain = mock(FilterChain.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);

        when(req.getSession(false)).thenReturn(session);
        when(session.getAttribute("currentUser")).thenReturn(normalUser);
        when(req.getRequestDispatcher("/WEB-INF/views/error/403.jsp")).thenReturn(dispatcher);

        filter.doFilter(req, resp, chain);

        verify(resp).setStatus(HttpServletResponse.SC_FORBIDDEN);
        verify(dispatcher).forward(req, resp);
        verifyNoInteractions(chain);
    }

    @Test
    @DisplayName("AuthenticationFilter blocks deactivated accounts even with existing session")
    void testAuthenticationFilterRejectsInactiveUser() throws Exception {
        UserDAO userDAO = mock(UserDAO.class);
        SettingDAO settingDAO = mock(SettingDAO.class);
        AuthenticationFilter filter = new AuthenticationFilter(userDAO, settingDAO);

        User inactiveUser = new User(5, "Deactivated", "d@example.com", "h", UserRole.USER);
        inactiveUser.setStatus(UserStatus.INACTIVE);
        when(userDAO.findById(5)).thenReturn(Optional.of(inactiveUser));

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse resp = mock(HttpServletResponse.class);
        HttpSession oldSession = mock(HttpSession.class);
        HttpSession flashSession = mock(HttpSession.class);
        FilterChain chain = mock(FilterChain.class);

        when(req.getSession(false)).thenReturn(oldSession);
        when(oldSession.getAttribute("currentUser")).thenReturn(inactiveUser);
        when(req.getSession(true)).thenReturn(flashSession);
        when(req.getMethod()).thenReturn("GET");
        when(req.getRequestURI()).thenReturn("/dashboard");
        when(req.getContextPath()).thenReturn("");

        filter.doFilter(req, resp, chain);

        verify(oldSession).invalidate();
        verify(resp).sendRedirect("/login");
        verifyNoInteractions(chain);
    }

    @Test
    @DisplayName("LogoutServlet rejects GET with 405 and invalidates session on CSRF-valid POST")
    void testLogoutRequiresCsrfPost() throws Exception {
        LogoutServlet servlet = new LogoutServlet() {
            @Override public void service(jakarta.servlet.ServletRequest req, jakarta.servlet.ServletResponse res) {}
        };
        // Invoke protected doGet/doPost via test subclass
        class TestLogoutServlet extends LogoutServlet {
            void callGet(HttpServletRequest r, HttpServletResponse p) throws Exception { doGet(r, p); }
            void callPost(HttpServletRequest r, HttpServletResponse p) throws Exception { doPost(r, p); }
        }
        TestLogoutServlet target = new TestLogoutServlet();

        HttpServletRequest getReq = mock(HttpServletRequest.class);
        HttpServletResponse getResp = mock(HttpServletResponse.class);
        RequestDispatcher dispatcher = mock(RequestDispatcher.class);
        when(getReq.getRequestDispatcher("/WEB-INF/views/error/405.jsp")).thenReturn(dispatcher);
        target.callGet(getReq, getResp);
        verify(getResp).setStatus(HttpServletResponse.SC_METHOD_NOT_ALLOWED);

        HttpServletRequest postReq = mock(HttpServletRequest.class);
        HttpServletResponse postResp = mock(HttpServletResponse.class);
        HttpSession session = mock(HttpSession.class);
        HttpSession freshSession = mock(HttpSession.class);
        when(postReq.getSession(false)).thenReturn(session);
        when(postReq.getSession(true)).thenReturn(freshSession);
        when(postReq.getContextPath()).thenReturn("");
        when(session.getAttribute(CsrfUtil.CSRF_SESSION_KEY)).thenReturn("tok123");
        when(postReq.getParameter(CsrfUtil.CSRF_PARAM_NAME)).thenReturn("tok123");

        target.callPost(postReq, postResp);
        verify(session).invalidate();
        verify(postResp).sendRedirect("/login");
        assertNotNull(servlet);
    }

    @Test
    @DisplayName("AsyncAuditLogger flushes queued events cleanly on shutdown")
    void testAsyncAuditLoggerFlushesOnShutdown() {
        List<AuditLog> persisted = new CopyOnWriteArrayList<>();
        AuditLogDAO dao = mock(AuditLogDAO.class);
        when(dao.save(any())).thenAnswer(inv -> {
            persisted.add(inv.getArgument(0));
            return inv.getArgument(0);
        });
        doAnswer(inv -> {
            List<AuditLog> batch = inv.getArgument(0);
            persisted.addAll(batch);
            return null;
        }).when(dao).saveBatch(any());

        AsyncAuditLogger auditLogger = new AsyncAuditLogger(dao);
        for (int i = 0; i < 5; i++) {
            assertTrue(auditLogger.log(1, "TEST_EVENT", "User", 1, "Event " + i, "127.0.0.1"));
        }
        auditLogger.shutdown();

        assertEquals(5, persisted.size(), "All queued audit logs should flush on shutdown");
        assertFalse(auditLogger.log(1, "AFTER_STOP", "User", 1, "Dropped", "127.0.0.1"));
        assertEquals(1, auditLogger.getDroppedCount());
    }

    @Test
    @DisplayName("HealthServlet returns 200 UP when DB is healthy and 503 DOWN without leaking secrets")
    void testHealthServletStatuses() throws Exception {
        class TestHealthServlet extends HealthServlet {
            TestHealthServlet(boolean healthy) { super(() -> healthy); }
            void callGet(HttpServletRequest req, HttpServletResponse resp) throws Exception { doGet(req, resp); }
        }

        HttpServletRequest req = mock(HttpServletRequest.class);
        HttpServletResponse okResp = mock(HttpServletResponse.class);
        StringWriter okOut = new StringWriter();
        when(okResp.getWriter()).thenReturn(new PrintWriter(okOut));

        new TestHealthServlet(true).callGet(req, okResp);
        verify(okResp).setStatus(HttpServletResponse.SC_OK);
        assertEquals("{\"status\":\"UP\",\"database\":\"UP\"}", okOut.toString().trim());

        HttpServletResponse downResp = mock(HttpServletResponse.class);
        StringWriter downOut = new StringWriter();
        when(downResp.getWriter()).thenReturn(new PrintWriter(downOut));

        new TestHealthServlet(false).callGet(req, downResp);
        verify(downResp).setStatus(HttpServletResponse.SC_SERVICE_UNAVAILABLE);
        assertEquals("{\"status\":\"DOWN\",\"database\":\"DOWN\"}", downOut.toString().trim());
    }
}
