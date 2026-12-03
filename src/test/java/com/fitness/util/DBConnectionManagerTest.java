package com.fitness.util;

import com.fitness.dao.ChallengeDAO;
import com.fitness.dao.GoalDAO;
import com.fitness.dao.WorkoutDAO;
import com.fitness.dao.impl.ChallengeDAOImpl;
import com.fitness.dao.impl.GoalDAOImpl;
import com.fitness.dao.impl.WorkoutDAOImpl;
import com.fitness.exception.DatabaseException;
import com.fitness.model.FitnessGoal;
import com.fitness.model.UserChallenge;
import com.fitness.model.Workout;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests verifying DBConnectionManager initialization, health checks,
 * dashboard queries, and strict refusal of H2 fallback in production mode.
 */
class DBConnectionManagerTest {

    @Test
    @DisplayName("Verify development connection and Dashboard queries work seamlessly")
    void testDashboardQueries() {
        DBConnectionManager manager = DBConnectionManager.getInstance();
        Connection conn = manager.getConnection();
        assertNotNull(conn, "Connection must not be null");
        assertTrue(manager.isHealthy(), "Health check should report true");

        WorkoutDAO workoutDAO = new WorkoutDAOImpl(manager);
        GoalDAO goalDAO = new GoalDAOImpl(manager);
        ChallengeDAO challengeDAO = new ChallengeDAOImpl(manager);

        int userId = 3;

        Map<String, Object> stats = assertDoesNotThrow(() -> workoutDAO.getUserWorkoutStats(userId));
        assertNotNull(stats);

        List<Workout> recentWorkouts = assertDoesNotThrow(() -> workoutDAO.findRecentByUserId(userId, 5));
        assertNotNull(recentWorkouts);

        List<FitnessGoal> activeGoals = assertDoesNotThrow(() -> goalDAO.findActiveByUserId(userId));
        assertNotNull(activeGoals);

        List<UserChallenge> activeChallenges = assertDoesNotThrow(() -> challengeDAO.findUserActiveChallenges(userId));
        assertNotNull(activeChallenges);

        List<Map<String, Object>> weeklyTrends = assertDoesNotThrow(() -> workoutDAO.getWeeklyWorkoutTrends(userId, 2));
        assertNotNull(weeklyTrends);
    }

    @Test
    @DisplayName("Production mode must fail fast instead of falling back to H2 when database is unavailable")
    void testProductionRefusesH2FallbackOnUnreachableDatabase() {
        Map<String, String> prodEnv = Map.of(
                "APP_ENV", "production",
                "DB_ALLOW_H2_FALLBACK", "false",
                "DB_DRIVER", "com.mysql.cj.jdbc.Driver",
                "DB_URL", "jdbc:mysql://127.0.0.1:59999/nonexistent_db?connectTimeout=500",
                "DB_USER", "prod_user",
                "DB_PASSWORD", "prod_pass",
                "DB_POOL_CONNECTION_TIMEOUT_MS", "1000"
        );

        assertThrows(DatabaseException.class, () -> new DBConnectionManager(prodEnv::get));
    }

    @Test
    @DisplayName("Production mode must reject H2 JDBC URLs and missing passwords")
    void testProductionRejectsH2UrlOrMissingPassword() {
        Map<String, String> h2InProd = Map.of(
                "APP_ENV", "production",
                "DB_ALLOW_H2_FALLBACK", "false",
                "DB_URL", "jdbc:h2:mem:badprod",
                "DB_USER", "admin",
                "DB_PASSWORD", "secret"
        );
        assertThrows(DatabaseException.class, () -> new DBConnectionManager(h2InProd::get));

        Map<String, String> emptyPass = Map.of(
                "APP_ENV", "production",
                "DB_ALLOW_H2_FALLBACK", "false",
                "DB_URL", "jdbc:mysql://localhost:3306/fitness_tracker_db",
                "DB_USER", "admin",
                "DB_PASSWORD", ""
        );
        assertThrows(DatabaseException.class, () -> new DBConnectionManager(emptyPass::get));
    }
}
