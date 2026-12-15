-- Supabase SQL Editor: uruchom CALY plik, lacznie z BEGIN i COMMIT.
-- Wymaga V10 i istniejacych aktywnych kont USER oraz TRAINER.
-- Dodaje dane; nie zmienia hasel, rol ani dotychczasowych rekordow.
-- Najpierw wykonaj i sprawdz kopie bazy. To skrypt operatora, NIE migracja Flyway.
BEGIN;
SET LOCAL search_path TO training_app, pg_catalog;
SET LOCAL lock_timeout TO '10s';
SET LOCAL statement_timeout TO '60s';

CREATE TEMP TABLE _sample_context ON COMMIT DROP AS
SELECT 'uzytkownik@example.com'::text AS user_email,
       'trener@example.com'::text AS trainer_email,
       NULL::bigint AS user_id, NULL::bigint AS trainer_id,
       CURRENT_TIMESTAMP AS run_time,
       (CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Warsaw')::date AS today,
       date_trunc('week', CURRENT_TIMESTAMP AT TIME ZONE 'Europe/Warsaw')::date - 105 AS first_monday;

CREATE TEMP TABLE _sample_plans (
    key text PRIMARY KEY, id bigint NOT NULL, owner_id bigint NOT NULL
) ON COMMIT DROP;
CREATE TEMP TABLE _sample_groups (key text PRIMARY KEY, id bigint NOT NULL) ON COMMIT DROP;
CREATE TEMP TABLE _sample_exercises (
    kind text, day_index integer, position integer, name text,
    sets integer, reps integer, base_kg numeric, step_kg numeric,
    exercise_id bigint,
    PRIMARY KEY (kind, day_index, position)
) ON COMMIT DROP;

-- 18 pozycji treningow silowych, wszystkie 12 grup miesniowych.
INSERT INTO _sample_exercises VALUES
('main',0,0,'Wyciskanie sztangi na ławce poziomej',3,8,45,1.5,NULL),
('main',0,1,'Wiosłowanie sztangą w opadzie',3,10,35,1.5,NULL),
('main',0,2,'Wyciskanie hantli nad głowę',3,10,12,0.5,NULL),
('main',0,3,'Przysiad ze sztangą na plecach',3,8,55,2,NULL),
('main',0,4,'Uginanie ramion ze sztangą',3,10,18,0.5,NULL),
('main',0,5,'Dead bug',3,12,0,0,NULL),
('main',1,0,'Hip thrust ze sztangą',3,10,60,2,NULL),
('main',1,1,'Martwy ciąg rumuński z hantlami',3,10,20,1,NULL),
('main',1,2,'Wspięcia na palce na maszynie stojąc',3,12,40,1.5,NULL),
('main',1,3,'Prostowanie ramion na wyciągu górnym',3,12,15,0.75,NULL),
('main',1,4,'Uginanie nadgarstków z hantlami podchwytem',3,15,6,0.25,NULL),
('main',1,5,'Wymach kettlebell oburącz',3,15,12,0.5,NULL),
('main',2,0,'Wyciskanie sztangi na ławce poziomej',3,8,45,1.5,NULL),
('main',2,1,'Ściąganie drążka wyciągu górnego',3,10,35,1,NULL),
('main',2,2,'Unoszenie hantli bokiem',3,12,5,0.25,NULL),
('main',2,3,'Prostowanie nóg na maszynie',3,12,25,1,NULL),
('main',2,4,'Unoszenie kolan w zwisie',3,10,0,0,NULL),
('main',2,5,'Uginanie ramion z hantlami chwytem młotkowym',3,12,8,0.5,NULL),
('home',0,0,'Pompki klasyczne',2,12,0,0,NULL),
('home',0,1,'Przysiad z masą ciała',2,16,0,0,NULL),
('home',0,2,'Most biodrowy',2,15,0,0,NULL),
('home',0,3,'Dead bug',2,12,0,0,NULL),
('home',0,4,'Burpee bez pompki',2,10,0,0,NULL),
('home',1,0,'Pompki w pozycji pike',2,10,0,0,NULL),
('home',1,1,'Wiosłowanie gumą w siadzie',2,14,0,0,NULL),
('home',1,2,'Uginanie ramion z gumą',2,14,0,0,NULL),
('home',1,3,'Zakroki z masą ciała',2,12,0,0,NULL),
('home',1,4,'Przyciąganie kolan w podporze mountain climber',2,20,0,0,NULL);

DO $preflight$
DECLARE c record; item record; total integer;
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.columns
        WHERE table_schema='training_app' AND table_name='exercise_results' AND column_name='session_id') THEN
        RAISE EXCEPTION 'Wymagana migracja V10 (exercise_results.session_id).';
    END IF;
    SELECT * INTO c FROM _sample_context;
    IF c.today NOT BETWEEN DATE '2001-01-01' AND DATE '2100-01-01' THEN
        RAISE EXCEPTION 'Sprawdz zegar serwera przed uruchomieniem.';
    END IF;
    -- Ta sama kolejnosc blokad co operacje na wlascicielach w backendzie.
    PERFORM id FROM users WHERE lower(email) IN (c.user_email,c.trainer_email) ORDER BY id FOR UPDATE;
    SELECT count(*) INTO total FROM users WHERE lower(email)=c.user_email;
    IF total<>1 THEN RAISE EXCEPTION 'Wymagane jedno konto: %',c.user_email; END IF;
    SELECT count(*) INTO total FROM users WHERE lower(email)=c.trainer_email;
    IF total<>1 THEN RAISE EXCEPTION 'Wymagane jedno konto: %',c.trainer_email; END IF;
    UPDATE _sample_context SET
        user_id=(SELECT id FROM users WHERE lower(email)=c.user_email AND role='USER' AND enabled AND NOT blocked),
        trainer_id=(SELECT id FROM users WHERE lower(email)=c.trainer_email AND role='TRAINER' AND enabled AND NOT blocked);
    SELECT * INTO c FROM _sample_context;
    IF c.user_id IS NULL OR c.trainer_id IS NULL OR c.user_id=c.trainer_id THEN
        RAISE EXCEPTION 'Wymagane rozne aktywne, nieblokowane konta USER i TRAINER.';
    END IF;
    IF (SELECT count(*) FROM training_groups WHERE trainer_id=c.trainer_id)>48 THEN
        RAISE EXCEPTION 'Brak miejsca na dwie grupy: limit aplikacji wynosi 50 grup na trenera.';
    END IF;
    IF EXISTS (SELECT 1 FROM workout_plans WHERE owner_id IN (c.user_id,c.trainer_id)
        AND name IN ('Siła i kondycja — FBW','Sprawność i mobilność w domu','Rozwój siły — plan trenera'))
       OR EXISTS (SELECT 1 FROM body_metrics WHERE user_id=c.user_id
           AND id=md5('fit-sample-v1:'||c.user_id||':metric:0')::uuid)
       OR EXISTS (SELECT 1 FROM training_groups WHERE trainer_id=c.trainer_id
           AND name IN ('Trening siłowy — podopieczni','Kondycja i mobilność')) THEN
        RAISE EXCEPTION 'Zestaw lub kolidujace nazwy juz istnieja. Nie dodano kolejnej kopii danych.';
    END IF;
    FOR item IN SELECT DISTINCT name FROM _sample_exercises LOOP
        SELECT count(*) INTO total FROM exercises WHERE name=item.name AND created_by IS NULL;
        IF total<>1 THEN RAISE EXCEPTION 'W katalogu musi byc dokladnie jedno wspolne cwiczenie: %',item.name; END IF;
    END LOOP;
    UPDATE _sample_exercises s SET exercise_id=e.id FROM exercises e WHERE e.name=s.name AND e.created_by IS NULL;
    -- Pelna historia musi miescic sie w limicie frontendowego API (2000 serii / 500 pomiarow).
    IF (SELECT count(*) FROM exercise_results WHERE user_id=c.user_id)>1100
       OR (SELECT count(*) FROM body_metrics WHERE user_id=c.user_id)>470 THEN
        RAISE EXCEPTION 'Konto ma zbyt duzo historii, aby caly zestaw miescil sie w limitach API.';
    END IF;
