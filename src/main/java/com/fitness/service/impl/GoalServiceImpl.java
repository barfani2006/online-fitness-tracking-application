package com.fitness.service.impl;

import com.fitness.dao.GoalDAO;
import com.fitness.dao.impl.GoalDAOImpl;
import com.fitness.exception.ValidationException;
import com.fitness.model.FitnessGoal;
import com.fitness.model.GoalStatus;
import com.fitness.model.GoalType;
import com.fitness.service.GoalService;
import com.fitness.util.ValidationUtil;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Implementation of GoalService enforcing validation and per-user data isolation.
 */
public class GoalServiceImpl implements GoalService {

    private final GoalDAO goalDAO;

    public GoalServiceImpl() {
        this(new GoalDAOImpl());
    }

    public GoalServiceImpl(GoalDAO goalDAO) {
        this.goalDAO = goalDAO;
    }

    @Override
    public List<FitnessGoal> getUserGoals(int userId, int offset, int limit) {
        return goalDAO.findByUserId(userId, offset, limit);
    }

    @Override
    public int countUserGoals(int userId) {
        return goalDAO.countByUserId(userId);
    }

    @Override
    public Optional<FitnessGoal> getOwnedGoal(int userId, int goalId) {
        Optional<FitnessGoal> opt = goalDAO.findById(goalId);
        if (opt.isPresent() && opt.get().getUserId() == userId) {
            return opt;
        }
        return Optional.empty();
    }

    @Override
    public FitnessGoal createGoal(int userId, String title, GoalType goalType, BigDecimal targetValue,
                                  String unit, LocalDate startDate, LocalDate targetDate) {
        ValidationUtil.validateGoal(title, targetValue, targetDate);

        LocalDate resolvedStart = startDate != null ? startDate : LocalDate.now();
        if (targetDate.isBefore(resolvedStart)) {
            throw new ValidationException("Target date must be on or after the start date.");
        }

        GoalType resolvedType = goalType != null ? goalType : GoalType.WORKOUT_COUNT;
        String resolvedUnit = (unit == null || unit.trim().isEmpty()) ? resolvedType.getDefaultUnit() : unit.trim();
        if (resolvedUnit.length() > 30) {
            throw new ValidationException("Unit cannot exceed 30 characters.");
        }

        FitnessGoal goal = new FitnessGoal();
        goal.setUserId(userId);
        goal.setTitle(title.trim());
        goal.setGoalType(resolvedType);
        goal.setTargetValue(targetValue);
        goal.setCurrentValue(BigDecimal.ZERO);
        goal.setUnit(resolvedUnit);
        goal.setStartDate(resolvedStart);
        goal.setTargetDate(targetDate);
        goal.setStatus(GoalStatus.ACTIVE);

        return goalDAO.save(goal);
    }

    @Override
    public boolean updateGoal(int userId, int goalId, String title, BigDecimal targetValue, String unit,
                              LocalDate targetDate, GoalStatus status) {
        Optional<FitnessGoal> existingOpt = goalDAO.findById(goalId);
        if (existingOpt.isEmpty() || existingOpt.get().getUserId() != userId) {
            return false;
        }

        ValidationUtil.validateGoal(title, targetValue, targetDate);
        FitnessGoal g = existingOpt.get();
        g.setTitle(title.trim());
        g.setTargetValue(targetValue);
        if (unit != null && !unit.trim().isEmpty()) {
            if (unit.trim().length() > 30) {
                throw new ValidationException("Unit cannot exceed 30 characters.");
            }
            g.setUnit(unit.trim());
        }
        g.setTargetDate(targetDate);
        if (status != null) {
            g.setStatus(status);
        } else if (g.getCurrentValue() != null && g.getCurrentValue().compareTo(targetValue) >= 0) {
            g.setStatus(GoalStatus.COMPLETED);
        }

        return goalDAO.update(g);
    }

    @Override
    public boolean updateGoalProgress(int userId, int goalId, BigDecimal currentValue) {
        ValidationUtil.validateGoalProgress(currentValue);
        Optional<FitnessGoal> existingOpt = goalDAO.findById(goalId);
        if (existingOpt.isEmpty() || existingOpt.get().getUserId() != userId) {
            return false;
        }
        FitnessGoal g = existingOpt.get();
        GoalStatus newStatus = (currentValue.compareTo(g.getTargetValue()) >= 0) ? GoalStatus.COMPLETED : GoalStatus.ACTIVE;
        return goalDAO.updateProgress(goalId, userId, currentValue, newStatus);
    }

    @Override
    public boolean deleteGoal(int userId, int goalId) {
        return goalDAO.deleteByIdAndUserId(goalId, userId);
    }
}
