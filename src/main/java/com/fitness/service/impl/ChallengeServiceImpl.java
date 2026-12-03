package com.fitness.service.impl;

import com.fitness.dao.ChallengeDAO;
import com.fitness.dao.impl.ChallengeDAOImpl;
import com.fitness.exception.ValidationException;
import com.fitness.model.ChallengeMetric;
import com.fitness.model.FitnessChallenge;
import com.fitness.model.UserChallenge;
import com.fitness.service.ChallengeService;
import com.fitness.util.ValidationUtil;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

/**
 * Implementation of ChallengeService handling member enrollment and admin challenge management.
 */
public class ChallengeServiceImpl implements ChallengeService {

    private final ChallengeDAO challengeDAO;

    public ChallengeServiceImpl() {
        this(new ChallengeDAOImpl());
    }

    public ChallengeServiceImpl(ChallengeDAO challengeDAO) {
        this.challengeDAO = challengeDAO;
    }

    @Override
    public List<FitnessChallenge> listChallengesForMember(int userId, int offset, int limit) {
        return challengeDAO.findAllWithUserStatus(userId, offset, limit);
    }

    @Override
    public int countChallenges() {
        return challengeDAO.countAllChallenges();
    }

    @Override
    public List<UserChallenge> getMemberChallengeHistory(int userId) {
        return challengeDAO.findUserChallengeHistory(userId);
    }

    @Override
    public boolean joinChallenge(int userId, int challengeId) {
        Optional<FitnessChallenge> challengeOpt = challengeDAO.findById(challengeId);
        if (challengeOpt.isEmpty()) {
            throw new ValidationException("Selected challenge does not exist.");
        }
        if (!challengeOpt.get().isActive()) {
            throw new ValidationException("Cannot join a challenge outside its active window.");
        }
        if (challengeDAO.isUserEnrolled(userId, challengeId)) {
            return false;
        }
        return challengeDAO.joinChallenge(userId, challengeId);
    }

    @Override
    public boolean leaveChallenge(int userId, int challengeId) {
        return challengeDAO.leaveChallenge(userId, challengeId);
    }

    @Override
    public List<FitnessChallenge> listAllChallenges() {
        return challengeDAO.findAll();
    }

    @Override
    public Optional<FitnessChallenge> getChallengeById(int challengeId) {
        return challengeDAO.findById(challengeId);
    }

    @Override
    public FitnessChallenge createChallenge(String title, String description, ChallengeMetric metric, int targetGoal,
                                            String badgeName, LocalDate startDate, LocalDate endDate, Integer createdBy) {
        ValidationUtil.validateChallenge(title, description, targetGoal, badgeName, startDate, endDate);
        int durationDays = (int) Math.max(1, ChronoUnit.DAYS.between(startDate, endDate) + 1);

        FitnessChallenge challenge = new FitnessChallenge();
        challenge.setTitle(title.trim());
        challenge.setDescription(description.trim());
        challenge.setTargetMetric(metric != null ? metric : ChallengeMetric.WORKOUT_COUNT);
        challenge.setTargetGoal(targetGoal);
        challenge.setDurationDays(durationDays);
        challenge.setBadgeName(badgeName.trim());
        challenge.setStartDate(startDate);
        challenge.setEndDate(endDate);
        challenge.setCreatedBy(createdBy);

        return challengeDAO.save(challenge);
    }

    @Override
    public boolean updateChallenge(int challengeId, String title, String description, ChallengeMetric metric,
                                   int targetGoal, String badgeName, LocalDate startDate, LocalDate endDate) {
        Optional<FitnessChallenge> existingOpt = challengeDAO.findById(challengeId);
        if (existingOpt.isEmpty()) {
            return false;
        }
        ValidationUtil.validateChallenge(title, description, targetGoal, badgeName, startDate, endDate);
        int durationDays = (int) Math.max(1, ChronoUnit.DAYS.between(startDate, endDate) + 1);

        FitnessChallenge c = existingOpt.get();
        c.setTitle(title.trim());
        c.setDescription(description.trim());
        c.setTargetMetric(metric != null ? metric : ChallengeMetric.WORKOUT_COUNT);
        c.setTargetGoal(targetGoal);
        c.setDurationDays(durationDays);
        c.setBadgeName(badgeName.trim());
        c.setStartDate(startDate);
        c.setEndDate(endDate);

        return challengeDAO.update(c);
    }

    @Override
    public boolean deleteChallenge(int challengeId) {
        return challengeDAO.deleteById(challengeId);
    }
}