END $preflight$;

DO $plans$
DECLARE c record; p bigint; source_id bigint; copy_id bigint; g bigint; d bigint; k text; day_no integer;
BEGIN
    SELECT * INTO c FROM _sample_context;
    INSERT INTO workout_plans(owner_id,name,description,created_at)
    VALUES(c.user_id,'Siła i kondycja — FBW',
        'Trzy treningi całego ciała w tygodniu. Obciążenie dobieraj tak, aby zachować poprawną technikę.',
        (c.first_monday-1+TIME '12:00') AT TIME ZONE 'Europe/Warsaw') RETURNING id INTO p;
    INSERT INTO _sample_plans VALUES('legacy',p,c.user_id);
    INSERT INTO workout_plans(owner_id,name,description,is_shared,share_token,created_at)
    VALUES(c.user_id,'Sprawność i mobilność w domu',
        'Dwa zestawy do wykonania w domu. Masa ciała i gumy oporowe, bez zapisywanego obciążenia zewnętrznego.',TRUE,
        translate(rtrim(encode(sha256(convert_to(gen_random_uuid()::text||gen_random_uuid()::text,'UTF8')),'base64'),'='),'+/','-_'),
        (c.first_monday+14+TIME '12:00') AT TIME ZONE 'Europe/Warsaw') RETURNING id INTO p;
    INSERT INTO _sample_plans VALUES('home',p,c.user_id);
    INSERT INTO workout_plans(owner_id,name,description,created_at)
    VALUES(c.trainer_id,'Rozwój siły — plan trenera',
        'Plan przypisany podopiecznemu: trzy dni, stopniowy wzrost obciążeń i lżejszy tydzień regeneracyjny.',
        (c.first_monday+54+TIME '12:00') AT TIME ZONE 'Europe/Warsaw') RETURNING id INTO source_id;
    INSERT INTO _sample_plans VALUES('source',source_id,c.trainer_id);
    INSERT INTO workout_plans(owner_id,name,description,created_at)
    SELECT c.user_id,name,description,(c.first_monday+56+TIME '09:00') AT TIME ZONE 'Europe/Warsaw'
    FROM workout_plans WHERE id=source_id RETURNING id INTO copy_id;
    INSERT INTO _sample_plans VALUES('assigned',copy_id,c.user_id);

    FOREACH k IN ARRAY ARRAY['legacy','source','assigned','home'] LOOP
        SELECT id INTO p FROM _sample_plans WHERE key=k;
        FOR day_no IN 0..(CASE WHEN k='home' THEN 1 ELSE 2 END) LOOP
            INSERT INTO plan_days(plan_id,day_index,name) VALUES(p,day_no,
                CASE WHEN k='home' THEN (ARRAY['Dom A — całe ciało','Dom B — stabilizacja'])[day_no+1]
                     ELSE (ARRAY['A — siła i technika','B — biodra i akcesoria','C — objętość i kontrola'])[day_no+1] END)
            RETURNING id INTO d;
            INSERT INTO plan_exercises(plan_day_id,exercise_id,sets,reps,weight,order_index)
            SELECT d,exercise_id,sets,reps,
                CASE WHEN base_kg=0 THEN 0 ELSE round((base_kg+step_kg*(CASE WHEN k='legacy' THEN 7 ELSE 15 END))/2.5)*2.5 END,
                position FROM _sample_exercises
            WHERE kind=(CASE WHEN k='home' THEN 'home' ELSE 'main' END) AND day_index=day_no;
        END LOOP;
    END LOOP;
    INSERT INTO training_groups(trainer_id,name,created_at)
    VALUES(c.trainer_id,'Trening siłowy — podopieczni',
        (c.first_monday+54+TIME '08:00') AT TIME ZONE 'Europe/Warsaw') RETURNING id INTO g;
    INSERT INTO _sample_groups VALUES('accepted',g);
    INSERT INTO group_members(group_id,user_id,status,invited_at,accepted_at)
    VALUES(g,c.user_id,'ACCEPTED',
        (c.first_monday+54+TIME '09:00') AT TIME ZONE 'Europe/Warsaw',
        (c.first_monday+55+TIME '10:00') AT TIME ZONE 'Europe/Warsaw');
    INSERT INTO plan_assignments(group_id,user_id,source_plan_id,copied_plan_id,assigned_by,plan_name,assigned_at)
    SELECT g,c.user_id,source_id,copy_id,c.trainer_id,name,
        (c.first_monday+56+TIME '09:00') AT TIME ZONE 'Europe/Warsaw' FROM workout_plans WHERE id=source_id;
    INSERT INTO training_groups(trainer_id,name,created_at)
    VALUES(c.trainer_id,'Kondycja i mobilność',
        (c.today-3+TIME '12:00') AT TIME ZONE 'Europe/Warsaw') RETURNING id INTO g;
    INSERT INTO _sample_groups VALUES('pending',g);
    INSERT INTO group_members(group_id,user_id,status,invited_at,accepted_at)
    VALUES(g,c.user_id,'PENDING',(c.today-2+TIME '12:00') AT TIME ZONE 'Europe/Warsaw',NULL);
