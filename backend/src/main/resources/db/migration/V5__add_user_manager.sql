ALTER TABLE app_user
    ADD COLUMN manager_id BIGINT REFERENCES app_user(id);

UPDATE app_user
   SET manager_id = (SELECT id FROM app_user WHERE email = 'manager@strainx.test')
 WHERE email = 'employee@strainx.test';

INSERT INTO app_user (email, password_hash, full_name, role)
VALUES (
    'manager2@strainx.test',
    '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG',
    'Dr. Vikram Rao',
    'MANAGER'
);
