-- Reviewed local schema repair, authorized for frontend integration on 2026-11-13.
-- Back up first. Exact legacy names from SHOW CREATE TABLE; not an automatic migration.
-- Preserve all legacy column values. This script is intentionally not rerunnable.
-- Reconciles the live schema with existing Java mappings; changes no business rules.
ALTER TABLE study_sessions MODIFY start_time DATETIME(6) NULL;
ALTER TABLE session_tasks MODIFY accumulated_time DECIMAL(21,0) NULL;
-- Support the session FK independently before removing obsolete pair uniqueness.
CREATE INDEX ix_session_tasks_session ON session_tasks(study_session_id);
ALTER TABLE session_tasks DROP INDEX UK7oeyiwm45hbpulw5kdy00huvy;
-- Calendar dates are unique per user, not globally; existing composite key remains.
ALTER TABLE study_dates DROP INDEX UKk7y7nkbxgn2be5lurcdfn0i41;
-- Tasks belong to users and are linked through session_tasks in the current model.
-- Remove the obsolete cascading FK so session deletion cannot delete underlying tasks.
ALTER TABLE tasks DROP FOREIGN KEY FKht58hr5e4j7ehf42vclfwe92b;
ALTER TABLE tasks MODIFY study_session_id BIGINT NULL;
