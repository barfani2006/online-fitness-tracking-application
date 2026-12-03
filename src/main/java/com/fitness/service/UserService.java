package com.fitness.service;

import com.fitness.model.User;

import java.util.Optional;

/**
 * Service layer coordinating authentication, registration policy enforcement, profile updates, and password rotation.
 */
public interface UserService {

    boolean isRegistrationEnabled();

    Optional<User> authenticate(String email, String plainPassword);

    User registerMember(String fullName, String email, String password, String confirmPassword,
                        String ageStr, String genderStr, String fitnessLevelStr, String weightStr, String heightStr);

    User updateProfile(int userId, String fullName, String ageStr, String genderStr,
                       String fitnessLevelStr, String weightStr, String heightStr);

    void changePassword(int userId, String currentPassword, String newPassword, String confirmNewPassword);

    Optional<User> findById(int userId);
}
