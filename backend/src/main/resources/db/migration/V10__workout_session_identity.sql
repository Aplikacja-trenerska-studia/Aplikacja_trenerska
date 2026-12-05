-- Expand without NOT NULL/default so a previous application version can still write.
ALTER TABLE exercise_results ADD COLUMN session_id UUID;

-- Historical rows have no POST identity: preserve each identifiable user/time/plan/day group.
-- MIN over UUID text is portable between PostgreSQL (including hypertables) and H2.
UPDATE exercise_results result
SET session_id = CAST((
    SELECT MIN(CAST(candidate.id AS VARCHAR))
    FROM exercise_results candidate
    WHERE candidate.user_id = result.user_id
      AND candidate.time = result.time
      AND candidate.plan_name = result.plan_name
      AND candidate.day_name = result.day_name
) AS UUID);
