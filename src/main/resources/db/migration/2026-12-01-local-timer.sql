-- One-time migration from timestamp timer to completed duration records (MySQL 8+).
-- Stop the application and back up the schema before executing. Not run by Hibernate.
-- Durations already use BIGINT nanoseconds. Preserve completed snapshots and day metadata.
START TRANSACTION;
DELETE t FROM session_tasks t JOIN study_sessions s ON s.id=t.study_session_id WHERE s.finishing_time IS NULL;
DELETE FROM study_sessions WHERE finishing_time IS NULL;
CREATE TEMPORARY TABLE merged_task_time AS
 SELECT MIN(id) id,study_session_id,task_id,SUM(total_study_time) duration
 FROM session_tasks GROUP BY study_session_id,task_id;
DELETE t FROM session_tasks t JOIN merged_task_time m
 ON t.study_session_id=m.study_session_id AND t.task_id=m.task_id WHERE t.id<>m.id;
UPDATE session_tasks t JOIN merged_task_time m ON t.id=m.id SET t.total_study_time=m.duration;
DROP TEMPORARY TABLE merged_task_time;
UPDATE users u SET u.total_study_time=(
 SELECT COALESCE(SUM(FLOOR(s.total_study_time/1000000000)),0)
 FROM study_sessions s JOIN study_dates d ON d.id=s.study_date_id WHERE d.user_id=u.id);
COMMIT;
ALTER TABLE study_sessions ADD COLUMN submission_id VARCHAR(36) NULL,
 ADD CONSTRAINT uk_study_submission UNIQUE(submission_id),
 DROP COLUMN starting_time, DROP COLUMN finishing_time, DROP COLUMN paused_at, DROP COLUMN total_pausing_time;
ALTER TABLE session_tasks ADD CONSTRAINT uk_session_task UNIQUE(study_session_id,task_id),
 DROP COLUMN starting_time, DROP COLUMN finishing_time, DROP COLUMN total_pausing_time;