END $plans$;

CREATE TEMP TABLE _sample_sessions (
    key text PRIMARY KEY, session_id uuid NOT NULL, plan_key text NOT NULL,
    kind text NOT NULL, week_no integer NOT NULL, day_index integer NOT NULL,
    time timestamptz NOT NULL
) ON COMMIT DROP;
-- 16 tygodni: poniedzialek/sroda/piatek, tydzien przerwy, dwa lzejsze tygodnie.
INSERT INTO _sample_sessions
SELECT 'main:'||w||':'||d,
       md5('fit-sample-v1:'||c.user_id||':main:'||w||':'||d)::uuid,
       CASE WHEN w<8 THEN 'legacy' ELSE 'assigned' END,'main',w,d,
       least((c.first_monday+w*7+d*2+TIME '18:00') AT TIME ZONE 'Europe/Warsaw',c.run_time)
FROM _sample_context c CROSS JOIN generate_series(0,15) w CROSS JOIN generate_series(0,2) d
WHERE w<>5 AND NOT (w IN (8,12) AND d=2) AND c.first_monday+w*7+d*2<=c.today;

-- Cztery treningi bez ciezaru zewnetrznego: osobne rekordy powtorzen, zerowa objetosc.
INSERT INTO _sample_sessions
SELECT 'home:'||w,md5('fit-sample-v1:'||c.user_id||':home:'||w)::uuid,'home','home',w,day_index,
       (c.first_monday+w*7+5+TIME '10:00') AT TIME ZONE 'Europe/Warsaw'
