package com.fitness.service;

import com.fitness.model.Workout;
import com.fitness.model.WorkoutCategory;
import com.fitness.model.WorkoutIntensity;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Service layer coordinating workout validation, calorie estimation, ownership verification,
 * and atomic persistence with automated goal/challenge progress updates.
 */
public interface WorkoutService {

    Workout createWorkout(int userId, String activityName, Integer categoryId, LocalDate workoutDate,
                          Integer durationMinutes, WorkoutIntensity intensity, Integer caloriesBurned, String notes);

    boolean updateWorkout(int userId, int workoutId, String activityName, Integer categoryId, LocalDate workoutDate,
                          Integer durationMinutes, WorkoutIntensity intensity, Integer caloriesBurned, String notes);

    boolean deleteWorkout(int userId, int workoutId);

    Optional<Workout> getOwnedWorkout(int userId, int workoutId);

    List<Workout> searchWorkouts(int userId, String keyword, Integer categoryId, LocalDate startDate, LocalDate endDate,
                                 String sortBy, String sortOrder, int offset, int limit);

    int countWorkouts(int userId, String keyword, Integer categoryId, LocalDate startDate, LocalDate endDate);

    List<WorkoutCategory> getAllCategories();

    int getMaxWorkoutDuration();
}
