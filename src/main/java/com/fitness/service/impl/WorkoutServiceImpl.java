package com.fitness.service.impl;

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
import com.fitness.model.FitnessGoal;
import com.fitness.model.GoalStatus;
import com.fitness.model.GoalType;
import com.fitness.model.UserChallenge;
import com.fitness.model.Workout;
import com.fitness.model.WorkoutCategory;
import com.fitness.model.WorkoutIntensity;
import com.fitness.service.WorkoutService;
import com.fitness.util.ConnectionProvider;
import com.fitness.util.DBConnectionManager;
import com.fitness.util.ValidationUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Transaction-aware implementation of WorkoutService.
 */
public class WorkoutServiceImpl implements WorkoutService {

    private static final Logger logger = LoggerFactory.getLogger(WorkoutServiceImpl.class);

    private final ConnectionProvider connectionProvider;
    private final WorkoutDAO workoutDAO;
    private final GoalDAO goalDAO;
    private final ChallengeDAO challengeDAO;
    private final SettingDAO settingDAO;

    public WorkoutServiceImpl() {
        DBConnectionManager db = DBConnectionManager.getInstance();
        this.connectionProvider = db;
        this.workoutDAO = new WorkoutDAOImpl(db);
        this.goalDAO = new GoalDAOImpl(db);
        this.challengeDAO = new ChallengeDAOImpl(db);
        this.settingDAO = new SettingDAOImpl(db);
    }

    public WorkoutServiceImpl(ConnectionProvider connectionProvider, WorkoutDAO workoutDAO,
                              GoalDAO goalDAO, ChallengeDAO challengeDAO, SettingDAO settingDAO) {
        this.connectionProvider = connectionProvider;
        this.workoutDAO = workoutDAO;
        this.goalDAO = goalDAO;
        this.challengeDAO = challengeDAO;
        this.settingDAO = settingDAO;
    }

    @Override
    public int getMaxWorkoutDuration() {
        try {
            Optional<String> setting = settingDAO.getSettingValue("app.max.workout.duration");
            if (setting.isPresent()) {
                int parsed = Integer.parseInt(setting.get().trim());
                return Math.max(15, Math.min(1440, parsed));
            }
        } catch (Exception e) {
            logger.debug("Using default max workout duration (setting unavailable): {}", e.getMessage());
        }
        return 720;
    }

    private int resolveAndValidateCalories(String activityName, Integer categoryId, LocalDate workoutDate,
                                         Integer durationMinutes, WorkoutIntensity intensity, Integer caloriesBurned) {
        Integer resolved = caloriesBurned;
        if (resolved == null && durationMinutes != null) {
            resolved = estimateCalories(categoryId, durationMinutes, intensity);
        }
        ValidationUtil.validateWorkout(activityName, durationMinutes, resolved, workoutDate, getMaxWorkoutDuration());
        return resolved != null ? resolved : 0;
    }

    @Override
    public Workout createWorkout(int userId, String activityName, Integer categoryId, LocalDate workoutDate,
                                 Integer durationMinutes, WorkoutIntensity intensity, Integer caloriesBurned, String notes) {
        WorkoutIntensity resolvedIntensity = intensity != null ? intensity : WorkoutIntensity.MEDIUM;
        int finalCalories = resolveAndValidateCalories(
                activityName, categoryId, workoutDate, durationMinutes, resolvedIntensity, caloriesBurned);

        Workout w = new Workout();
        w.setUserId(userId);
        w.setCategoryId(categoryId);
        w.setActivityName(activityName.trim());
        w.setWorkoutDate(workoutDate);
        w.setDurationMinutes(durationMinutes);
        w.setIntensity(resolvedIntensity);
        w.setCaloriesBurned(finalCalories);
        w.setNotes(notes != null ? notes.trim() : null);

        return inTransaction(userId, "Failed to save workout.", conn -> {
            workoutDAO.save(conn, w);
            syncActiveGoals(conn, userId, 1, durationMinutes, finalCalories);
            syncActiveChallenges(conn, userId, 1, durationMinutes, finalCalories);
            return w;
        });
    }

