CREATE TABLE pincode_serviceability (
    pincode_prefix VARCHAR(6) NOT NULL PRIMARY KEY,
    cod_available BOOLEAN NOT NULL DEFAULT FALSE,
    eta_min_days INT NOT NULL,
    eta_max_days INT NOT NULL,
    hub_name VARCHAR(100) NOT NULL,
    CONSTRAINT chk_pincode_eta CHECK (eta_min_days >= 0 AND eta_max_days >= eta_min_days)
);

INSERT INTO pincode_serviceability (pincode_prefix, cod_available, eta_min_days, eta_max_days, hub_name)
VALUES
    ('110', TRUE, 2, 4, 'Delhi Hub'),
    ('400', TRUE, 2, 4, 'Mumbai Hub'),
    ('560', TRUE, 2, 4, 'Bengaluru Hub'),
    ('600', TRUE, 3, 5, 'Chennai Hub'),
    ('700', TRUE, 3, 5, 'Kolkata Hub');
