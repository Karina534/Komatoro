ALTER TABLE email_verification_tokens
DROP CONSTRAINT email_verification_tokens_user_id_key;

ALTER TABLE email_verification_tokens
ALTER COLUMN updated_at DROP NOT NULL;

ALTER TABLE email_verification_tokens
ADD COLUMN status varchar(50) NOT NULL DEFAULT 'PENDING';

ALTER TABLE email_verification_tokens
ADD COLUMN purpose varchar(50) NOT NULL;