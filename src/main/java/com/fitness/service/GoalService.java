package com.fitness.service;

import com.fitness.model.FitnessGoal;
import com.fitness.model.GoalStatus;
import com.fitness.model.GoalType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Service layer managing personal fitness goals with ownership enforcement and server-side validation.
 */
public interface GoalService {

    List<FitnessGoal> getUserGoals(int userId, int offset, int limit);

    int countUserGoals(int userId);

    Optional<FitnessGoal> getOwnedGoal(int userId, int goalId);

    FitnessGoal createGoal(int userId, String title, GoalType goalType, BigDecimal targetValue,
                           String unit, LocalDate startDate, LocalDate targetDate);

    boolean updateGoal(int userId, int goalId, String title, BigDecimal targetValue, String unit,
                       LocalDate targetDate, GoalStatus status);

    boolean updateGoalProgress(int userId, int goalId, BigDecimal currentValue);

    boolean deleteGoal(int userId, int goalId);
}
