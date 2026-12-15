-- Tylko odczyt. Supabase SQL Editor; konto: uzytkownik@example.com.
BEGIN READ ONLY;
SET LOCAL search_path TO training_app, pg_catalog;

-- 1. Wszystkie szesc podsumowan dla kazdego zakresu dostepnego w interfejsie.
WITH target AS (SELECT id FROM users WHERE lower(email)='uzytkownik@example.com'),
sessions AS (
    SELECT session_id,time,plan_name,day_name,count(*) AS sets,sum(reps) AS reps,sum(reps*weight) AS volume
    FROM exercise_results WHERE user_id=(SELECT id FROM target)
    GROUP BY session_id,time,plan_name,day_name
), ranges AS (
    SELECT weeks,date_trunc('week',CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Warsaw')::date AS monday
    FROM (VALUES(4),(12),(26),(52)) r(weeks)
)
SELECT r.weeks,count(s.time) AS sessions,coalesce(sum(s.sets),0) AS sets,
       coalesce(sum(s.reps),0) AS reps,round(coalesce(sum(s.volume),0),2) AS volume_kg,
       count(DISTINCT date_trunc('week',s.time AT TIME ZONE 'Europe/Warsaw')) AS active_weeks,
       round(count(s.time)::numeric/r.weeks,1) AS average_sessions_per_week
FROM ranges r LEFT JOIN sessions s
  ON s.time>=((r.monday-(r.weeks-1)*7)::timestamp AT TIME ZONE 'Europe/Warsaw')
 AND s.time<((r.monday+7)::timestamp AT TIME ZONE 'Europe/Warsaw')
GROUP BY r.weeks ORDER BY r.weeks;

-- 2. Wykres 12 tygodni, lacznie z zerowym tygodniem przerwy.
WITH target AS (SELECT id FROM users WHERE lower(email)='uzytkownik@example.com'),
sessions AS (
    SELECT session_id,time,plan_name,day_name,count(*) AS sets,sum(reps) AS reps,sum(reps*weight) AS volume
    FROM exercise_results WHERE user_id=(SELECT id FROM target)
    GROUP BY session_id,time,plan_name,day_name
), weeks AS (
    SELECT (date_trunc('week',CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Warsaw')::date-offset_weeks*7) AS monday
    FROM generate_series(0,11) offset_weeks
)
SELECT w.monday,count(s.time) AS sessions,coalesce(sum(s.sets),0) AS sets,
       coalesce(sum(s.reps),0) AS reps,round(coalesce(sum(s.volume),0),2) AS volume_kg
FROM weeks w LEFT JOIN sessions s
  ON s.time>=(w.monday::timestamp AT TIME ZONE 'Europe/Warsaw')
 AND s.time<((w.monday+7)::timestamp AT TIME ZONE 'Europe/Warsaw')
GROUP BY w.monday ORDER BY w.monday;

-- 3. Wszystkie rekordy wraz z datami. 0kg: brak rekordu ciezaru/1RM, jest rekord powtorzen.
WITH base AS (
    SELECT r.*,CASE WHEN weight>0 THEN round(CASE WHEN reps=1 THEN weight ELSE weight*(30+reps)/30 END,2) END AS epley
    FROM exercise_results r JOIN users u ON u.id=r.user_id WHERE lower(u.email)='uzytkownik@example.com'
), ranked AS (
    SELECT *,row_number() OVER(PARTITION BY exercise_id ORDER BY weight DESC,reps DESC,time,id) AS weight_rank,
        row_number() OVER(PARTITION BY exercise_id ORDER BY epley DESC NULLS LAST,time,id) AS epley_rank,
        row_number() OVER(PARTITION BY exercise_id ORDER BY reps DESC,time,id) AS reps_rank,
        row_number() OVER(PARTITION BY exercise_id ORDER BY time DESC,id DESC) AS last_rank
    FROM base
), totals AS (
    SELECT exercise_id,count(*) AS total_sets,max(time) AS last_performed_at FROM base GROUP BY exercise_id
)
SELECT last.exercise_id,last.exercise_name,
       CASE WHEN heaviest.weight>0 THEN heaviest.weight END AS max_weight_kg,
       CASE WHEN heaviest.weight>0 THEN heaviest.reps END AS max_weight_reps,
       CASE WHEN heaviest.weight>0 THEN heaviest.time END AS max_weight_at,
       strongest.epley AS estimated_one_rep_max_kg,
       CASE WHEN strongest.epley IS NOT NULL THEN strongest.time END AS estimated_one_rep_max_at,
       repetitions.reps AS max_reps,repetitions.time AS max_reps_at,t.total_sets,t.last_performed_at
FROM totals t JOIN ranked last ON last.exercise_id=t.exercise_id AND last.last_rank=1
JOIN ranked heaviest ON heaviest.exercise_id=t.exercise_id AND heaviest.weight_rank=1
JOIN ranked strongest ON strongest.exercise_id=t.exercise_id AND strongest.epley_rank=1
JOIN ranked repetitions ON repetitions.exercise_id=t.exercise_id AND repetitions.reps_rank=1
ORDER BY last.exercise_name;

-- 4. Dane wszystkich szesciu wykresow pomiarow (NULL obwodow jest zamierzony).
SELECT m.time,m.weight_kg,m.chest_cm,m.waist_cm,m.hips_cm,m.arm_cm,m.thigh_cm
FROM body_metrics m JOIN users u ON u.id=m.user_id WHERE lower(u.email)='uzytkownik@example.com'
ORDER BY m.time;

-- 5. Wlasnosc planow, zaakceptowana grupa, zaproszenie i przypisanie kopii planu.
SELECT p.id,p.name,p.is_shared,count(DISTINCT d.id) AS days,count(pe.id) AS exercise_positions
FROM workout_plans p JOIN users u ON u.id=p.owner_id
LEFT JOIN plan_days d ON d.plan_id=p.id LEFT JOIN plan_exercises pe ON pe.plan_day_id=d.id
WHERE lower(u.email)='uzytkownik@example.com' GROUP BY p.id ORDER BY p.created_at DESC,p.id DESC;
SELECT g.id,g.name,trainer.email AS trainer_email,m.status,m.invited_at,m.accepted_at,
       a.source_plan_id,a.copied_plan_id,a.plan_name,a.assigned_at
FROM group_members m JOIN users u ON u.id=m.user_id
JOIN training_groups g ON g.id=m.group_id JOIN users trainer ON trainer.id=g.trainer_id
LEFT JOIN plan_assignments a ON a.group_id=m.group_id AND a.user_id=m.user_id
WHERE lower(u.email)='uzytkownik@example.com' ORDER BY g.id;

-- 6. Kalendarz; przypomnienia w aplikacji wynikaja z dat i completed_at.
SELECT s.scheduled_date,s.plan_name,s.day_name,s.note,s.completed_at,
       CASE WHEN s.completed_at IS NOT NULL THEN 'Wykonany'
            WHEN s.scheduled_date<(CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Warsaw')::date THEN 'Zaległy'
            ELSE 'Zaplanowany' END AS status
FROM scheduled_workouts s JOIN users u ON u.id=s.user_id WHERE lower(u.email)='uzytkownik@example.com'
ORDER BY s.scheduled_date,s.id;
COMMIT;