    @FunctionalInterface
    private interface SqlWork<T> {
        T execute(Connection conn) throws SQLException;
    }

    private <T> T inTransaction(int userId, String failureMessage, SqlWork<T> work) {
        Connection conn = null;
        try {
            conn = connectionProvider.getConnection();
            conn.setAutoCommit(false);
            T result = work.execute(conn);
            conn.commit();
            return result;
        } catch (SQLException e) {
            DBConnectionManager.rollbackQuietly(conn);
            logger.error("Atomic transaction failed for user={}: {}", userId, failureMessage, e);
            throw new DatabaseException(failureMessage, e);
        } catch (RuntimeException e) {
            DBConnectionManager.rollbackQuietly(conn);
            throw e;
        } finally {
            if (conn != null) {
                try {
                    conn.setAutoCommit(true);
                    conn.close();
                } catch (SQLException ignored) {
                }
            }
        }
    }

    private int estimateCalories(Integer categoryId, int durationMinutes, WorkoutIntensity intensity) {
        double met = 6.0;
        if (categoryId != null) {
            List<WorkoutCategory> cats = workoutDAO.findAllCategories();
            for (WorkoutCategory cat : cats) {
                if (cat.getId() != null && cat.getId().equals(categoryId) && cat.getMetValue() != null) {
                    met = cat.getMetValue().doubleValue();
                    break;
                }
            }
        }
        double factor = intensity != null ? intensity.getCalorieFactor() : 1.0;
        return (int) Math.max(0, Math.round(met * 70.0 * (durationMinutes / 60.0) * factor));
    }

    private void syncActiveGoals(Connection conn, int userId, int countDelta, int durationDelta, int caloriesDelta) {
        if (countDelta == 0 && durationDelta == 0 && caloriesDelta == 0) {
            return;
        }
        List<FitnessGoal> goals = goalDAO.findActiveByUserId(conn, userId);
        for (FitnessGoal g : goals) {
            BigDecimal delta = BigDecimal.ZERO;
            if (g.getGoalType() == GoalType.WORKOUT_COUNT && countDelta != 0) {
                delta = new BigDecimal(countDelta);
            } else if (g.getGoalType() == GoalType.TOTAL_DURATION && durationDelta != 0) {
                delta = new BigDecimal(durationDelta);
            } else if (g.getGoalType() == GoalType.CALORIES_BURNED && caloriesDelta != 0) {
                delta = new BigDecimal(caloriesDelta);
            }

            if (delta.compareTo(BigDecimal.ZERO) != 0) {
                BigDecimal current = g.getCurrentValue() != null ? g.getCurrentValue() : BigDecimal.ZERO;
                BigDecimal newTotal = current.add(delta).max(BigDecimal.ZERO);
                GoalStatus newStatus = (newTotal.compareTo(g.getTargetValue()) >= 0) ? GoalStatus.COMPLETED : GoalStatus.ACTIVE;
                goalDAO.updateProgress(conn, g.getId(), userId, newTotal, newStatus);
            }
        }
    }

    private void syncActiveChallenges(Connection conn, int userId, int countDelta, int durationDelta, int caloriesDelta) {
        if (countDelta == 0 && durationDelta == 0 && caloriesDelta == 0) {
            return;
        }
        List<UserChallenge> challenges = challengeDAO.findUserActiveChallenges(conn, userId);
        for (UserChallenge uc : challenges) {
            int delta = 0;
            if (uc.getTargetMetric() != null) {
                switch (uc.getTargetMetric()) {
                    case WORKOUT_COUNT:
                        delta = countDelta;
                        break;
                    case TOTAL_MINUTES:
                        delta = durationDelta;
                        break;
                    case CALORIES:
                        delta = caloriesDelta;
                        break;
                }
            }
            if (delta != 0) {
                challengeDAO.updateChallengeProgress(conn, userId, uc.getChallengeId(), delta);
            }
        }
    }

