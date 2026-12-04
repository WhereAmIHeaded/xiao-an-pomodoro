-- MANUAL migration for existing timer tables, MySQL 8.4. NEVER run automatically.
-- Back up first. Stop all writers. DDL auto-commits: rehearse on a restored copy.
-- FIRST inspect SHOW CREATE TABLE for users/tasks/study_dates/study_sessions/session_tasks.
-- If study_dates already has `date`, SKIP this rename; if both columns exist, reconcile manually.
-- ALTER TABLE study_dates RENAME COLUMN local_date TO date;
-- Required ownership must be established from evidence BEFORE this script.
-- No fallback owner is assigned. Resolve duplicates manually, preserving their relationships.

DELIMITER //
CREATE PROCEDURE verify_timer_migration()
BEGIN
 IF EXISTS(SELECT 1 FROM study_dates WHERE user_id IS NULL)
 OR EXISTS(SELECT 1 FROM tasks WHERE user_id IS NULL)
 OR EXISTS(SELECT 1 FROM study_dates d LEFT JOIN users u ON u.id=d.user_id WHERE u.id IS NULL)
 OR EXISTS(SELECT 1 FROM tasks t LEFT JOIN users u ON u.id=t.user_id WHERE u.id IS NULL)
 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Unresolved ownership: stop migration'; END IF;
 IF EXISTS(SELECT 1 FROM study_dates GROUP BY user_id, date HAVING COUNT(*)>1)
 OR EXISTS(SELECT 1 FROM tasks GROUP BY user_id, BINARY TRIM(task_name) HAVING COUNT(*)>1)
 OR EXISTS(SELECT 1 FROM tasks WHERE CHAR_LENGTH(TRIM(task_name))=0)
 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Duplicate or blank day/task: manual reconciliation required'; END IF;
 IF EXISTS(SELECT 1 FROM study_sessions s JOIN study_dates d ON d.id=s.study_date_id
           WHERE s.finishing_time IS NULL GROUP BY d.user_id HAVING COUNT(*)>1)
 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Multiple unfinished sessions: manual reconciliation required'; END IF;
 IF EXISTS(SELECT 1 FROM session_tasks st JOIN study_sessions s ON s.id=st.study_session_id
           JOIN study_dates d ON d.id=s.study_date_id JOIN tasks t ON t.id=st.task_id WHERE d.user_id<>t.user_id)
 OR EXISTS(SELECT 1 FROM session_tasks GROUP BY study_session_id HAVING COUNT(*)>1)
 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Cross-owner or multi-task historical session requires manual reconciliation'; END IF;
 IF EXISTS(SELECT 1 FROM study_sessions WHERE starting_time IS NULL OR finishing_time<starting_time
     OR total_pausing_time IS NULL OR total_pausing_time<0
     OR (finishing_time IS NOT NULL AND (total_study_time IS NULL OR total_study_time<0)))
 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Invalid historical timing data: manual reconciliation required'; END IF;
END//
DELIMITER ;
CALL verify_timer_migration();
DROP PROCEDURE verify_timer_migration;

-- STOP HERE until the operator verifies the old numeric duration UNIT, precision, range,
-- finished study+pause = elapsed interval, and historical active-session status.
-- Hibernate Duration normally uses nanoseconds, but old application/schema data is NOT evidence.
-- The following assumes old numeric values have been VERIFIED as integral nanoseconds within BIGINT.
ALTER TABLE study_dates MODIFY my_rating_today VARCHAR(16) NULL;
-- Add only if equivalent unique keys do not already exist (inspect SHOW INDEX):
-- ALTER TABLE study_dates ADD CONSTRAINT uk_study_date_user_date UNIQUE(user_id, date);
UPDATE tasks SET task_name=TRIM(task_name);
ALTER TABLE tasks MODIFY task_name VARCHAR(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL;
-- Add only if equivalent user/name key does not already exist:
-- ALTER TABLE tasks ADD CONSTRAINT uk_task_user_name UNIQUE(user_id, task_name);
ALTER TABLE study_sessions ADD COLUMN paused_at DATETIME(6) NULL,
 MODIFY total_study_time BIGINT NULL, MODIFY total_pausing_time BIGINT NOT NULL DEFAULT 0;
ALTER TABLE session_tasks MODIFY total_study_time BIGINT NOT NULL DEFAULT 0,
 MODIFY total_pausing_time BIGINT NOT NULL DEFAULT 0;
-- Existing active sessions must be individually reconciled before accepting writes.
-- paused_at cannot be inferred from zero/null totals. Do not silently mark them as running.
-- After verified timing reconciliation, rebuild the seconds snapshot from ended sessions:
UPDATE users u LEFT JOIN (
 SELECT d.user_id, SUM(s.total_study_time DIV 1000000000) seconds
 FROM study_sessions s JOIN study_dates d ON d.id=s.study_date_id
 WHERE s.finishing_time IS NOT NULL GROUP BY d.user_id
) totals ON totals.user_id=u.id SET u.total_study_time=COALESCE(totals.seconds,0);
