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

    @Override
    public Workout createWorkout(int userId, String activityName, Integer categoryId, LocalDate workoutDate,
                                 Integer durationMinutes, WorkoutIntensity intensity, Integer caloriesBurned, String notes) {
        WorkoutIntensity resolvedIntensity = intensity != null ? intensity : WorkoutIntensity.MEDIUM;
        Integer resolvedCalories = caloriesBurned;
        if (resolvedCalories == null && durationMinutes != null) {
            resolvedCalories = estimateCalories(categoryId, durationMinutes, resolvedIntensity);
        }

        int maxDuration = getMaxWorkoutDuration();
        ValidationUtil.validateWorkout(activityName, durationMinutes, resolvedCalories, workoutDate, maxDuration);

        Workout w = new Workout();
        w.setUserId(userId);
        w.setCategoryId(categoryId);
        w.setActivityName(activityName.trim());
        w.setWorkoutDate(workoutDate);
        w.setDurationMinutes(durationMinutes);
        w.setIntensity(resolvedIntensity);
        w.setCaloriesBurned(resolvedCalories);
        w.setNotes(notes != null ? notes.trim() : null);

        Connection conn = null;
        try {
            conn = connectionProvider.getConnection();
            conn.setAutoCommit(false);

            workoutDAO.save(conn, w);
            syncActiveGoals(conn, userId, durationMinutes, resolvedCalories);
            syncActiveChallenges(conn, userId, durationMinutes, resolvedCalories);

            conn.commit();
            return w;
        } catch (SQLException e) {
            DBConnectionManager.rollbackQuietly(conn);
            logger.error("Atomic transaction failed creating workout for user={}", userId, e);
            throw new DatabaseException("Failed to save workout.", e);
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

    private void syncActiveGoals(Connection conn, int userId, int durationMinutes, int caloriesBurned) {
        List<FitnessGoal> goals = goalDAO.findActiveByUserId(conn, userId);
        for (FitnessGoal g : goals) {
            BigDecimal increment = BigDecimal.ZERO;
            if (g.getGoalType() == GoalType.WORKOUT_COUNT) {
                increment = BigDecimal.ONE;
            } else if (g.getGoalType() == GoalType.TOTAL_DURATION) {
                increment = new BigDecimal(durationMinutes);
            } else if (g.getGoalType() == GoalType.CALORIES_BURNED) {
                increment = new BigDecimal(caloriesBurned);
            }

            if (increment.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal current = g.getCurrentValue() != null ? g.getCurrentValue() : BigDecimal.ZERO;
                BigDecimal newTotal = current.add(increment);
                GoalStatus newStatus = (newTotal.compareTo(g.getTargetValue()) >= 0) ? GoalStatus.COMPLETED : GoalStatus.ACTIVE;
                goalDAO.updateProgress(conn, g.getId(), userId, newTotal, newStatus);
            }
        }
    }

    private void syncActiveChallenges(Connection conn, int userId, int durationMinutes, int caloriesBurned) {
        List<UserChallenge> challenges = challengeDAO.findUserActiveChallenges(conn, userId);
        for (UserChallenge uc : challenges) {
            int addProgress = 0;
            if (uc.getTargetMetric() != null) {
                switch (uc.getTargetMetric()) {
                    case WORKOUT_COUNT:
                        addProgress = 1;
                        break;
                    case TOTAL_MINUTES:
                        addProgress = durationMinutes;
                        break;
                    case CALORIES:
                        addProgress = caloriesBurned;
                        break;
                }
            }
            if (addProgress > 0) {
                challengeDAO.updateChallengeProgress(conn, userId, uc.getChallengeId(), addProgress);
            }
        }
    }

    @Override
    public boolean updateWorkout(int userId, int workoutId, String activityName, Integer categoryId, LocalDate workoutDate,
                                 Integer durationMinutes, WorkoutIntensity intensity, Integer caloriesBurned, String notes) {
        Optional<Workout> existing = workoutDAO.findById(workoutId);
        if (existing.isEmpty() || existing.get().getUserId() != userId) {
            return false;
        }

        WorkoutIntensity resolvedIntensity = intensity != null ? intensity : WorkoutIntensity.MEDIUM;
        Integer resolvedCalories = caloriesBurned;
        if (resolvedCalories == null && durationMinutes != null) {
            resolvedCalories = estimateCalories(categoryId, durationMinutes, resolvedIntensity);
        }

        int maxDuration = getMaxWorkoutDuration();
        ValidationUtil.validateWorkout(activityName, durationMinutes, resolvedCalories, workoutDate, maxDuration);

        Workout w = existing.get();
        w.setCategoryId(categoryId);
        w.setActivityName(activityName.trim());
        w.setWorkoutDate(workoutDate);
        w.setDurationMinutes(durationMinutes);
        w.setIntensity(resolvedIntensity);
        w.setCaloriesBurned(resolvedCalories);
        w.setNotes(notes != null ? notes.trim() : null);

        return workoutDAO.update(w);
    }

    @Override
    public boolean deleteWorkout(int userId, int workoutId) {
        return workoutDAO.deleteByIdAndUserId(workoutId, userId);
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
