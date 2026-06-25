ALTER TABLE users
ADD COLUMN google_sub varchar(255) UNIQUE;

ALTER TABLE users
ADD COLUMN auth_provider varchar(20) DEFAULT 'LOCAL';