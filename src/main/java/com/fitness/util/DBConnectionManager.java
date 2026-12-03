package com.fitness.util;

import com.fitness.exception.DatabaseException;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Properties;
import java.util.function.Function;

/**
 * Thread-safe JDBC Connection Manager backed by HikariCP.
 * Resolves configuration from environment variables, system properties, db.local.properties,
 * and db.properties in order of precedence.
 *
 * Production safety:
 * When APP_ENV=production (or DB_ALLOW_H2_FALLBACK=false), in-memory H2 fallback is strictly
 * disabled and connection failures throw a DatabaseException immediately.
 */
public class DBConnectionManager implements ConnectionProvider {

    private static final Logger logger = LoggerFactory.getLogger(DBConnectionManager.class);
    private static volatile DBConnectionManager instance;

    private final Function<String, String> envLookup;
    private HikariDataSource dataSource;
    private volatile boolean usingH2Fallback;
    private volatile boolean databaseAvailable;
    private volatile String lastStartupError;
    private volatile String appEnvironment = "development";

    private DBConnectionManager() {
        this(DBConnectionManager::defaultEnvLookup);
    }

    /**
     * Package-accessible constructor for isolated configuration/failure-mode testing.
     */
    public DBConnectionManager(Function<String, String> envLookup) {
        this.envLookup = envLookup != null ? envLookup : DBConnectionManager::defaultEnvLookup;
        initDataSource();
    }

    public static DBConnectionManager getInstance() {
        if (instance == null) {
            synchronized (DBConnectionManager.class) {
                if (instance == null) {
                    instance = new DBConnectionManager();
                }
            }
        }
        return instance;
    }

    private static String defaultEnvLookup(String key) {
        String val = System.getenv(key);
        if (val != null && !val.trim().isEmpty()) {
            return val.trim();
        }
        val = System.getProperty(key);
        if (val != null && !val.trim().isEmpty()) {
            return val.trim();
        }
        return null;
    }

    private String getEnvOrProp(String envKey, String fallback) {
        String val = envLookup.apply(envKey);
        return (val != null && !val.isEmpty()) ? val : fallback;
    }

    public boolean isProductionMode() {
        return "production".equalsIgnoreCase(appEnvironment);
    }

    public boolean isDevelopmentMode() {
        return "development".equalsIgnoreCase(appEnvironment) || "test".equalsIgnoreCase(appEnvironment);
    }

    public boolean isUsingH2Fallback() {
        return usingH2Fallback;
    }

    public boolean isDatabaseAvailable() {
        return databaseAvailable && dataSource != null && !dataSource.isClosed();
    }

    public String getAppEnvironment() {
        return appEnvironment;
    }

    public String getLastStartupError() {
        return lastStartupError;
    }

    /**
     * Performs a live JDBC validity check against the pool with a short timeout.
     */
    public boolean isHealthy() {
        if (!isDatabaseAvailable()) {
            return false;
        }
        try (Connection conn = dataSource.getConnection()) {
            return conn != null && conn.isValid(2);
        } catch (SQLException e) {
            logger.warn("Database health check failed: {}", e.getMessage());
            return false;
        }
    }

    private Properties loadProperties() {
        Properties props = new Properties();
        try (InputStream in = getClass().getClassLoader().getResourceAsStream("db.properties")) {
            if (in != null) {
                props.load(in);
            }
        } catch (Exception e) {
            logger.warn("Could not load db.properties, relying on defaults and environment variables.");
        }
        // Optional developer-local overrides (gitignored)
        try (InputStream localIn = getClass().getClassLoader().getResourceAsStream("db.local.properties")) {
            if (localIn != null) {
                props.load(localIn);
            }
        } catch (Exception e) {
            logger.debug("Optional db.local.properties not loaded: {}", e.getMessage());
        }
        return props;
    }

