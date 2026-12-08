-- EVMap Reference Seed SQL (MySQL Workbench 8.0+ / 9.x compatible)
-- Note: Demo users and demo stations are also seeded automatically by RoleAndDemoSeeder
-- and DemoStationSeeder on first Spring Boot startup when evmap.seed-demo-data=true.

USE evmap_db;

INSERT IGNORE INTO roles (name, description) VALUES
    ('USER', 'Standard EV driver account'),
    ('OWNER', 'Charging station owner / operator account'),
    ('ADMIN', 'Platform administrator');

INSERT IGNORE INTO external_data_sources (source_code, name, base_url, attribution_text, is_active) VALUES
    ('OPEN_CHARGE_MAP', 'Open Charge Map', 'https://api.openchargemap.io/v3',
     'Station data sourced from Open Charge Map (openchargemap.org) under OCM data terms.', TRUE);