FROM _sample_context c CROSS JOIN (VALUES(3,0),(7,1),(11,0),(13,1)) weeks(w,day_index);
-- Ostatni zapis wypelnia biezacy tydzien i domyslny wykres wyciskania.
INSERT INTO _sample_sessions
SELECT 'today',md5('fit-sample-v1:'||user_id||':today')::uuid,'assigned','main',15,0,
       least((today+TIME '10:00') AT TIME ZONE 'Europe/Warsaw',run_time)
FROM _sample_context;

INSERT INTO exercise_results(id,time,user_id,exercise_id,exercise_name,plan_name,day_name,set_no,reps,weight,session_id)
SELECT md5('fit-sample-v1:'||c.user_id||':set:'||s.key||':'||x.exercise_id||':'||n)::uuid,
       s.time,c.user_id,x.exercise_id,x.name,p.name,d.name,n,
       CASE WHEN x.position=0 AND s.kind='main' AND s.key='main:0:0' AND n=3 THEN 3
            WHEN x.position=0 AND s.key='today' AND n=3 THEN 10
            ELSE x.reps+CASE WHEN n=1 THEN 1 WHEN n=3 THEN -1 ELSE 0 END
                 +CASE WHEN x.base_kg=0 THEN s.week_no/2 ELSE 0 END END,
       CASE WHEN x.base_kg=0 THEN 0
            -- Starszy rekord ciezaru: 80x3. Nowszy rekord 1RM: 75x10 = 100kg.
            WHEN x.position=0 AND s.kind='main' AND s.key='main:0:0' AND n=3 THEN 80
            WHEN x.position=0 AND s.key='today' AND n=3 THEN 75
            ELSE round(((x.base_kg+x.step_kg*s.week_no+(n-2)*1.25)
                *CASE WHEN s.week_no IN (8,12) THEN 0.8 ELSE 1 END)/2.5)*2.5 END,
       s.session_id
