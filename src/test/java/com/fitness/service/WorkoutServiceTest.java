package com.fitness.service;

import com.fitness.dao.ChallengeDAO;
import com.fitness.dao.GoalDAO;
import com.fitness.dao.SettingDAO;
import com.fitness.dao.WorkoutDAO;
import com.fitness.dao.impl.ChallengeDAOImpl;
import com.fitness.dao.impl.GoalDAOImpl;
import com.fitness.dao.impl.SettingDAOImpl;
import com.fitness.dao.impl.WorkoutDAOImpl;
import com.fitness.exception.DatabaseException;
import com.fitness.exception.ValidationException;
import com.fitness.model.ChallengeMetric;
import com.fitness.model.FitnessChallenge;
import com.fitness.model.FitnessGoal;
import com.fitness.model.GoalStatus;
import com.fitness.model.GoalType;
import com.fitness.model.UserChallenge;
import com.fitness.model.Workout;
import com.fitness.model.WorkoutIntensity;
import com.fitness.service.impl.WorkoutServiceImpl;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Integration tests verifying WorkoutService atomic transactions, setting caps, and ownership rules.
 */
class WorkoutServiceTest {

    private JdbcDataSource dataSource;
    private WorkoutDAO workoutDAO;
    private GoalDAO goalDAO;
    private ChallengeDAO challengeDAO;
    private SettingDAO settingDAO;
    private WorkoutService workoutService;

