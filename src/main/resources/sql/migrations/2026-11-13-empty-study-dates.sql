-- One-time cleanup requested with the calendar/history feature.
-- Back up first. Run while application writes are stopped or user rows are locked.
-- The service now removes the empty source date whenever the last session is
-- deleted or moved. This statement repairs historical empty rows only.
-- Notes on an empty day are removed too, per the rule: no session => no StudyDate.
DELETE FROM study_dates
WHERE NOT EXISTS (SELECT 1 FROM study_sessions s WHERE s.study_date_id = study_dates.id);
