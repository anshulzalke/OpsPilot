-- OpsPilot V2 Reference & Default Policy Seed Data

INSERT INTO roles (name, description) VALUES
    ('ADMIN', 'System administrator with full operational, configuration, and audit access'),
    ('AGENT', 'IT support specialist managing assigned and eligible unassigned tickets'),
    ('EMPLOYEE', 'Internal employee raising and tracking IT support incidents');

INSERT INTO categories (name, slug, description, default_priority, active) VALUES
    ('Hardware & Laptops', 'hardware-laptops', 'Laptops, desktops, monitors, batteries, and hardware faults', 'MEDIUM', 1),
    ('Network & VPN', 'network-vpn', 'Wi-Fi, LAN connectivity, corporate VPN, and firewall issues', 'HIGH', 1),
    ('Email & Collaboration', 'email-collaboration', 'Corporate email, calendar sync, Teams/Slack, and mailing lists', 'MEDIUM', 1),
    ('Software Installation', 'software-installation', 'Licensed software requests, IDE setups, and OS updates', 'LOW', 1),
    ('Account & Access', 'account-access', 'Password resets, MFA lockouts, SSO, and role permission requests', 'HIGH', 1),
    ('Printers & Peripherals', 'printers-peripherals', 'Office printers, scanners, docking stations, and accessories', 'LOW', 1),
    ('Servers & Applications', 'servers-applications', 'Production servers, internal web apps, and critical outages', 'CRITICAL', 1);

INSERT INTO sla_policies (priority, response_target_minutes, resolution_target_minutes, warning_threshold_percent, business_hours_only, active) VALUES
    ('CRITICAL', 5, 60, 75, 0, 1),
    ('HIGH', 15, 240, 75, 0, 1),
    ('MEDIUM', 60, 480, 75, 0, 1),
    ('LOW', 240, 1440, 75, 0, 1);

INSERT INTO escalation_rules (escalation_level, name, trigger_condition, delay_minutes_after_trigger, notify_assigned_agent, notify_admins, mark_critically_escalated, active) VALUES
    (1, 'Level 1 — Agent Alert', 'RESPONSE_BREACH', 0, 1, 0, 0, 1),
    (2, 'Level 2 — Lead & Admin Alert', 'RESOLUTION_BREACH', 0, 1, 1, 0, 1),
    (3, 'Level 3 — Critical Escalation', 'RESOLUTION_BREACH', 60, 1, 1, 1, 1);

INSERT INTO system_settings (setting_key, setting_value, description) VALUES
    ('auto_assignment_enabled', 'true', 'Automatically assign new tickets using the weighted scoring engine'),
    ('email_notifications_enabled', 'false', 'Dispatch transactional email alerts via configured SMTP server'),
    ('max_attachment_size_mb', '10', 'Maximum allowed attachment upload size in megabytes'),
    ('reopen_window_days', '7', 'Days after resolution during which an employee can reopen a ticket');