FROM _sample_context c CROSS JOIN _sample_sessions s
JOIN _sample_plans sp ON sp.key=s.plan_key JOIN workout_plans p ON p.id=sp.id
JOIN plan_days d ON d.plan_id=p.id AND d.day_index=s.day_index
JOIN _sample_exercises x ON x.kind=s.kind AND x.day_index=s.day_index
CROSS JOIN LATERAL generate_series(1,CASE WHEN s.week_no IN (8,12) THEN 2 ELSE x.sets END) n;

-- 16 pelnych pomiarow cotygodniowych: kazdy z szesciu wykresow dostaje historie.
INSERT INTO body_metrics(id,time,user_id,weight_kg,chest_cm,waist_cm,hips_cm,arm_cm,thigh_cm)
SELECT md5('fit-sample-v1:'||c.user_id||':metric:'||w)::uuid,
       least((c.first_monday+w*7+TIME '07:30') AT TIME ZONE 'Europe/Warsaw',c.run_time),
       c.user_id,round((84.6-w*0.29+sin(w)*0.12)::numeric,2),
       round((104+w*0.08+sin(w)*0.15)::numeric,2),
       round((93-w*0.45+cos(w)*0.2)::numeric,2),
       round((101.5-w*0.12+sin(w)*0.1)::numeric,2),
       round((34.5+w*0.08+cos(w)*0.05)::numeric,2),
       round((58+w*0.07+sin(w)*0.1)::numeric,2)
FROM _sample_context c CROSS JOIN generate_series(0,15) w;
-- Dodatkowe pomiary samej wagi, z wahaniami i pustymi obwodami.
INSERT INTO body_metrics(id,time,user_id,weight_kg)
SELECT md5('fit-sample-v1:'||c.user_id||':weight:'||w)::uuid,
       least((c.first_monday+w*7+3+TIME '07:30') AT TIME ZONE 'Europe/Warsaw',c.run_time),
       c.user_id,round((84.6-w*0.29-0.1+cos(w)*0.18)::numeric,2)
FROM _sample_context c CROSS JOIN generate_series(1,15,2) w
WHERE c.first_monday+w*7+3<=c.today;
-- Aktualny pelny pomiar bez koniecznosci przewijania historii do poniedzialku.
INSERT INTO body_metrics(id,time,user_id,weight_kg,chest_cm,waist_cm,hips_cm,arm_cm,thigh_cm)
SELECT md5('fit-sample-v1:'||user_id||':metric:today')::uuid,
       least((today+TIME '07:00') AT TIME ZONE 'Europe/Warsaw',run_time),
       user_id,80.15,105.30,86.10,99.70,35.75,59.10 FROM _sample_context;

-- Historia kalendarza odpowiada rzeczywistym zapisanym sesjom.
INSERT INTO scheduled_workouts(user_id,plan_id,day_index,plan_name,day_name,scheduled_date,note,completed_at,created_at)
SELECT c.user_id,p.id,d.day_index,p.name,d.name,(s.time AT TIME ZONE 'Europe/Warsaw')::date,
       CASE WHEN s.week_no IN (8,12) THEN 'Lżejszy trening — regeneracja i technika.' ELSE 'Trening zrealizowany zgodnie z planem.' END,
       s.time,s.time-INTERVAL '1 day'
FROM _sample_context c CROSS JOIN _sample_sessions s
JOIN _sample_plans sp ON sp.key=s.plan_key JOIN workout_plans p ON p.id=sp.id
JOIN plan_days d ON d.plan_id=p.id AND d.day_index=s.day_index;

-- Zalegle, dzisiejszy niewykonany oraz terminy w oknie agendy i w kolejnym miesiacu.
INSERT INTO scheduled_workouts(user_id,plan_id,day_index,plan_name,day_name,scheduled_date,note,created_at)
SELECT c.user_id,p.id,d.day_index,p.name,d.name,c.today+v.offset_days,v.note,
       least((c.today+v.offset_days-2+TIME '12:00') AT TIME ZONE 'Europe/Warsaw',c.run_time-INTERVAL '1 hour')
