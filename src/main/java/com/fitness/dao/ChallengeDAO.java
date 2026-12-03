package com.fitness.dao;

import com.fitness.model.FitnessChallenge;
import com.fitness.model.UserChallenge;

import java.sql.Connection;
import java.util.List;

/**
 * Data Access Object interface for Fitness Challenges and User Participation.
 */
public interface ChallengeDAO extends GenericDAO<FitnessChallenge, Integer> {

    List<FitnessChallenge> findAllWithUserStatus(int userId);

    List<FitnessChallenge> findAllWithUserStatus(int userId, int offset, int limit);

    int countAllChallenges();

    List<UserChallenge> findUserActiveChallenges(int userId);

    List<UserChallenge> findUserActiveChallenges(Connection conn, int userId);

    List<UserChallenge> findUserChallengeHistory(int userId);

    boolean joinChallenge(int userId, int challengeId);

    boolean leaveChallenge(int userId, int challengeId);

    boolean updateChallengeProgress(int userId, int challengeId, int addedProgress);

    boolean updateChallengeProgress(Connection conn, int userId, int challengeId, int addedProgress);

    boolean isUserEnrolled(int userId, int challengeId);

    int countActiveChallenges();

    int countTotalParticipationsAllUsers();
}