    @BeforeEach
    void setUp() throws Exception {
        dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:workout_service_db;MODE=MySQL;DB_CLOSE_DELAY=-1");

        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE users (id INT AUTO_INCREMENT PRIMARY KEY, full_name VARCHAR(100), email VARCHAR(150), password_hash VARCHAR(255), role VARCHAR(20), status VARCHAR(20))");
            stmt.execute("CREATE TABLE workout_categories (id INT AUTO_INCREMENT PRIMARY KEY, name VARCHAR(50), description VARCHAR(255), met_value DECIMAL(4,2), icon_name VARCHAR(50), created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
            stmt.execute("CREATE TABLE workouts (id INT AUTO_INCREMENT PRIMARY KEY, user_id INT NOT NULL, category_id INT, activity_name VARCHAR(100) NOT NULL, workout_date DATE NOT NULL, duration_minutes INT NOT NULL, intensity VARCHAR(20) NOT NULL, calories_burned INT NOT NULL, notes TEXT, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
            stmt.execute("CREATE TABLE fitness_goals (id INT AUTO_INCREMENT PRIMARY KEY, user_id INT NOT NULL, title VARCHAR(150) NOT NULL, goal_type VARCHAR(30) NOT NULL, target_value DECIMAL(8,2) NOT NULL, current_value DECIMAL(8,2) NOT NULL, unit VARCHAR(30), start_date DATE, target_date DATE, status VARCHAR(20), created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
            stmt.execute("CREATE TABLE fitness_challenges (id INT AUTO_INCREMENT PRIMARY KEY, title VARCHAR(150), description TEXT, target_metric VARCHAR(30), target_goal INT, duration_days INT, badge_name VARCHAR(100), start_date DATE, end_date DATE, created_by INT, created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");
            stmt.execute("CREATE TABLE user_challenges (id INT AUTO_INCREMENT PRIMARY KEY, user_id INT NOT NULL, challenge_id INT NOT NULL, joined_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP, current_progress INT DEFAULT 0, status VARCHAR(20) DEFAULT 'IN_PROGRESS', completed_at TIMESTAMP NULL)");
            stmt.execute("CREATE TABLE app_settings (setting_key VARCHAR(50) PRIMARY KEY, setting_value VARCHAR(255), description VARCHAR(255), updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP)");

            stmt.execute("INSERT INTO users (id, full_name, email, password_hash, role, status) VALUES (1, 'Member One', 'm1@example.com', 'h', 'USER', 'ACTIVE'), (2, 'Member Two', 'm2@example.com', 'h', 'USER', 'ACTIVE')");
            stmt.execute("INSERT INTO workout_categories (id, name, met_value) VALUES (1, 'Running', 8.50)");
            stmt.execute("INSERT INTO app_settings (setting_key, setting_value) VALUES ('app.max.workout.duration', '180')");
        }

        workoutDAO = new WorkoutDAOImpl(dataSource::getConnection);
        goalDAO = new GoalDAOImpl(dataSource::getConnection);
        challengeDAO = new ChallengeDAOImpl(dataSource::getConnection);
        settingDAO = new SettingDAOImpl(dataSource::getConnection);
        workoutService = new WorkoutServiceImpl(dataSource::getConnection, workoutDAO, goalDAO, challengeDAO, settingDAO);
    }

    @AfterEach
    void tearDown() throws Exception {
        try (Connection conn = dataSource.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("DROP ALL OBJECTS");
        }
    }

    @Test
    @DisplayName("Creating workout atomically advances active goal and active challenge progress")
    void testCreateWorkoutSyncsGoalsAndChallenges() {
        FitnessGoal goal = new FitnessGoal(null, 1, "Log 2 workouts", GoalType.WORKOUT_COUNT,
                new BigDecimal("2"), BigDecimal.ONE, "workouts", LocalDate.now().minusDays(2), LocalDate.now().plusDays(10), GoalStatus.ACTIVE);
        goal = goalDAO.save(goal);

        FitnessChallenge challenge = new FitnessChallenge(null, "100 Min Sprint", "Move 100 minutes",
                ChallengeMetric.TOTAL_MINUTES, 100, 14, "Sprinter", LocalDate.now().minusDays(1), LocalDate.now().plusDays(10), 1);
        challenge = challengeDAO.save(challenge);
        assertTrue(challengeDAO.joinChallenge(1, challenge.getId()));

        Workout created = workoutService.createWorkout(1, "Tempo Run", 1, LocalDate.now(), 45, WorkoutIntensity.HIGH, null, "Steady");
        assertNotNull(created.getId());
        assertTrue(created.getCaloriesBurned() > 0, "Calories should be auto-estimated when omitted");

        FitnessGoal updatedGoal = goalDAO.findById(goal.getId()).orElseThrow();
        assertEquals(GoalStatus.COMPLETED, updatedGoal.getStatus());
        assertEquals(0, new BigDecimal("2.00").compareTo(updatedGoal.getCurrentValue()));

        List<UserChallenge> activeChallenges = challengeDAO.findUserActiveChallenges(1);
        assertEquals(1, activeChallenges.size());
        assertEquals(45, activeChallenges.get(0).getCurrentProgress());
    }

    @Test
    @DisplayName("Workout duration exceeding platform max setting is rejected")
    void testDurationSettingCapIsEnforced() {
        assertThrows(ValidationException.class, () ->
                workoutService.createWorkout(1, "Ultra Run", 1, LocalDate.now(), 240, WorkoutIntensity.HIGH, 900, null));
    }

    @Test
    @DisplayName("Cross-user access and modifications are blocked")
    void testOwnershipIsolation() {
        Workout saved = workoutService.createWorkout(1, "Morning Run", 1, LocalDate.now(), 30, WorkoutIntensity.MEDIUM, 280, null);
        assertTrue(workoutService.getOwnedWorkout(2, saved.getId()).isEmpty());
        assertFalse(workoutService.updateWorkout(2, saved.getId(), "Hijack", 1, LocalDate.now(), 30, WorkoutIntensity.MEDIUM, 200, null));
        assertFalse(workoutService.deleteWorkout(2, saved.getId()));
    }

    @Test
    @DisplayName("Transaction rolls back workout insert if downstream goal update throws")
    void testAtomicRollbackOnDownstreamFailure() {
        GoalDAO failingGoalDao = mock(GoalDAO.class);
        when(failingGoalDao.findActiveByUserId(any(Connection.class), anyInt())).thenThrow(new DatabaseException("Simulated DB failure"));

        WorkoutService atomicService = new WorkoutServiceImpl(dataSource::getConnection, workoutDAO, failingGoalDao, challengeDAO, settingDAO);
        assertThrows(DatabaseException.class, () ->
                atomicService.createWorkout(1, "Rollback Run", 1, LocalDate.now(), 30, WorkoutIntensity.MEDIUM, 250, null));

        assertEquals(0, workoutDAO.findByUserId(1).size(), "Workout must be rolled back on downstream error");
    }

    @Test
    @DisplayName("Updating or deleting a workout atomically reconciles active goal and challenge deltas")
    void testUpdateAndDeleteReconcileProgress() {
        FitnessGoal calGoal = new FitnessGoal(null, 1, "Burn 2000 kcal", GoalType.CALORIES_BURNED,
                new BigDecimal("2000"), BigDecimal.ZERO, "kcal", LocalDate.now().minusDays(1), LocalDate.now().plusDays(14), GoalStatus.ACTIVE);
        calGoal = goalDAO.save(calGoal);

        FitnessChallenge calChallenge = new FitnessChallenge(null, "5K Calorie Sprint", "Burn 5000 kcal",
                ChallengeMetric.CALORIES, 5000, 30, "Sprinter", LocalDate.now().minusDays(1), LocalDate.now().plusDays(30), 1);
        calChallenge = challengeDAO.save(calChallenge);
        assertTrue(challengeDAO.joinChallenge(1, calChallenge.getId()));

        Workout first = workoutService.createWorkout(1, "Tempo Run", 1, LocalDate.now(), 40, WorkoutIntensity.HIGH, 500, null);
        assertTrue(workoutService.updateWorkout(1, first.getId(), "Tempo Run Extended", 1, LocalDate.now(), 50, WorkoutIntensity.HIGH, 620, "Extended"));

        FitnessGoal afterUpdateGoal = goalDAO.findById(calGoal.getId()).orElseThrow();
        assertEquals(0, new BigDecimal("620.00").compareTo(afterUpdateGoal.getCurrentValue()));
        assertEquals(620, challengeDAO.findUserActiveChallenges(1).get(0).getCurrentProgress());

        Workout second = workoutService.createWorkout(1, "Short Jog", 1, LocalDate.now(), 15, WorkoutIntensity.LOW, 110, null);
        assertEquals(730, challengeDAO.findUserActiveChallenges(1).get(0).getCurrentProgress());

        assertTrue(workoutService.deleteWorkout(1, second.getId()));
        FitnessGoal afterDeleteGoal = goalDAO.findById(calGoal.getId()).orElseThrow();
        assertEquals(0, new BigDecimal("620.00").compareTo(afterDeleteGoal.getCurrentValue()));
        assertEquals(620, challengeDAO.findUserActiveChallenges(1).get(0).getCurrentProgress());
    }
}
