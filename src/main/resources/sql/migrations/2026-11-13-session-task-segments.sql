-- MANUAL MySQL migration: a SessionTask is a timed segment, not a unique session/task pair.
-- Back up, stop writers, inspect SHOW CREATE TABLE/SHOW INDEX, and rehearse on a restored copy.
-- DDL auto-commits. No real database has been migrated by adding this file.
-- Existing overlaps must be corrected manually; this script never deletes or retimes records.

DELIMITER //
CREATE PROCEDURE verify_session_task_segments()
BEGIN
 IF EXISTS (
   SELECT 1 FROM session_tasks st JOIN study_sessions s ON s.id=st.study_session_id
   JOIN study_dates d ON d.id=s.study_date_id JOIN tasks t ON t.id=st.task_id
   WHERE d.user_id<>t.user_id OR st.starting_time IS NULL
      OR st.starting_time<s.starting_time OR st.starting_time>UTC_TIMESTAMP(6)
      OR st.finishing_time<st.starting_time OR st.finishing_time>UTC_TIMESTAMP(6)
      OR (s.finishing_time IS NOT NULL AND
          (st.finishing_time IS NULL OR st.finishing_time>s.finishing_time))
 ) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Invalid segment ownership/interval; reconcile manually'; END IF;
 IF EXISTS (SELECT 1 FROM session_tasks WHERE finishing_time IS NULL
            GROUP BY study_session_id HAVING COUNT(*)>1)
 THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Multiple open segments; reconcile manually'; END IF;
 IF EXISTS (
   SELECT 1 FROM session_tasks a JOIN session_tasks b
     ON a.study_session_id=b.study_session_id AND a.id<b.id
   WHERE a.starting_time<COALESCE(b.finishing_time,UTC_TIMESTAMP(6))
     AND b.starting_time<COALESCE(a.finishing_time,UTC_TIMESTAMP(6))
 ) THEN SIGNAL SQLSTATE '45000' SET MESSAGE_TEXT='Overlapping task segments; reconcile manually'; END IF;
END//
DELIMITER ;
CALL verify_session_task_segments();
DROP PROCEDURE verify_session_task_segments;

-- STOP and review before executing any DDL below.
-- Ensure non-unique indexes support BOTH foreign keys before removing a composite unique key.
-- Add these only if SHOW INDEX shows no equivalent supporting index:
-- CREATE INDEX ix_session_tasks_session ON session_tasks(study_session_id);
-- CREATE INDEX ix_session_tasks_task ON session_tasks(task_id);

-- Return the exact DROP statements for old pair-uniqueness indexes, including generated names.
-- REVIEW and execute the returned statements manually. PRIMARY KEY(id) must remain.
SELECT CONCAT('ALTER TABLE `session_tasks` DROP INDEX `', REPLACE(index_name,'`','``'), '`;') AS reviewed_ddl
FROM information_schema.statistics
WHERE table_schema=DATABASE() AND table_name='session_tasks' AND non_unique=0
GROUP BY index_name
HAVING COUNT(*)=2 AND GROUP_CONCAT(column_name ORDER BY column_name)= 'study_session_id,task_id';

-- Removing @UniqueConstraint in Java does NOT remove a legacy MySQL index via ddl-auto=update.
-- After executing reviewed DDL, recheck SHOW INDEX FROM session_tasks and run integration tests.
-- Non-overlap is enforced by service validation under the per-user write lock.
