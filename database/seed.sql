-- =====================================================================
-- PulseFit - Baseline Production Reference Seed Data
-- SAFE FOR PRODUCTION: Contains ONLY workout categories and application
-- configuration defaults. Does NOT create any user or admin accounts.
--
-- For production administrator provisioning, insert an administrator row
-- manually with a freshly generated BCrypt hash (cost >= 12) or promote
-- a registered account directly in the database.
-- =====================================================================

-- 1. Core Workout Categories
INSERT INTO `workout_categories` (`id`, `name`, `description`, `met_value`, `icon_name`) VALUES
(1, 'Running', 'Outdoor jogging and endurance distance running', 8.50, 'running'),
(2, 'Cycling', 'Outdoor cycling, mountain biking, or stationary spin', 7.00, 'bicycle'),
(3, 'Strength Training', 'Resistance training, weightlifting, barbell & dumbbell exercises', 5.50, 'dumbbell'),
(4, 'Swimming', 'Freestyle, breaststroke laps for full-body aerobic conditioning', 7.50, 'swimming'),
(5, 'Yoga & Mobility', 'Hatha, Vinyasa yoga flows, core stability, and deep stretching', 3.00, 'spa'),
(6, 'HIIT', 'High-Intensity Interval Training with bursts of max aerobic effort', 9.50, 'bolt'),
(7, 'Walking', 'Brisk aerobic walking and hill climbs', 3.80, 'walking'),
(8, 'Pilates', 'Core-strengthening and postural realignment movements', 4.00, 'heart')
ON DUPLICATE KEY UPDATE `name` = VALUES(`name`), `description` = VALUES(`description`), `met_value` = VALUES(`met_value`);

-- 2. Default Community Challenges (no user dependency)
INSERT INTO `fitness_challenges` (`id`, `title`, `description`, `target_metric`, `target_goal`, `duration_days`, `badge_name`, `start_date`, `end_date`, `created_by`) VALUES
(1, '30-Day Consistency Streak', 'Log at least 20 workouts over 30 days to establish a durable training habit.', 'WORKOUT_COUNT', 20, 30, 'Iron Will Medal', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 30 DAY), NULL),
(2, '1,000 Minutes of Movement', 'Accumulate 1,000 total active exercise minutes to elevate cardiovascular endurance.', 'TOTAL_MINUTES', 1000, 30, 'Endurance Titan', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 30 DAY), NULL),
(3, '5,000 Calorie Burn Sprint', 'Burn 5,000 active calories through sustained cardio and strength sessions.', 'CALORIES', 5000, 14, 'Calorie Crusher', CURDATE(), DATE_ADD(CURDATE(), INTERVAL 14 DAY), NULL)
ON DUPLICATE KEY UPDATE `title` = VALUES(`title`);

-- 3. Default Application Settings
INSERT INTO `app_settings` (`setting_key`, `setting_value`, `description`) VALUES
('app.name', 'PulseFit Tracker', 'Application public brand title'),
('app.registration.enabled', 'true', 'Allow new public user signups'),
('app.maintenance.mode', 'false', 'Enable maintenance mode for general users'),
('app.max.workout.duration', '360', 'Maximum allowable single workout duration in minutes'),
('app.recommendations.engine', 'RULE_BASED', 'Active recommendation engine algorithm')
ON DUPLICATE KEY UPDATE `description` = VALUES(`description`);