    private void initDataSource() {
        this.appEnvironment = getEnvOrProp("APP_ENV", "development").toLowerCase();
        Properties props = loadProperties();

        String driver = getEnvOrProp("DB_DRIVER", props.getProperty("db.driver", "com.mysql.cj.jdbc.Driver"));
        String url = getEnvOrProp("DB_URL", props.getProperty("db.url",
                "jdbc:mysql://localhost:3306/fitness_tracker_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&characterEncoding=UTF-8"));
        String username = getEnvOrProp("DB_USER", props.getProperty("db.username", "root"));
        String password = getEnvOrProp("DB_PASSWORD", props.getProperty("db.password", ""));

        boolean fallbackRequested = Boolean.parseBoolean(getEnvOrProp("DB_ALLOW_H2_FALLBACK",
                isProductionMode() ? "false" : "true"));
        boolean allowFallback = !isProductionMode() && fallbackRequested;

        if (isProductionMode()) {
            validateProductionConfig(url, username, password, fallbackRequested);
        }

        int maxPoolSize = parseBoundedInt(getEnvOrProp("DB_POOL_MAX_SIZE", props.getProperty("db.pool.maxSize", "5")), 5, 1, 20);
        int minIdle = parseBoundedInt(getEnvOrProp("DB_POOL_MIN_IDLE", props.getProperty("db.pool.minIdle", "1")), 1, 0, maxPoolSize);
        long idleTimeout = parseBoundedLong(getEnvOrProp("DB_POOL_IDLE_TIMEOUT_MS", props.getProperty("db.pool.idleTimeoutMs", "300000")), 300000L, 10000L);
        long connTimeout = parseBoundedLong(getEnvOrProp("DB_POOL_CONNECTION_TIMEOUT_MS", props.getProperty("db.pool.connectionTimeoutMs", "5000")), 5000L, 1000L);

        HikariConfig config = new HikariConfig();
        config.setDriverClassName(driver);
        config.setJdbcUrl(url);
        config.setUsername(username);
        config.setPassword(password);
        config.setMaximumPoolSize(maxPoolSize);
        config.setMinimumIdle(minIdle);
        config.setIdleTimeout(idleTimeout);
        config.setConnectionTimeout(connTimeout);
        config.setPoolName("FitnessApp-HikariPool");
        config.setMaxLifetime(1800000L);
        config.setValidationTimeout(3000L);
        config.setKeepaliveTime(60000L);
        config.setInitializationFailTimeout(5000L);

        // PreparedStatement caching and driver timeouts
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        config.addDataSourceProperty("useServerPrepStmts", "true");
        config.addDataSourceProperty("connectTimeout", "5000");
        config.addDataSourceProperty("socketTimeout", "15000");

        try {
            HikariDataSource ds = new HikariDataSource(config);
            try (Connection testConn = ds.getConnection()) {
                if (!testConn.isValid(3)) {
                    throw new SQLException("Initial JDBC connection validity check failed.");
                }
            }
            this.dataSource = ds;
            this.usingH2Fallback = false;
            this.databaseAvailable = true;
            this.lastStartupError = null;
            logger.info("HikariCP connected successfully (env={}, poolMax={}, minIdle={}).",
                    appEnvironment, maxPoolSize, minIdle);
        } catch (Exception e) {
            this.databaseAvailable = false;
            this.lastStartupError = "Primary database connection could not be established.";
            if (!allowFallback) {
                logger.error("Database connection failed (env={}, fallbackAllowed={}). Refusing in-memory H2 fallback: {}",
                        appEnvironment, allowFallback, e.getMessage());
                throw new DatabaseException("Database is unavailable. Verify DB_URL, DB_USER, and DB_PASSWORD configuration.", e);
            }
            logger.warn("Primary database connection failed in {} mode ({}). Starting embedded H2 development fallback...",
                    appEnvironment, e.getMessage());
            initH2Fallback();
        }
    }

    private void validateProductionConfig(String url, String username, String password, boolean fallbackRequested) {
        if (fallbackRequested) {
            logger.warn("DB_ALLOW_H2_FALLBACK=true is ignored in APP_ENV=production; H2 fallback is strictly disabled.");
        }
        if (url == null || url.isEmpty() || !url.startsWith("jdbc:") || url.startsWith("jdbc:h2:")) {
            this.lastStartupError = "Invalid or missing production DB_URL.";
            throw new DatabaseException("Production DB_URL must reference an external relational database.");
        }
        if (username == null || username.isEmpty()) {
            this.lastStartupError = "Missing production DB_USER.";
            throw new DatabaseException("Production DB_USER must be configured.");
        }
        if (password == null || password.isEmpty()) {
            this.lastStartupError = "Missing production DB_PASSWORD.";
            throw new DatabaseException("Production DB_PASSWORD must be configured.");
        }
    }

    private int parseBoundedInt(String raw, int defaultVal, int min, int max) {
        try {
            int parsed = Integer.parseInt(raw);
            return Math.max(min, Math.min(max, parsed));
        } catch (NumberFormatException e) {
            return defaultVal;
        }
    }

