INSERT INTO app_user (email, password_hash, full_name, role) VALUES
    ('employee@strainx.test',    '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'Aarav Mehta',    'EMPLOYEE'),
    ('manager@strainx.test',     '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'Dr. Priya Nair', 'MANAGER'),
    ('procurement@strainx.test', '$2a$10$dXJ3SW6G7P50lGmMkkmwe.20cQQubK3.HZWzG3YB1tlRy.fqvM/BG', 'Rohan Kulkarni', 'PROCUREMENT');

INSERT INTO product (sku, name, category, unit_price_inr) VALUES
    ('STX-001', 'Taq DNA Polymerase (500 U)',       'Reagents',      4850.00),
    ('STX-002', 'LB Broth, Miller (500 g)',         'Culture Media', 2600.00),
    ('STX-003', 'Filtered Pipette Tips 200 uL',     'Consumables',   3450.00),
    ('STX-004', 'Plasmid Miniprep Kit (250 Preps)', 'Kits',         18900.00),
    ('STX-005', '96-Well PCR Plates (Pack of 50)',  'Consumables',   7200.00),
    ('STX-006', 'Molecular Grade Agarose (500 g)',  'Reagents',     11500.00),
    ('STX-007', 'Digital Micropipette 10-100 uL',   'Equipment',    14250.00),
    ('STX-008', 'Nitrile Lab Gloves (Box of 100)',  'Lab Safety',     850.00);
