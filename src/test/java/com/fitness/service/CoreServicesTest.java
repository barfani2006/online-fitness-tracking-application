package com.fitness.service;

import com.fitness.dao.ChallengeDAO;
import com.fitness.dao.GoalDAO;
import com.fitness.dao.SettingDAO;
import com.fitness.dao.UserDAO;
import com.fitness.dao.impl.ChallengeDAOImpl;
import com.fitness.dao.impl.GoalDAOImpl;
import com.fitness.dao.impl.SettingDAOImpl;
import com.fitness.dao.impl.UserDAOImpl;
import com.fitness.exception.AuthenticationException;
import com.fitness.exception.ValidationException;
import com.fitness.model.ChallengeMetric;
import com.fitness.model.FitnessChallenge;
import com.fitness.model.FitnessGoal;
import com.fitness.model.GoalStatus;
import com.fitness.model.GoalType;
import com.fitness.model.User;
import com.fitness.model.UserStatus;
import com.fitness.service.impl.ChallengeServiceImpl;
import com.fitness.service.impl.GoalServiceImpl;
import com.fitness.service.impl.UserServiceImpl;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests covering UserService, GoalService, and ChallengeService business rules and ownership isolation.
 */
class CoreServicesTest {

    private JdbcDataSource dataSource;
    private UserDAO userDAO;
    private SettingDAO settingDAO;
    private GoalService goalService;
    private ChallengeService challengeService;
    private UserService userService;