    private long parseBoundedLong(String raw, long defaultVal, long min) {
        try {
            return Math.max(min, Long.parseLong(raw));
        } catch (NumberFormatException e) {
            return defaultVal;
        }
    }

    private void initH2Fallback() {
        try {
            HikariConfig h2Config = new HikariConfig();
            h2Config.setDriverClassName("org.h2.Driver");
            h2Config.setJdbcUrl("jdbc:h2:mem:fitness_tracker_db;MODE=MySQL;DATABASE_TO_LOWER=TRUE;CASE_INSENSITIVE_IDENTIFIERS=TRUE;DB_CLOSE_DELAY=-1");
            h2Config.setUsername("sa");
            h2Config.setPassword("");
            h2Config.setMaximumPoolSize(5);
            h2Config.setMinimumIdle(1);
            h2Config.setPoolName("FitnessApp-H2DevFallback");

            HikariDataSource ds = new HikariDataSource(h2Config);
            try (Connection conn = ds.getConnection();
                 Statement stmt = conn.createStatement()) {
                executeH2Init(stmt);
            }
            this.dataSource = ds;
            this.usingH2Fallback = true;
            this.databaseAvailable = true;
            this.lastStartupError = null;
            logger.info("Embedded H2 development database initialized (seedDemoAccounts={}).", isDevelopmentMode());
        } catch (Exception ex) {
            this.databaseAvailable = false;
            this.lastStartupError = "Failed to initialize embedded development fallback database.";
            logger.error("Failed to initialize embedded H2 database fallback", ex);
            throw new DatabaseException("Database initialization failed.", ex);
        }
    }

