insert into email_verification_tokens (id, user_id, token, expiry_at, created_at, updated_at)
VALUES (1, 1, 'token123', NOW() - INTERVAL '30 minutes', now(), now());