    @BeforeEach
    void setUp() throws Exception {
        dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:core_services_db;MODE=MySQL;DB_CLOSE_DELAY=-1");

        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE users (id INT AUTO_INCREMENT PRIMARY KEY, full_name VARCHAR(100), email VARCHAR(150) UNIQUE, password_hash VARCHAR(255), role VARCHAR(20), status VARCHAR(20), age INT, gender VARCHAR(20), weight_kg DECIMAL(5,2), height_cm DECIMAL(5,2), fitness_level VARCHAR(20), created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
            stmt.execute("CREATE TABLE fitness_goals (id INT AUTO_INCREMENT PRIMARY KEY, user_id INT NOT NULL, title VARCHAR(150) NOT NULL, goal_type VARCHAR(30) NOT NULL, target_value DECIMAL(8,2) NOT NULL, current_value DECIMAL(8,2) NOT NULL, unit VARCHAR(30), start_date DATE, target_date DATE, status VARCHAR(20), created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
            stmt.execute("CREATE TABLE fitness_challenges (id INT AUTO_INCREMENT PRIMARY KEY, title VARCHAR(150), description TEXT, target_metric VARCHAR(30), target_goal INT, duration_days INT, badge_name VARCHAR(100), start_date DATE, end_date DATE, created_by INT, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
            stmt.execute("CREATE TABLE user_challenges (id INT AUTO_INCREMENT PRIMARY KEY, user_id INT NOT NULL, challenge_id INT NOT NULL, joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, current_progress INT DEFAULT 0, status VARCHAR(20) DEFAULT 'IN_PROGRESS', completed_at TIMESTAMP NULL)");
            stmt.execute("CREATE TABLE app_settings (setting_key VARCHAR(50) PRIMARY KEY, setting_value VARCHAR(255), description VARCHAR(255), updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            stmt.execute("INSERT INTO app_settings (setting_key, setting_value) VALUES ('app.registration.enabled', 'true')");
        }

        userDAO = new UserDAOImpl(dataSource::getConnection);
        settingDAO = new SettingDAOImpl(dataSource::getConnection);
        GoalDAO goalDAO = new GoalDAOImpl(dataSource::getConnection);
        ChallengeDAO challengeDAO = new ChallengeDAOImpl(dataSource::getConnection);

        userService = new UserServiceImpl(userDAO, settingDAO);
        goalService = new GoalServiceImpl(goalDAO);
        challengeService = new ChallengeServiceImpl(challengeDAO);
    }

    @AfterEach
    void tearDown() throws Exception {
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("DROP ALL OBJECTS");
        }
    }

    @Test
    @DisplayName("User registration, authentication, deactivation, profile update, and password change work end-to-end")
    void testUserLifecycleAndPolicy() {
        User u = userService.registerMember("Maya Lin", "maya@example.com", "FitPass123", "FitPass123",
                "26", "FEMALE", "INTERMEDIATE", "60.5", "167.0");
        assertNotNull(u.getId());

        assertTrue(userService.authenticate("maya@example.com", "FitPass123").isPresent());
        assertTrue(userService.authenticate("maya@example.com", "WrongPass123").isEmpty());

        User updated = userService.updateProfile(u.getId(), "Maya Lin-Chen", "27", "FEMALE", "ADVANCED", "59.0", "167.0");
        assertEquals("Maya Lin-Chen", updated.getFullName());
        assertEquals(27, updated.getAge());

        userService.changePassword(u.getId(), "FitPass123", "NewPass456", "NewPass456");
        assertTrue(userService.authenticate("maya@example.com", "NewPass456").isPresent());
        assertTrue(userService.authenticate("maya@example.com", "FitPass123").isEmpty());

        // Deactivated account cannot authenticate
        userDAO.updateStatus(u.getId(), UserStatus.INACTIVE);
        assertThrows(AuthenticationException.class, () -> userService.authenticate("maya@example.com", "NewPass456"));

        // Disabled registration policy blocks signups
        settingDAO.updateSetting("app.registration.enabled", "false");
        assertThrows(ValidationException.class, () ->
                userService.registerMember("Second User", "second@example.com", "FitPass123", "FitPass123",
                        "", "", "", "", ""));
    }

    @Test
    @DisplayName("Goals validate progress, complete on target, and isolate between users")
    void testGoalOperationsAndIsolation() {
        FitnessGoal g = goalService.createGoal(10, "Run 10 sessions", GoalType.WORKOUT_COUNT,
                new BigDecimal("10"), "sessions", LocalDate.now(), LocalDate.now().plusDays(15));
        assertNotNull(g.getId());

        assertThrows(ValidationException.class, () -> goalService.updateGoalProgress(10, g.getId(), new BigDecimal("-1")));
        assertFalse(goalService.updateGoalProgress(99, g.getId(), new BigDecimal("5")), "Other user cannot modify goal");
        assertFalse(goalService.deleteGoal(99, g.getId()), "Other user cannot delete goal");

        assertTrue(goalService.updateGoalProgress(10, g.getId(), new BigDecimal("10")));
        FitnessGoal completed = goalService.getOwnedGoal(10, g.getId()).orElseThrow();
        assertEquals(GoalStatus.COMPLETED, completed.getStatus());
    }

    @Test
    @DisplayName("Challenge CRUD and enrollment validation handle active vs closed windows")
    void testChallengeCrudAndJoinRules() {
        FitnessChallenge active = challengeService.createChallenge(
                "Autumn Streak", "Complete 10 sessions in two weeks.", ChallengeMetric.WORKOUT_COUNT,
                10, "Autumn Finisher", LocalDate.now().minusDays(1), LocalDate.now().plusDays(13), 1);
        assertTrue(challengeService.joinChallenge(10, active.getId()));
        assertFalse(challengeService.joinChallenge(10, active.getId()), "Duplicate join must return false");

        FitnessChallenge past = challengeService.createChallenge(
                "Expired Sprint", "Closed historical sprint.", ChallengeMetric.CALORIES,
                1000, "Past Medal", LocalDate.now().minusDays(20), LocalDate.now().minusDays(5), 1);
        assertThrows(ValidationException.class, () -> challengeService.joinChallenge(10, past.getId()));

        assertTrue(challengeService.deleteChallenge(past.getId()));
        assertTrue(challengeService.getChallengeById(past.getId()).isEmpty());
    }
}
