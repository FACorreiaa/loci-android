-- What the server would have learned about the test account, and a standing task. It learns from places it knows and
-- reads tasks with a model; the end-to-end server has neither.
\set ON_ERROR_STOP on
BEGIN;
SELECT id AS ana FROM users WHERE email = 'ana@example.com' \gset

INSERT INTO preference_feedback (id, user_id, event, created_at) VALUES
    ('00000000-0000-4000-8000-000000000001', :'ana', 'saved', now()),
    ('00000000-0000-4000-8000-000000000002', :'ana', 'visited', now() - interval '1 day'),
    ('00000000-0000-4000-8000-000000000003', :'ana', 'skipped', now() - interval '2 days');

INSERT INTO user_taste_traits (user_id, trait_key, label, score, confidence, evidence_count) VALUES
    (:'ana', 'museum', 'Museum', 0.8, 0.9, 2),
    (:'ana', 'nightclub', 'Nightclub', -0.5, 0.5, 1);

INSERT INTO taste_trait_evidence (user_id, trait_key, feedback_id, weight, occurred_at)
SELECT user_id, CASE event WHEN 'skipped' THEN 'nightclub' ELSE 'museum' END, id, weight, created_at
FROM preference_feedback WHERE user_id = :'ana';

INSERT INTO chat_sessions (id, user_id, created_at, updated_at, expires_at, status)
VALUES ('00000000-0000-4000-8000-000000000004', :'ana', now(), now(), now() + interval '1 day', 'active');

-- Not due while the flow runs.
INSERT INTO chat_watches (user_id, session_id, title, schedule_human, spec, interval_minutes, next_run_at)
VALUES (:'ana', '00000000-0000-4000-8000-000000000004', 'Rain in Lisbon', 'Every day at 08:00',
        'Say if it will rain in Lisbon today', 1440, now() + interval '1 day');
COMMIT;
