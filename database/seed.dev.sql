-- =====================================================================
-- PulseFit - LOCAL DEVELOPMENT ONLY Seed Data
-- WARNING: NEVER run this file against a production database!
-- Contains predictable demo/test credentials for local classroom/dev testing.
-- =====================================================================

USE `fitness_tracker_db`;

-- Run baseline reference seed first (categories, challenges, settings)
-- Demo accounts (local dev only; replace or delete before sharing):
--   Admin demo hash corresponds to local dev test password
--   Member demo hash corresponds to local dev test password
INSERT INTO `users` (`id`, `full_name`, `email`, `password_hash`, `role`, `status`, `age`, `gender`, `weight_kg`, `height_cm`, `fitness_level`) VALUES
(1, 'System Administrator', 'admin@fitness.com', '$2a$12$c9lhq/rt1FvLB.nOyyatOu4hOQbRHz9sxp5OFnz/Keyq7x1RxwM/.', 'ADMIN', 'ACTIVE', 32, 'OTHER', 72.0, 175.0, 'ADVANCED'),
(2, 'John Doe', 'john@fitness.com', '$2a$12$SF3VcDj8F2ZZfO3A93lq8OqpZsNlFj2Le6Sh/pwimsNmtDkisBzky', 'USER', 'ACTIVE', 24, 'MALE', 78.5, 180.0, 'INTERMEDIATE'),
(3, 'Sarah Jenkins', 'sarah@fitness.com', '$2a$12$SF3VcDj8F2ZZfO3A93lq8OqpZsNlFj2Le6Sh/pwimsNmtDkisBzky', 'USER', 'ACTIVE', 28, 'FEMALE', 62.0, 168.0, 'BEGINNER')
ON DUPLICATE KEY UPDATE `full_name` = VALUES(`full_name`);

-- Sample Workouts for John Doe (user_id = 2) and Sarah (user_id = 3)
INSERT INTO `workouts` (`user_id`, `category_id`, `activity_name`, `workout_date`, `duration_minutes`, `intensity`, `calories_burned`, `notes`) VALUES
(2, 1, 'Morning 5K Park Run', DATE_SUB(CURDATE(), INTERVAL 6 DAY), 32, 'HIGH', 340, 'Paced at 6:24/km. Felt energetic throughout.'),
(2, 3, 'Chest & Triceps Hypertrophy', DATE_SUB(CURDATE(), INTERVAL 5 DAY), 50, 'HIGH', 380, 'Bench press 4x8 @ 75kg, Incline dumbbell press, Dips.'),
(2, 5, 'Recovery Vinyasa Flow', DATE_SUB(CURDATE(), INTERVAL 4 DAY), 30, 'LOW', 110, 'Focus on hip openers and hamstrings mobility.'),
(2, 6, 'Full-Body HIIT Circuit', DATE_SUB(CURDATE(), INTERVAL 3 DAY), 25, 'EXTREME', 320, 'Tabata intervals: burpees, kettlebell swings, box jumps.'),
(2, 2, 'Evening Lakeshore Ride', DATE_SUB(CURDATE(), INTERVAL 2 DAY), 45, 'MEDIUM', 390, 'Average speed 22 km/h. Great weather.'),
(2, 3, 'Back & Biceps Heavy Day', DATE_SUB(CURDATE(), INTERVAL 1 DAY), 55, 'HIGH', 410, 'Deadlifts 4x6 @ 110kg, Pull-ups 4x10, Barbell rows.'),
(2, 1, 'Interval Sprint Track Session', CURDATE(), 35, 'EXTREME', 420, '400m repeats with 90s walk recovery.'),
(3, 7, 'Brisk Morning Walk', DATE_SUB(CURDATE(), INTERVAL 4 DAY), 40, 'LOW', 170, 'Walked around neighborhood trail.'),
(3, 5, 'Beginner Yoga Sequence', DATE_SUB(CURDATE(), INTERVAL 2 DAY), 35, 'LOW', 130, 'Breathing exercises and foundational postures.'),
(3, 4, 'Freestyle Lap Swimming', CURDATE(), 30, 'MEDIUM', 260, '12 laps with short breaks between sets.');

-- Sample Fitness Goals
INSERT INTO `fitness_goals` (`user_id`, `title`, `goal_type`, `target_value`, `current_value`, `unit`, `start_date`, `target_date`, `status`) VALUES
(2, 'Monthly Workout Frequency', 'WORKOUT_COUNT', 20.00, 7.00, 'workouts', DATE_SUB(CURDATE(), INTERVAL 10 DAY), DATE_ADD(CURDATE(), INTERVAL 20 DAY), 'ACTIVE'),
(2, 'Burn 10,000 Calories', 'CALORIES_BURNED', 10000.00, 2370.00, 'kcal', DATE_SUB(CURDATE(), INTERVAL 10 DAY), DATE_ADD(CURDATE(), INTERVAL 20 DAY), 'ACTIVE'),
(2, 'Reach 75kg Target Bodyweight', 'WEIGHT_TARGET', 75.00, 78.50, 'kg', DATE_SUB(CURDATE(), INTERVAL 30 DAY), DATE_ADD(CURDATE(), INTERVAL 60 DAY), 'ACTIVE'),
(3, 'Exercise 12 Times This Month', 'WORKOUT_COUNT', 12.00, 3.00, 'workouts', DATE_SUB(CURDATE(), INTERVAL 5 DAY), DATE_ADD(CURDATE(), INTERVAL 25 DAY), 'ACTIVE');

-- Sample User Challenge Participation
INSERT INTO `user_challenges` (`user_id`, `challenge_id`, `joined_at`, `current_progress`, `status`) VALUES
(2, 1, DATE_SUB(CURDATE(), INTERVAL 8 DAY), 7, 'IN_PROGRESS'),
(2, 2, DATE_SUB(CURDATE(), INTERVAL 12 DAY), 272, 'IN_PROGRESS'),
(3, 1, DATE_SUB(CURDATE(), INTERVAL 3 DAY), 3, 'IN_PROGRESS')
ON DUPLICATE KEY UPDATE `current_progress` = VALUES(`current_progress`);

-- Sample Curated Fitness Content
INSERT INTO `fitness_content` (`title`, `content`, `category`, `author_id`, `status`) VALUES
('The Science of Progressive Overload', 'Progressive overload involves gradually increasing the weight, frequency, or number of repetitions in your strength training routine. This challenges your musculoskeletal system and stimulates sustained muscular adaptation, growth, and neurological efficiency. Ensure adequate 48-hour recovery between identical muscle group workouts.', 'WORKOUT', 1, 'APPROVED'),
('Optimal Hydration & Electrolyte Timing', 'Water regulates core temperature, lubricates joints, and transports nutrients to active muscles. During moderate-to-vigorous exercise exceeding 45 minutes, aim for 150-250 ml of fluid every 15-20 minutes, including trace sodium and potassium for sustained muscular contraction and cramp prevention.', 'NUTRITION', 1, 'APPROVED'),
('Sleep Hygiene and Muscular Recovery', 'Growth hormone secretion peaks during slow-wave non-REM deep sleep. Prioritize 7 to 9 hours of uninterrupted sleep in a cool, dark environment to accelerate muscle protein synthesis, restore glycogen stores, and manage cortisol levels.', 'RECOVERY', 1, 'APPROVED'),
('High-Protein Smoothie for Post-Workout Recovery', 'Blend 1 scoop whey or plant protein, 1 ripe banana, 200ml almond milk, and 1 tbsp chia seeds within 60 minutes after intense lifting to support muscle protein synthesis.', 'NUTRITION', 2, 'PENDING');