    @Override
    public boolean updateWorkout(int userId, int workoutId, String activityName, Integer categoryId, LocalDate workoutDate,
                                 Integer durationMinutes, WorkoutIntensity intensity, Integer caloriesBurned, String notes) {
        WorkoutIntensity resolvedIntensity = intensity != null ? intensity : WorkoutIntensity.MEDIUM;
        int finalCalories = resolveAndValidateCalories(
                activityName, categoryId, workoutDate, durationMinutes, resolvedIntensity, caloriesBurned);
        return inTransaction(userId, "Failed to update workout.", conn -> {
            Optional<Workout> existing = workoutDAO.findById(conn, workoutId);
            if (existing.isEmpty() || existing.get().getUserId() != userId) {
                return false;
            }

            Workout prev = existing.get();
            int prevDuration = prev.getDurationMinutes() != null ? prev.getDurationMinutes() : 0;
            int prevCalories = prev.getCaloriesBurned() != null ? prev.getCaloriesBurned() : 0;
            int durationDelta = durationMinutes - prevDuration;
            int caloriesDelta = finalCalories - prevCalories;

            Workout w = new Workout();
            w.setId(workoutId);
            w.setUserId(userId);
            w.setCategoryId(categoryId);
            w.setActivityName(activityName.trim());
            w.setWorkoutDate(workoutDate);
            w.setDurationMinutes(durationMinutes);
            w.setIntensity(resolvedIntensity);
            w.setCaloriesBurned(finalCalories);
            w.setNotes(notes != null ? notes.trim() : null);

            boolean updated = workoutDAO.update(conn, w);
            if (updated) {
                syncActiveGoals(conn, userId, 0, durationDelta, caloriesDelta);
                syncActiveChallenges(conn, userId, 0, durationDelta, caloriesDelta);
            }
            return updated;
        });
    }

    @Override
    public boolean deleteWorkout(int userId, int workoutId) {
        return inTransaction(userId, "Failed to delete workout.", conn -> {
            Optional<Workout> existing = workoutDAO.findById(conn, workoutId);
            if (existing.isEmpty() || existing.get().getUserId() != userId) {
                return false;
            }
            Workout prev = existing.get();
            boolean deleted = workoutDAO.deleteByIdAndUserId(conn, workoutId, userId);
            if (deleted) {
                int prevDuration = prev.getDurationMinutes() != null ? prev.getDurationMinutes() : 0;
                int prevCalories = prev.getCaloriesBurned() != null ? prev.getCaloriesBurned() : 0;
                syncActiveGoals(conn, userId, -1, -prevDuration, -prevCalories);
                syncActiveChallenges(conn, userId, -1, -prevDuration, -prevCalories);
            }
            return deleted;
        });
    }

    @Override
    public Optional<Workout> getOwnedWorkout(int userId, int workoutId) {
        Optional<Workout> opt = workoutDAO.findById(workoutId);
        if (opt.isPresent() && opt.get().getUserId() == userId) {
            return opt;
        }
        return Optional.empty();
    }

    @Override
    public List<Workout> searchWorkouts(int userId, String keyword, Integer categoryId, LocalDate startDate,
                                        LocalDate endDate, String sortBy, String sortOrder, int offset, int limit) {
        return workoutDAO.searchWorkouts(userId, keyword, categoryId, startDate, endDate, sortBy, sortOrder, offset, limit);
    }

    @Override
    public int countWorkouts(int userId, String keyword, Integer categoryId, LocalDate startDate, LocalDate endDate) {
        return workoutDAO.countWorkouts(userId, keyword, categoryId, startDate, endDate);
    }

    @Override
    public List<WorkoutCategory> getAllCategories() {
        return workoutDAO.findAllCategories();
    }
}
