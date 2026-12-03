-- =====================================================================
-- Migration V2: Non-Destructive Index & Constraint Upgrade
-- For existing deployments created prior to schema index/check fixes.
-- Review before executing against an existing production database;
-- skip any index statement that already exists in your instance.
-- =====================================================================

-- Composite query-path indexes
CREATE INDEX `idx_workouts_user_category_date` ON `workouts` (`user_id`, `category_id`, `workout_date`);
CREATE INDEX `idx_content_status_category` ON `fitness_content` (`status`, `category`);
CREATE INDEX `idx_content_author` ON `fitness_content` (`author_id`);
CREATE INDEX `idx_audit_user_created` ON `audit_logs` (`user_id`, `created_at`);
CREATE INDEX `idx_users_role_status` ON `users` (`role`, `status`);
