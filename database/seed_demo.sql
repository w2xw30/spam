-- Demo data for testing. Every demo account uses the password: Sahayog@123
USE sahayog;

INSERT INTO organisations (name, type, contact, verified) VALUES
('Nepal Relief Network', 'ngo', 'info@nrn.example', 1),
('Bhaktapur Youth Club', 'club', '9801000001', 1),
('Ward 5 Disaster Committee', 'ward', '9801000002', 0);

INSERT INTO users (name, email, phone, password_hash, role, organisation_id, email_verified, created_at) VALUES
('Admin User',       'admin@sahayog.test',       '9800000001', '$2y$12$AmZIZiNL5Gs2iKTwaNdzIODwUtwK17jnj05JS8qkgV5pDT4z0TEzS', 'admin',       NULL, 1, NOW() - INTERVAL 60 DAY),
('Sita Coordinator', 'coordinator@sahayog.test', '9800000002', '$2y$12$AmZIZiNL5Gs2iKTwaNdzIODwUtwK17jnj05JS8qkgV5pDT4z0TEzS', 'coordinator', 1,    1, NOW() - INTERVAL 60 DAY),
('Hari Operator',    'operator@sahayog.test',    '9800000003', '$2y$12$AmZIZiNL5Gs2iKTwaNdzIODwUtwK17jnj05JS8qkgV5pDT4z0TEzS', 'operator',    1,    1, NOW() - INTERVAL 30 DAY),
('Maya Volunteer',   'volunteer@sahayog.test',   '9800000004', '$2y$12$AmZIZiNL5Gs2iKTwaNdzIODwUtwK17jnj05JS8qkgV5pDT4z0TEzS', 'volunteer',   1,    1, NOW() - INTERVAL 20 DAY),
('Ram Reporter',     'reporter@sahayog.test',    '9800000005', '$2y$12$AmZIZiNL5Gs2iKTwaNdzIODwUtwK17jnj05JS8qkgV5pDT4z0TEzS', 'reporter',    NULL, 1, NOW() - INTERVAL 15 DAY),
('Gita Volunteer',   'volunteer2@sahayog.test',  '9800000006', '$2y$12$AmZIZiNL5Gs2iKTwaNdzIODwUtwK17jnj05JS8qkgV5pDT4z0TEzS', 'volunteer',   2,    1, NOW() - INTERVAL 10 DAY);

INSERT INTO volunteer_profiles (user_id, skills, district, available) VALUES
(4, 'medical,driving', 'Kathmandu', 1),
(6, 'rescue,cooking', 'Bhaktapur', 1);

INSERT INTO teams (organisation_id, name, skills, base_place_id, is_available) VALUES
(1, 'NRN Rescue Team A',  'rescue,medical',  (SELECT id FROM places WHERE name = 'Kathmandu' AND type = 'local_level'), 1),
(1, 'NRN Food Unit',      'food,driving',    (SELECT id FROM places WHERE name = 'Lalitpur' AND type = 'local_level'), 1),
(2, 'Bhaktapur Youth Responders', 'rescue,shelter', (SELECT id FROM places WHERE name = 'Bhaktapur' AND type = 'local_level'), 1),
(1, 'NRN Medical Camp',   'medical',         (SELECT id FROM places WHERE name = 'Melamchi' AND type = 'local_level'), 1),
(2, 'Gorkha Shelter Crew','shelter,food',    (SELECT id FROM places WHERE name = 'Gorkha' AND type = 'district'), 1);

INSERT INTO team_members (team_id, user_id) VALUES (1, 4), (3, 6);

INSERT INTO supplies (item_name, unit, stock, low_threshold) VALUES
('Rice',              'kg',     800, 100),
('Drinking water',    'litre', 1200, 200),
('Tarpaulin',         'piece',   60,  20),
('Blanket',           'piece',  150,  30),
('First aid kit',     'box',     25,  10),
('Stretcher',         'piece',    6,   3),
('Rescue kit',        'set',      8,   3),
('Medicine pack',     'box',     40,  15);

INSERT INTO disaster_zones (name, disaster_type, district, active_from, created_by) VALUES
('Melamchi flood 2026',        'flood',     'Sindhupalchowk', CURDATE() - INTERVAL 5 DAY, 1),
('Kathmandu valley flooding',  'flood',     'Kathmandu',      CURDATE() - INTERVAL 5 DAY, 1),
('Gorkha landslides',          'landslide', 'Gorkha',         CURDATE() - INTERVAL 3 DAY, 1);
