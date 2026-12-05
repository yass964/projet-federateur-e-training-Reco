-- Requêtes de vérification / démo (H3) : psql ... -f database/verify.sql
\echo '== Tables =='
\dt
\echo '== Extensions =='
SELECT extname, extversion FROM pg_extension WHERE extname IN ('vector','btree_gist');
\echo '== Volumétrie =='
SELECT 'users' t, COUNT(*) FROM users UNION ALL SELECT 'themes', COUNT(*) FROM themes
UNION ALL SELECT 'recommendations', COUNT(*) FROM recommendations
UNION ALL SELECT 'recommendation_items', COUNT(*) FROM recommendation_items
UNION ALL SELECT 'training_requests', COUNT(*) FROM training_requests;
\echo '== Historique de Mohammed (jointure users > recommendations > items > themes) =='
SELECT u.email, r.created_at::date, r.strategy, ri.rank, th.title, ri.score
FROM users u JOIN recommendations r ON r.candidate_id = u.id
JOIN recommendation_items ri ON ri.recommendation_id = r.id
JOIN themes th ON th.id = ri.theme_id
WHERE u.email = 'mohammed@example.com' ORDER BY ri.rank;
\echo '== Sortie IA brute (JSONB) =='
SELECT raw_output_json->>'strategy' AS strategy, raw_output_json->'recommendations'->0->>'theme_name' AS top1 FROM recommendations WHERE status='SUCCESS' LIMIT 1;
\echo '== Thèmes populaires (repli IA) =='
SELECT * FROM v_popular_themes LIMIT 3;
