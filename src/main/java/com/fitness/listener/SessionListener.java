package com.fitness.listener;

import jakarta.servlet.annotation.WebListener;
import jakarta.servlet.http.HttpSessionEvent;
import jakarta.servlet.http.HttpSessionListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.atomic.AtomicInteger;

/**
 * Global HTTP session listener monitoring active user session counts without logging session identifiers.
 */
@WebListener
public class SessionListener implements HttpSessionListener {

    private static final Logger logger = LoggerFactory.getLogger(SessionListener.class);
    private static final AtomicInteger activeSessions = new AtomicInteger(0);

    @Override
    public void sessionCreated(HttpSessionEvent se) {
        int count = activeSessions.incrementAndGet();
        logger.debug("Session created. Active sessions: {}", count);
    }

    @Override
    public void sessionDestroyed(HttpSessionEvent se) {
        int count = activeSessions.updateAndGet(current -> Math.max(0, current - 1));
        logger.debug("Session destroyed. Active sessions: {}", count);
    }

    public static int getActiveSessionsCount() {
        return Math.max(0, activeSessions.get());
    }
}