FROM _sample_context c
CROSS JOIN (VALUES
    (-6,'home',1,'Do przełożenia — pominięty trening domowy.'),
    (-2,'assigned',1,'Do uzupełnienia — trening przełożony z powodu braku czasu.'),
    (0,'home',1,'Krótki trening w domu i ćwiczenia stabilizacyjne.'),
    (1,'assigned',0,'Zachowaj 2–3 minuty przerwy w ćwiczeniach głównych.'),
    (3,'assigned',1,'Kontroluj technikę ruchu i tempo opuszczania.'),
    (5,'home',0,'Trening uzupełniający bez obciążenia zewnętrznego.'),
    (7,'assigned',2,'Zapisz wyniki każdej serii po treningu.'),
    (14,'assigned',0,'Sprawdzenie obciążeń na kolejny mikrocykl.'),
    (35,'assigned',1,'Kolejny etap planu i przegląd postępów z trenerem.')
) v(offset_days,plan_key,day_index,note)
JOIN _sample_plans sp ON sp.key=v.plan_key JOIN workout_plans p ON p.id=sp.id
JOIN plan_days d ON d.plan_id=p.id AND d.day_index=v.day_index;

DO $integrity$
DECLARE c record; n bigint;
BEGIN
    SELECT * INTO c FROM _sample_context;
    SELECT count(*) INTO n FROM exercise_results r JOIN _sample_sessions s ON s.session_id=r.session_id
    WHERE r.user_id=c.user_id AND (r.time<>s.time OR r.time>c.run_time OR r.weight<0 OR r.session_id IS NULL);
    IF n<>0 THEN RAISE EXCEPTION 'Nieprawidlowa data lub identyfikacja sesji.'; END IF;
    IF EXISTS (SELECT 1 FROM exercise_results r JOIN _sample_sessions s ON s.session_id=r.session_id
        WHERE r.user_id=c.user_id GROUP BY r.session_id,r.exercise_id,r.set_no HAVING count(*)>1) THEN
        RAISE EXCEPTION 'Powtorzony numer serii w sesji.';
    END IF;
    IF (SELECT count(DISTINCT e.muscle_group) FROM _sample_exercises s JOIN exercises e ON e.id=s.exercise_id)<>12 THEN
        RAISE EXCEPTION 'Zestaw nie pokrywa wszystkich grup miesniowych.';
    END IF;
    IF EXISTS (SELECT 1 FROM scheduled_workouts WHERE user_id=c.user_id AND scheduled_date IN (
            SELECT (time AT TIME ZONE 'Europe/Warsaw')::date FROM _sample_sessions
            UNION ALL SELECT c.today+offset_days FROM unnest(ARRAY[-6,-2,0,1,3,5,7,14,35]) offset_days)
        GROUP BY scheduled_date HAVING count(*)>10) THEN
        RAISE EXCEPTION 'Zestaw przekroczylby limit 10 treningow na dzien w kalendarzu. Cala transakcja zostala przerwana.';
    END IF;
END $integrity$;

-- Zapisz te wyniki: liczby dotycza tylko nowo dodanego zestawu.
SELECT c.user_email,c.trainer_email,c.today,c.first_monday,
       (SELECT count(*) FROM _sample_plans WHERE owner_id=c.user_id) AS user_plans_added,
       (SELECT count(*) FROM _sample_sessions) AS sessions_added,
       (SELECT count(*) FROM exercise_results r JOIN _sample_sessions s USING(session_id) WHERE r.user_id=c.user_id) AS sets_added,
       (SELECT count(DISTINCT exercise_id) FROM exercise_results r JOIN _sample_sessions s USING(session_id) WHERE r.user_id=c.user_id) AS different_exercises,
       (SELECT count(*) FROM body_metrics WHERE user_id=c.user_id AND id IN (
           SELECT md5('fit-sample-v1:'||c.user_id||':metric:'||w)::uuid FROM generate_series(0,15) w
           UNION ALL SELECT md5('fit-sample-v1:'||c.user_id||':weight:'||w)::uuid FROM generate_series(1,15,2) w
           UNION ALL SELECT md5('fit-sample-v1:'||c.user_id||':metric:today')::uuid)) AS metrics_added,
       (SELECT count(*)+9 FROM _sample_sessions) AS calendar_entries_added
FROM _sample_context c;
SELECT sp.key,p.id,p.name,p.owner_id,
       CASE WHEN p.is_shared THEN '/udostepnione/'||p.share_token END AS share_path
FROM _sample_plans sp JOIN workout_plans p ON p.id=sp.id ORDER BY sp.key;
COMMIT;
