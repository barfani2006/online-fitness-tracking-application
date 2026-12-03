package com.fitness.util;

import com.fitness.dao.AuditLogDAO;
import com.fitness.dao.impl.AuditLogDAOImpl;
import com.fitness.model.AuditLog;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Bounded Asynchronous Audit Logger with graceful shutdown batch flushing.
 * Never exposes passwords, session identifiers, or raw tokens in audit entries.
 */
public class AsyncAuditLogger {

    private static final Logger logger = LoggerFactory.getLogger(AsyncAuditLogger.class);
    private static final int QUEUE_CAPACITY = 2000;
    private static final long SHUTDOWN_WAIT_MS = 5000L;

    private static volatile AsyncAuditLogger instance;

    private final BlockingQueue<AuditLog> queue;
    private final AuditLogDAO auditLogDAO;
    private final Thread workerThread;
    private final AtomicBoolean running;
    private final AtomicLong droppedCount;

    private AsyncAuditLogger() {
        this(new AuditLogDAOImpl());
    }

    public AsyncAuditLogger(AuditLogDAO auditLogDAO) {
        this.auditLogDAO = auditLogDAO;
        this.queue = new LinkedBlockingQueue<>(QUEUE_CAPACITY);
        this.running = new AtomicBoolean(true);
        this.droppedCount = new AtomicLong(0);

        this.workerThread = new Thread(this::processQueue, "PulseFit-AuditLogger-Worker");
        this.workerThread.setDaemon(true);
        this.workerThread.start();
        logger.info("AsyncAuditLogger worker thread started (queueCapacity={}).", QUEUE_CAPACITY);
    }

    public static AsyncAuditLogger getInstance() {
        if (instance == null) {
            synchronized (AsyncAuditLogger.class) {
                if (instance == null) {
                    instance = new AsyncAuditLogger();
                }
            }
        }
        return instance;
    }

    public boolean log(Integer userId, String action, String entityType, Integer entityId, String details, String ipAddress) {
        AuditLog log = new AuditLog();
        log.setUserId(userId);
        log.setAction(action);
        log.setEntityType(entityType);
        log.setEntityId(entityId);
        log.setDetails(details);
        log.setIpAddress(ipAddress);
        return log(log);
    }

    public boolean log(AuditLog log) {
        if (log == null) {
            return false;
        }
        if (!running.get()) {
            long dropped = droppedCount.incrementAndGet();
            logger.warn("AsyncAuditLogger is stopped; audit event not queued (action={}, droppedTotal={}).",
                    log.getAction(), dropped);
            return false;
        }

        boolean enqueued = queue.offer(log);
        if (!enqueued) {
            long dropped = droppedCount.incrementAndGet();
            logger.warn("Audit log queue saturated ({} capacity); dropped action={} (droppedTotal={}).",
                    QUEUE_CAPACITY, log.getAction(), dropped);
        }
        return enqueued;
    }

    public long getDroppedCount() {
        return droppedCount.get();
    }

    public int getQueuedCount() {
        return queue.size();
    }

    private void processQueue() {
        while (running.get() || !queue.isEmpty()) {
            try {
                AuditLog first = queue.poll(300, TimeUnit.MILLISECONDS);
                if (first != null) {
                    List<AuditLog> batch = new ArrayList<>();
                    batch.add(first);
                    queue.drainTo(batch, 49);
                    persistBatchSafely(batch);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Throwable t) {
                logger.error("Unexpected error in AsyncAuditLogger worker loop: {}", t.getMessage(), t);
            }
        }
        logger.info("AsyncAuditLogger worker loop exited.");
    }

    private void persistBatchSafely(List<AuditLog> batch) {
        if (batch.isEmpty()) {
            return;
        }
        try {
            if (batch.size() == 1) {
                auditLogDAO.save(batch.get(0));
            } else {
                auditLogDAO.saveBatch(batch);
            }
        } catch (Exception e) {
            logger.error("Failed to persist {} queued audit event(s): {}", batch.size(), e.getMessage());
        }
    }

    /**
     * Stops accepting new events, waits boundedly for worker drain, and synchronously flushes any remaining items.
     */
    public void shutdown() {
        if (!running.compareAndSet(true, false)) {
            return;
        }
        logger.info("Shutting down AsyncAuditLogger (pending={})...", queue.size());
        try {
            workerThread.join(SHUTDOWN_WAIT_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        if (workerThread.isAlive()) {
            workerThread.interrupt();
        }

        List<AuditLog> remaining = new ArrayList<>();
        queue.drainTo(remaining);
        if (!remaining.isEmpty()) {
            logger.info("Synchronously flushing {} remaining audit log(s) during shutdown.", remaining.size());
            persistBatchSafely(remaining);
        }
    }
}