    private void executeH2Init(Statement stmt) throws SQLException {
        // 1. Users Table
        stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "full_name VARCHAR(100) NOT NULL, " +
                "email VARCHAR(150) NOT NULL UNIQUE, " +
                "password_hash VARCHAR(255) NOT NULL, " +
                "role VARCHAR(20) NOT NULL DEFAULT 'USER', " +
                "status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE', " +
                "age INT DEFAULT NULL, " +
                "gender VARCHAR(20) DEFAULT 'PREFER_NOT_TO_SAY', " +
                "weight_kg DECIMAL(5,2) DEFAULT NULL, " +
                "height_cm DECIMAL(5,2) DEFAULT NULL, " +
                "fitness_level VARCHAR(20) DEFAULT 'BEGINNER', " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

        // 2. Workout Categories Table
        stmt.execute("CREATE TABLE IF NOT EXISTS workout_categories (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "name VARCHAR(50) NOT NULL UNIQUE, " +
                "description VARCHAR(255) DEFAULT NULL, " +
                "met_value DECIMAL(4,2) NOT NULL DEFAULT 4.00, " +
                "icon_name VARCHAR(50) DEFAULT 'dumbbell', " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

        // 3. Workouts Table
        stmt.execute("CREATE TABLE IF NOT EXISTS workouts (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "user_id INT NOT NULL, " +
                "category_id INT DEFAULT NULL, " +
                "activity_name VARCHAR(100) NOT NULL, " +
                "workout_date DATE NOT NULL, " +
                "duration_minutes INT NOT NULL, " +
                "intensity VARCHAR(20) NOT NULL DEFAULT 'MEDIUM', " +
                "calories_burned INT NOT NULL, " +
                "notes TEXT DEFAULT NULL, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

        // 4. Fitness Goals Table
        stmt.execute("CREATE TABLE IF NOT EXISTS fitness_goals (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "user_id INT NOT NULL, " +
                "title VARCHAR(150) NOT NULL, " +
                "goal_type VARCHAR(30) NOT NULL, " +
                "target_value DECIMAL(8,2) NOT NULL, " +
                "current_value DECIMAL(8,2) NOT NULL DEFAULT 0.00, " +
                "unit VARCHAR(30) NOT NULL, " +
                "start_date DATE NOT NULL, " +
                "target_date DATE NOT NULL, " +
                "status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE', " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

        // 5. Fitness Challenges Table
        stmt.execute("CREATE TABLE IF NOT EXISTS fitness_challenges (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "title VARCHAR(150) NOT NULL, " +
                "description TEXT NOT NULL, " +
                "target_metric VARCHAR(30) NOT NULL, " +
                "target_goal INT NOT NULL, " +
                "duration_days INT NOT NULL, " +
                "badge_name VARCHAR(100) NOT NULL, " +
                "start_date DATE NOT NULL, " +
                "end_date DATE NOT NULL, " +
                "created_by INT DEFAULT NULL, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

        // 6. User Challenges Participation Table
        stmt.execute("CREATE TABLE IF NOT EXISTS user_challenges (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "user_id INT NOT NULL, " +
                "challenge_id INT NOT NULL, " +
                "joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "current_progress INT NOT NULL DEFAULT 0, " +
                "status VARCHAR(20) NOT NULL DEFAULT 'IN_PROGRESS', " +
                "completed_at TIMESTAMP NULL DEFAULT NULL)");

        // 7. Fitness Content Table
        stmt.execute("CREATE TABLE IF NOT EXISTS fitness_content (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "author_id INT DEFAULT NULL, " +
                "title VARCHAR(200) NOT NULL, " +
                "category VARCHAR(30) NOT NULL, " +
                "content TEXT NOT NULL, " +
                "status VARCHAR(20) NOT NULL DEFAULT 'PENDING', " +
                "rejection_reason TEXT DEFAULT NULL, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

        // 8. Application Settings Table
        stmt.execute("CREATE TABLE IF NOT EXISTS app_settings (" +
                "setting_key VARCHAR(50) PRIMARY KEY, " +
                "setting_value VARCHAR(255) NOT NULL, " +
                "description VARCHAR(255) DEFAULT NULL, " +
                "updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

        // 9. Audit Logs Table
        stmt.execute("CREATE TABLE IF NOT EXISTS audit_logs (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "user_id INT DEFAULT NULL, " +
                "action VARCHAR(100) NOT NULL, " +
                "entity_type VARCHAR(50) DEFAULT NULL, " +
                "entity_id INT DEFAULT NULL, " +
                "details TEXT DEFAULT NULL, " +
                "ip_address VARCHAR(45) DEFAULT NULL, " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

        // Seed Core Reference Categories
        stmt.execute("MERGE INTO workout_categories KEY(id) VALUES " +
                "(1, 'Running', 'Endurance running and sprint intervals', 8.50, 'running', CURRENT_TIMESTAMP), " +
                "(2, 'Cycling', 'Outdoor road cycling and spin training', 7.00, 'bicycle', CURRENT_TIMESTAMP), " +
                "(3, 'Strength Training', 'Resistance and weightlifting movements', 5.50, 'dumbbell', CURRENT_TIMESTAMP), " +
                "(4, 'Swimming', 'Full-body cardiovascular swimming laps', 7.50, 'swimming', CURRENT_TIMESTAMP), " +
                "(5, 'Yoga & Mobility', 'Vinyasa flow, stretching, and mobility', 3.00, 'spa', CURRENT_TIMESTAMP), " +
                "(6, 'HIIT', 'High-Intensity Interval Training bursts', 9.50, 'bolt', CURRENT_TIMESTAMP), " +
                "(7, 'Walking', 'Brisk aerobic walking and hiking', 3.80, 'walking', CURRENT_TIMESTAMP), " +
                "(8, 'Pilates', 'Core stability and postural alignment', 4.00, 'heart', CURRENT_TIMESTAMP)");

        // Seed Core Application Settings (aligned with database/seed.sql)
        stmt.execute("MERGE INTO app_settings KEY(setting_key) VALUES " +
                "('app.name', 'PulseFit Tracker', 'Application public brand title', CURRENT_TIMESTAMP), " +
                "('app.registration.enabled', 'true', 'Allow new public user signups', CURRENT_TIMESTAMP), " +
                "('app.maintenance.mode', 'false', 'Enable maintenance mode for general users', CURRENT_TIMESTAMP), " +
                "('app.max.workout.duration', '360', 'Maximum allowable single workout duration in minutes', CURRENT_TIMESTAMP), " +
                "('app.recommendations.engine', 'RULE_BASED', 'Active recommendation engine algorithm', CURRENT_TIMESTAMP)");

        // Seed Public Challenges
        stmt.execute("MERGE INTO fitness_challenges KEY(id) VALUES " +
                "(1, '30-Day Consistency Streak', 'Log at least 20 workouts over 30 days to build a lasting habit.', 'WORKOUT_COUNT', 20, 30, 'Iron Will Medal', CURRENT_DATE - 10, CURRENT_DATE + 20, NULL, CURRENT_TIMESTAMP), " +
                "(2, '1,000 Minutes of Movement', 'Accumulate 1,000 total active exercise minutes.', 'TOTAL_MINUTES', 1000, 30, 'Endurance Titan', CURRENT_DATE - 15, CURRENT_DATE + 15, NULL, CURRENT_TIMESTAMP), " +
                "(3, '5,000 Calorie Burn Sprint', 'Torch 5,000 active calories through high-energy workouts.', 'CALORIES', 5000, 14, 'Calorie Crusher', CURRENT_DATE, CURRENT_DATE + 14, NULL, CURRENT_TIMESTAMP)");

        // Gate demo users and sample records behind explicit development/test mode only
        if (isDevelopmentMode()) {
            seedDevelopmentDemoData(stmt);
        }
    }

    private void seedDevelopmentDemoData(Statement stmt) throws SQLException {
        stmt.execute("MERGE INTO users KEY(email) VALUES " +
                "(1, 'System Administrator', 'admin@pulsefit.com', '$2a$12$c9lhq/rt1FvLB.nOyyatOu4hOQbRHz9sxp5OFnz/Keyq7x1RxwM/.', 'ADMIN', 'ACTIVE', 32, 'OTHER', 72.0, 175.0, 'ADVANCED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP), " +
                "(2, 'System Administrator', 'admin@fitness.com', '$2a$12$c9lhq/rt1FvLB.nOyyatOu4hOQbRHz9sxp5OFnz/Keyq7x1RxwM/.', 'ADMIN', 'ACTIVE', 32, 'OTHER', 72.0, 175.0, 'ADVANCED', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP), " +
                "(3, 'Alex Miller', 'alex.miller@gmail.com', '$2a$12$SF3VcDj8F2ZZfO3A93lq8OqpZsNlFj2Le6Sh/pwimsNmtDkisBzky', 'USER', 'ACTIVE', 24, 'MALE', 78.5, 180.0, 'INTERMEDIATE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP), " +
                "(4, 'John Doe', 'john@fitness.com', '$2a$12$SF3VcDj8F2ZZfO3A93lq8OqpZsNlFj2Le6Sh/pwimsNmtDkisBzky', 'USER', 'ACTIVE', 24, 'MALE', 78.5, 180.0, 'INTERMEDIATE', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP), " +
                "(5, 'Sarah Jenkins', 'sarah@fitness.com', '$2a$12$SF3VcDj8F2ZZfO3A93lq8OqpZsNlFj2Le6Sh/pwimsNmtDkisBzky', 'USER', 'ACTIVE', 28, 'FEMALE', 62.0, 168.0, 'BEGINNER', CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)");

        stmt.execute("INSERT INTO workouts (user_id, category_id, activity_name, workout_date, duration_minutes, intensity, calories_burned, notes) VALUES " +
                "(3, 1, 'Morning 5K Park Run', CURRENT_DATE - 6, 32, 'HIGH', 340, 'Paced at 6:24/km.'), " +
                "(3, 3, 'Chest & Triceps Hypertrophy', CURRENT_DATE - 5, 50, 'HIGH', 380, 'Bench press 4x8 @ 75kg.'), " +
                "(3, 5, 'Recovery Vinyasa Flow', CURRENT_DATE - 4, 30, 'LOW', 110, 'Focus on hip mobility.'), " +
                "(3, 6, 'Full-Body HIIT Circuit', CURRENT_DATE - 3, 25, 'EXTREME', 320, 'Tabata intervals.'), " +
                "(3, 2, 'Evening Lakeshore Ride', CURRENT_DATE - 2, 45, 'MEDIUM', 390, 'Average speed 22 km/h.'), " +
                "(3, 3, 'Back & Biceps Heavy Day', CURRENT_DATE - 1, 55, 'HIGH', 410, 'Deadlifts 4x6 @ 110kg.'), " +
                "(3, 1, 'Interval Sprint Track Session', CURRENT_DATE, 35, 'EXTREME', 420, '400m repeats.'), " +
                "(4, 1, 'Morning 5K Park Run', CURRENT_DATE - 6, 32, 'HIGH', 340, 'Paced at 6:24/km.'), " +
                "(4, 3, 'Chest & Triceps Hypertrophy', CURRENT_DATE - 5, 50, 'HIGH', 380, 'Bench press 4x8 @ 75kg.'), " +
                "(4, 5, 'Recovery Vinyasa Flow', CURRENT_DATE - 4, 30, 'LOW', 110, 'Focus on hip mobility.'), " +
                "(4, 6, 'Full-Body HIIT Circuit', CURRENT_DATE - 3, 25, 'EXTREME', 320, 'Tabata intervals.'), " +
                "(4, 2, 'Evening Lakeshore Ride', CURRENT_DATE - 2, 45, 'MEDIUM', 390, 'Average speed 22 km/h.'), " +
                "(4, 3, 'Back & Biceps Heavy Day', CURRENT_DATE - 1, 55, 'HIGH', 410, 'Deadlifts 4x6 @ 110kg.'), " +
                "(4, 1, 'Interval Sprint Track Session', CURRENT_DATE, 35, 'EXTREME', 420, '400m repeats.')");

        stmt.execute("INSERT INTO fitness_goals (user_id, title, goal_type, target_value, current_value, unit, start_date, target_date, status) VALUES " +
                "(3, 'Monthly Workout Frequency', 'WORKOUT_COUNT', 20.00, 7.00, 'workouts', CURRENT_DATE - 10, CURRENT_DATE + 20, 'ACTIVE'), " +
                "(3, 'Burn 10,000 Calories', 'CALORIES_BURNED', 10000.00, 2370.00, 'kcal', CURRENT_DATE - 10, CURRENT_DATE + 20, 'ACTIVE'), " +
                "(3, 'Reach 75kg Target Bodyweight', 'WEIGHT_TARGET', 75.00, 78.50, 'kg', CURRENT_DATE - 30, CURRENT_DATE + 60, 'ACTIVE'), " +
                "(4, 'Monthly Workout Frequency', 'WORKOUT_COUNT', 20.00, 7.00, 'workouts', CURRENT_DATE - 10, CURRENT_DATE + 20, 'ACTIVE')");

        stmt.execute("INSERT INTO user_challenges (user_id, challenge_id, joined_at, current_progress, status) VALUES " +
                "(3, 1, CURRENT_TIMESTAMP - 8, 7, 'IN_PROGRESS'), " +
                "(3, 2, CURRENT_TIMESTAMP - 12, 272, 'IN_PROGRESS'), " +
                "(4, 1, CURRENT_TIMESTAMP - 8, 7, 'IN_PROGRESS')");

        stmt.execute("INSERT INTO fitness_content (author_id, title, category, content, status) VALUES " +
                "(1, 'Mastering Progressive Overload', 'WORKOUT', 'Progressive overload involves gradually increasing weight, frequency, or repetitions in your strength routine.', 'APPROVED'), " +
                "(1, 'The Science of Aerobic Zone 2 Cardio', 'WORKOUT', 'Zone 2 training optimizes mitochondrial density, fat oxidation, and cardiovascular stamina without chronic fatigue.', 'APPROVED'), " +
                "(1, 'Hydration and Electrolyte Replenishment', 'NUTRITION', 'Consume 500ml water 2 hours before high-intensity workouts and maintain balanced sodium-potassium intake.', 'APPROVED'), " +
                "(3, 'My 30-Day Running Journey', 'GENERAL', 'How I transitioned from couch to completing consistent 5K morning runs without joint pain.', 'PENDING')");
    }

    /**
     * Obtains a connection from the connection pool.
     *
     * @return active java.sql.Connection
     * @throws DatabaseException if pool is unavailable or database cannot be reached
     */
    @Override
    public Connection getConnection() {
        if (dataSource == null || dataSource.isClosed()) {
            synchronized (this) {
                if (dataSource == null || dataSource.isClosed()) {
                    initDataSource();
                }
            }
        }
        if (dataSource == null) {
            throw new DatabaseException("Database connection pool is unavailable.");
        }
        try {
            return dataSource.getConnection();
        } catch (SQLException e) {
            throw new DatabaseException("Failed to acquire database connection.", e);
        }
    }

    /**
     * Safely rolls back an in-progress JDBC transaction.
     */
    public static void rollbackQuietly(Connection conn) {
        if (conn != null) {
            try {
                conn.rollback();
            } catch (SQLException e) {
                logger.error("Failed to rollback transaction", e);
            }
        }
    }

    /**
     * Closes an auto-closeable resource quietly without throwing checked exceptions.
     */
    public static void closeQuietly(AutoCloseable... closeables) {
        for (AutoCloseable c : closeables) {
            if (c != null) {
                try {
                    c.close();
                } catch (Exception ignored) {
                }
            }
        }
    }

    /**
     * Gracefully shuts down connection pool on servlet context destruction.
     */
    public void shutdown() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            this.databaseAvailable = false;
            logger.info("HikariCP connection pool closed gracefully.");
        }
    }
}
