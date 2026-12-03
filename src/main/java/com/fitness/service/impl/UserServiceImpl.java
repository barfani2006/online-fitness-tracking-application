package com.fitness.service.impl;

import com.fitness.dao.SettingDAO;
import com.fitness.dao.UserDAO;
import com.fitness.dao.impl.SettingDAOImpl;
import com.fitness.dao.impl.UserDAOImpl;
import com.fitness.exception.AuthenticationException;
import com.fitness.exception.ValidationException;
import com.fitness.model.FitnessLevel;
import com.fitness.model.Gender;
import com.fitness.model.User;
import com.fitness.model.UserRole;
import com.fitness.model.UserStatus;
import com.fitness.service.UserService;
import com.fitness.util.PasswordUtil;
import com.fitness.util.ValidationUtil;

import java.math.BigDecimal;
import java.util.Optional;

/**
 * Implementation of UserService centralizing authentication, registration policy, and account updates.
 */
public class UserServiceImpl implements UserService {

    private final UserDAO userDAO;
    private final SettingDAO settingDAO;

    public UserServiceImpl() {
        this(new UserDAOImpl(), new SettingDAOImpl());
    }

    public UserServiceImpl(UserDAO userDAO, SettingDAO settingDAO) {
        this.userDAO = userDAO;
        this.settingDAO = settingDAO;
    }

    @Override
    public boolean isRegistrationEnabled() {
        Optional<String> val = settingDAO.getSettingValue("app.registration.enabled");
        return val.map(v -> !"false".equalsIgnoreCase(v.trim())).orElse(true);
    }

    @Override
    public Optional<User> authenticate(String email, String plainPassword) {
        if (email == null || email.trim().isEmpty() || plainPassword == null || plainPassword.isEmpty()) {
            return Optional.empty();
        }
        Optional<User> userOpt = userDAO.findByEmail(email.trim());
        if (userOpt.isEmpty()) {
            return Optional.empty();
        }
        User user = userOpt.get();
        if (!PasswordUtil.checkPassword(plainPassword, user.getPasswordHash())) {
            return Optional.empty();
        }
        if (user.getStatus() != UserStatus.ACTIVE) {
            throw new AuthenticationException("Your account is currently deactivated. Please contact an administrator.", 403);
        }
        return Optional.of(user);
    }

    @Override
    public User registerMember(String fullName, String email, String password, String confirmPassword,
                               String ageStr, String genderStr, String fitnessLevelStr, String weightStr, String heightStr) {
        if (!isRegistrationEnabled()) {
            throw new ValidationException("Public registration is currently disabled by the site administrator.");
        }

        ValidationUtil.validateRegistration(fullName, email, password, confirmPassword);
        ValidationUtil.validateOptionalProfileFields(ageStr, genderStr, fitnessLevelStr, weightStr, heightStr);

        if (userDAO.emailExists(email)) {
            throw new ValidationException("Unable to complete registration with the provided details. Please verify your email or sign in.");
        }

        User user = new User();
        user.setFullName(fullName.trim());
        user.setEmail(email.trim().toLowerCase());
        user.setPasswordHash(PasswordUtil.hashPassword(password));
        user.setRole(UserRole.USER);
        user.setStatus(UserStatus.ACTIVE);
        applyOptionalProfileFields(user, ageStr, genderStr, fitnessLevelStr, weightStr, heightStr);

        return userDAO.save(user);
    }

    @Override
    public User updateProfile(int userId, String fullName, String ageStr, String genderStr,
                              String fitnessLevelStr, String weightStr, String heightStr) {
        ValidationUtil.validateProfileUpdate(fullName, ageStr, genderStr, fitnessLevelStr, weightStr, heightStr);

        User existing = userDAO.findById(userId)
                .orElseThrow(() -> new ValidationException("User account could not be found."));

        // Update a fresh copy so session state is never mutated before database persistence
        User updated = new User(existing.getId(), fullName.trim(), existing.getEmail(),
                existing.getPasswordHash(), existing.getRole());
        updated.setStatus(existing.getStatus());
        updated.setAge(existing.getAge());
        updated.setGender(existing.getGender());
        updated.setWeightKg(existing.getWeightKg());
        updated.setHeightCm(existing.getHeightCm());
        updated.setFitnessLevel(existing.getFitnessLevel());
        updated.setCreatedAt(existing.getCreatedAt());

        applyOptionalProfileFields(updated, ageStr, genderStr, fitnessLevelStr, weightStr, heightStr);
        userDAO.updateProfile(updated);

        return userDAO.findById(userId).orElse(updated);
    }

    private void applyOptionalProfileFields(User user, String ageStr, String genderStr,
                                            String fitnessLevelStr, String weightStr, String heightStr) {
        if (ageStr != null && !ageStr.trim().isEmpty()) {
            user.setAge(Integer.parseInt(ageStr.trim()));
        } else {
            user.setAge(null);
        }
        if (genderStr != null && !genderStr.trim().isEmpty()) {
            user.setGender(Gender.fromString(genderStr));
        }
        if (fitnessLevelStr != null && !fitnessLevelStr.trim().isEmpty()) {
            user.setFitnessLevel(FitnessLevel.fromString(fitnessLevelStr));
        }
        if (weightStr != null && !weightStr.trim().isEmpty()) {
            user.setWeightKg(new BigDecimal(weightStr.trim()));
        } else {
            user.setWeightKg(null);
        }
        if (heightStr != null && !heightStr.trim().isEmpty()) {
            user.setHeightCm(new BigDecimal(heightStr.trim()));
        } else {
            user.setHeightCm(null);
        }
    }

    @Override
    public void changePassword(int userId, String currentPassword, String newPassword, String confirmNewPassword) {
        User dbUser = userDAO.findById(userId)
                .orElseThrow(() -> new AuthenticationException("User account could not be verified."));

        if (currentPassword == null || !PasswordUtil.checkPassword(currentPassword, dbUser.getPasswordHash())) {
            throw new ValidationException("Current password does not match.");
        }
        if (!ValidationUtil.isValidPassword(newPassword)) {
            throw new ValidationException("New password must be at least 8 characters long and contain both letters and digits.");
        }
        if (confirmNewPassword == null || !confirmNewPassword.equals(newPassword)) {
            throw new ValidationException("New passwords do not match.");
        }
        if (PasswordUtil.checkPassword(newPassword, dbUser.getPasswordHash())) {
            throw new ValidationException("New password must differ from your current password.");
        }

        String newHash = PasswordUtil.hashPassword(newPassword);
        userDAO.updatePassword(userId, newHash);
    }

    @Override
    public Optional<User> findById(int userId) {
        return userDAO.findById(userId);
    }
}
