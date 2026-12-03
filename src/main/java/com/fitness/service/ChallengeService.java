package com.fitness.service;

import com.fitness.model.ChallengeMetric;
import com.fitness.model.FitnessChallenge;
import com.fitness.model.UserChallenge;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

/**
 * Service layer coordinating member challenge participation and admin challenge lifecycle management.
 */
public interface ChallengeService {

    List<FitnessChallenge> listChallengesForMember(int userId, int offset, int limit);

    int countChallenges();

    List<UserChallenge> getMemberChallengeHistory(int userId);

    boolean joinChallenge(int userId, int challengeId);

    boolean leaveChallenge(int userId, int challengeId);

    List<FitnessChallenge> listAllChallenges();

    Optional<FitnessChallenge> getChallengeById(int challengeId);

    FitnessChallenge createChallenge(String title, String description, ChallengeMetric metric, int targetGoal,
                                     String badgeName, LocalDate startDate, LocalDate endDate, Integer createdBy);

    boolean updateChallenge(int challengeId, String title, String description, ChallengeMetric metric, int targetGoal,
                            String badgeName, LocalDate startDate, LocalDate endDate);

    boolean deleteChallenge(int challengeId);
}
