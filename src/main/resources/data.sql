-- Seeds one demo API key so you can hit the write endpoints right after startup:
--   curl -H "X-API-Key: demo-key-123" ...
-- Replace/remove this in any real deployment - keys should be generated and
-- distributed per-client, not hardcoded.
INSERT INTO api_keys (key_value, owner, active, created_at)
SELECT 'demo-key-123', 'demo-user', true, now()
WHERE NOT EXISTS (SELECT 1 FROM api_keys WHERE key_value = 'demo-key-123');
