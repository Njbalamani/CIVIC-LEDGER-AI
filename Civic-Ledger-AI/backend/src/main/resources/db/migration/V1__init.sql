-- CivicLedger AI initial schema
-- Financial values use NUMERIC(19,4) to preserve precision.
-- Timestamps are stored with time zone (UTC) to match java.time.Instant.

CREATE TABLE government_department (
    id              BIGSERIAL PRIMARY KEY,
    code            VARCHAR(40)  NOT NULL,
    name            VARCHAR(200) NOT NULL,
    description     TEXT,
    contact_email   VARCHAR(200),
    active          BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_department_code UNIQUE (code)
);

CREATE TABLE fiscal_year (
    id          BIGSERIAL PRIMARY KEY,
    year        INTEGER      NOT NULL,
    name        VARCHAR(100) NOT NULL,
    start_date  DATE         NOT NULL,
    end_date    DATE         NOT NULL,
    status      VARCHAR(20)  NOT NULL DEFAULT 'DRAFT',
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_fiscal_year_year UNIQUE (year)
);

CREATE TABLE vendor (
    id                   BIGSERIAL PRIMARY KEY,
    name                 VARCHAR(200) NOT NULL,
    registration_number  VARCHAR(80)  NOT NULL,
    tax_id               VARCHAR(80),
    category             VARCHAR(30)  NOT NULL DEFAULT 'OTHER',
    contact_email        VARCHAR(200),
    phone                VARCHAR(40),
    address              TEXT,
    qualified            BOOLEAN      NOT NULL DEFAULT FALSE,
    qualification_notes  TEXT,
    risk_rating          VARCHAR(20),
    active               BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_vendor_registration UNIQUE (registration_number)
);

CREATE TABLE public_project (
    id                   BIGSERIAL PRIMARY KEY,
    code                 VARCHAR(60)  NOT NULL,
    name                 VARCHAR(250) NOT NULL,
    department_id        BIGINT       NOT NULL,
    description          TEXT,
    status               VARCHAR(20)  NOT NULL DEFAULT 'PLANNED',
    planned_start        DATE,
    planned_end          DATE,
    actual_start         DATE,
    actual_end           DATE,
    approved_budget      NUMERIC(19,4) NOT NULL DEFAULT 0,
    current_expenditure  NUMERIC(19,4) NOT NULL DEFAULT 0,
    location             VARCHAR(200),
    progress_percent     NUMERIC(5,2)  NOT NULL DEFAULT 0,
    public_visible       BOOLEAN       NOT NULL DEFAULT TRUE,
    created_at           TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uk_project_code UNIQUE (code),
    CONSTRAINT fk_project_department FOREIGN KEY (department_id) REFERENCES government_department (id)
);

CREATE TABLE app_user (
    id             BIGSERIAL PRIMARY KEY,
    username       VARCHAR(80)  NOT NULL,
    password_hash  VARCHAR(100) NOT NULL,
    full_name      VARCHAR(150) NOT NULL,
    email          VARCHAR(200) NOT NULL,
    role           VARCHAR(40)  NOT NULL,
    department_id  BIGINT,
    active         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT uk_app_user_username UNIQUE (username),
    CONSTRAINT uk_app_user_email UNIQUE (email),
    CONSTRAINT fk_app_user_department FOREIGN KEY (department_id) REFERENCES government_department (id)
);

CREATE TABLE budget (
    id              BIGSERIAL PRIMARY KEY,
    fiscal_year_id  BIGINT       NOT NULL,
    department_id   BIGINT       NOT NULL,
    title           VARCHAR(200) NOT NULL,
    status          VARCHAR(25)  NOT NULL DEFAULT 'DRAFT',
    total_amount    NUMERIC(19,4) NOT NULL DEFAULT 0,
    version         INTEGER       NOT NULL DEFAULT 1,
    notes           TEXT,
    created_by      VARCHAR(120),
    approved_by     VARCHAR(120),
    approved_at     TIMESTAMPTZ,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    updated_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uk_budget_year_dept_version UNIQUE (fiscal_year_id, department_id, version),
    CONSTRAINT fk_budget_fiscal_year FOREIGN KEY (fiscal_year_id) REFERENCES fiscal_year (id),
    CONSTRAINT fk_budget_department FOREIGN KEY (department_id) REFERENCES government_department (id)
);
CREATE INDEX idx_budget_year ON budget (fiscal_year_id);

CREATE TABLE budget_allocation (
    id                BIGSERIAL PRIMARY KEY,
    budget_id         BIGINT        NOT NULL,
    program_name      VARCHAR(200)  NOT NULL,
    category          VARCHAR(30)   NOT NULL DEFAULT 'OTHER',
    allocated_amount  NUMERIC(19,4) NOT NULL DEFAULT 0,
    description       TEXT,
    CONSTRAINT fk_allocation_budget FOREIGN KEY (budget_id) REFERENCES budget (id)
);
CREATE INDEX idx_allocation_budget ON budget_allocation (budget_id);

CREATE TABLE budget_revision (
    id               BIGSERIAL PRIMARY KEY,
    budget_id        BIGINT        NOT NULL,
    revision_number  INTEGER       NOT NULL,
    previous_amount  NUMERIC(19,4) NOT NULL,
    new_amount       NUMERIC(19,4) NOT NULL,
    reason           TEXT,
    status           VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    requested_by     VARCHAR(120),
    approved_by      VARCHAR(120),
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    decided_at       TIMESTAMPTZ,
    CONSTRAINT fk_revision_budget FOREIGN KEY (budget_id) REFERENCES budget (id)
);
CREATE INDEX idx_revision_budget ON budget_revision (budget_id);

CREATE TABLE procurement (
    id                BIGSERIAL PRIMARY KEY,
    title             VARCHAR(250)  NOT NULL,
    department_id     BIGINT        NOT NULL,
    budget_id         BIGINT,
    vendor_id         BIGINT,
    type              VARCHAR(30)   NOT NULL DEFAULT 'OPEN_TENDER',
    status            VARCHAR(30)   NOT NULL DEFAULT 'PLANNED',
    estimated_amount  NUMERIC(19,4) NOT NULL DEFAULT 0,
    awarded_amount    NUMERIC(19,4),
    start_date        DATE,
    end_date          DATE,
    description       TEXT,
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT fk_procurement_department FOREIGN KEY (department_id) REFERENCES government_department (id),
    CONSTRAINT fk_procurement_budget FOREIGN KEY (budget_id) REFERENCES budget (id),
    CONSTRAINT fk_procurement_vendor FOREIGN KEY (vendor_id) REFERENCES vendor (id)
);
CREATE INDEX idx_procurement_department ON procurement (department_id);
CREATE INDEX idx_procurement_status ON procurement (status);

CREATE TABLE tender (
    id                BIGSERIAL PRIMARY KEY,
    tender_number     VARCHAR(80)   NOT NULL,
    title             VARCHAR(250)  NOT NULL,
    description       TEXT,
    department_id     BIGINT        NOT NULL,
    procurement_id    BIGINT,
    estimated_value   NUMERIC(19,4) NOT NULL DEFAULT 0,
    publish_date      DATE,
    closing_date      DATE,
    status            VARCHAR(20)   NOT NULL DEFAULT 'DRAFT',
    created_at        TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uk_tender_number UNIQUE (tender_number),
    CONSTRAINT fk_tender_department FOREIGN KEY (department_id) REFERENCES government_department (id),
    CONSTRAINT fk_tender_procurement FOREIGN KEY (procurement_id) REFERENCES procurement (id)
);

CREATE TABLE bid (
    id               BIGSERIAL PRIMARY KEY,
    tender_id        BIGINT        NOT NULL,
    vendor_id        BIGINT        NOT NULL,
    amount           NUMERIC(19,4) NOT NULL,
    submitted_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    status           VARCHAR(30)   NOT NULL DEFAULT 'SUBMITTED',
    technical_score  NUMERIC(6,2),
    financial_score  NUMERIC(6,2),
    comments         TEXT,
    CONSTRAINT fk_bid_tender FOREIGN KEY (tender_id) REFERENCES tender (id),
    CONSTRAINT fk_bid_vendor FOREIGN KEY (vendor_id) REFERENCES vendor (id)
);
CREATE INDEX idx_bid_tender ON bid (tender_id);

CREATE TABLE contract (
    id               BIGSERIAL PRIMARY KEY,
    contract_number  VARCHAR(80)   NOT NULL,
    procurement_id   BIGINT,
    tender_id        BIGINT,
    vendor_id        BIGINT        NOT NULL,
    value            NUMERIC(19,4) NOT NULL,
    signed_date      DATE,
    start_date       DATE,
    end_date         DATE,
    status           VARCHAR(20)   NOT NULL DEFAULT 'DRAFT',
    created_at       TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uk_contract_number UNIQUE (contract_number),
    CONSTRAINT fk_contract_procurement FOREIGN KEY (procurement_id) REFERENCES procurement (id),
    CONSTRAINT fk_contract_tender FOREIGN KEY (tender_id) REFERENCES tender (id),
    CONSTRAINT fk_contract_vendor FOREIGN KEY (vendor_id) REFERENCES vendor (id)
);

CREATE TABLE payment (
    id              BIGSERIAL PRIMARY KEY,
    contract_id     BIGINT,
    procurement_id  BIGINT,
    vendor_id       BIGINT        NOT NULL,
    invoice_number  VARCHAR(100),
    amount          NUMERIC(19,4) NOT NULL,
    currency        VARCHAR(3)    NOT NULL DEFAULT 'USD',
    payment_date    DATE          NOT NULL,
    status          VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    reference       VARCHAR(120),
    description     TEXT,
    created_at      TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT fk_payment_contract FOREIGN KEY (contract_id) REFERENCES contract (id),
    CONSTRAINT fk_payment_procurement FOREIGN KEY (procurement_id) REFERENCES procurement (id),
    CONSTRAINT fk_payment_vendor FOREIGN KEY (vendor_id) REFERENCES vendor (id)
);
CREATE INDEX idx_payment_vendor ON payment (vendor_id);
CREATE INDEX idx_payment_date ON payment (payment_date);

CREATE TABLE expenditure (
    id                    BIGSERIAL PRIMARY KEY,
    department_id         BIGINT        NOT NULL,
    fiscal_year_id        BIGINT        NOT NULL,
    budget_allocation_id  BIGINT,
    vendor_id             BIGINT,
    project_id            BIGINT,
    category              VARCHAR(30)   NOT NULL DEFAULT 'OTHER',
    amount                NUMERIC(19,4) NOT NULL,
    expenditure_date      DATE          NOT NULL,
    description           TEXT,
    invoice_reference     VARCHAR(100),
    payment_reference     VARCHAR(100),
    status                VARCHAR(20)   NOT NULL DEFAULT 'PAID',
    created_by            VARCHAR(120),
    created_at            TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT fk_expenditure_department FOREIGN KEY (department_id) REFERENCES government_department (id),
    CONSTRAINT fk_expenditure_fiscal_year FOREIGN KEY (fiscal_year_id) REFERENCES fiscal_year (id),
    CONSTRAINT fk_expenditure_allocation FOREIGN KEY (budget_allocation_id) REFERENCES budget_allocation (id),
    CONSTRAINT fk_expenditure_vendor FOREIGN KEY (vendor_id) REFERENCES vendor (id),
    CONSTRAINT fk_expenditure_project FOREIGN KEY (project_id) REFERENCES public_project (id)
);
CREATE INDEX idx_expenditure_department ON expenditure (department_id);
CREATE INDEX idx_expenditure_year ON expenditure (fiscal_year_id);
CREATE INDEX idx_expenditure_date ON expenditure (expenditure_date);
CREATE INDEX idx_expenditure_vendor ON expenditure (vendor_id);
CREATE INDEX idx_expenditure_category ON expenditure (category);

CREATE TABLE project_milestone (
    id             BIGSERIAL PRIMARY KEY,
    project_id     BIGINT        NOT NULL,
    title          VARCHAR(250)  NOT NULL,
    planned_date   DATE,
    actual_date    DATE,
    status         VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    budget_amount  NUMERIC(19,4),
    spent_amount   NUMERIC(19,4),
    notes          TEXT,
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT fk_milestone_project FOREIGN KEY (project_id) REFERENCES public_project (id)
);
CREATE INDEX idx_milestone_project ON project_milestone (project_id);

CREATE TABLE audit_case (
    id             BIGSERIAL PRIMARY KEY,
    case_number    VARCHAR(80)   NOT NULL,
    title          VARCHAR(250)  NOT NULL,
    department_id  BIGINT,
    status         VARCHAR(25)   NOT NULL DEFAULT 'OPEN',
    opened_date    DATE          NOT NULL,
    closed_date    DATE,
    lead_auditor   VARCHAR(150),
    summary        TEXT,
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT uk_audit_case_number UNIQUE (case_number),
    CONSTRAINT fk_audit_case_department FOREIGN KEY (department_id) REFERENCES government_department (id)
);

CREATE TABLE audit_finding (
    id             BIGSERIAL PRIMARY KEY,
    audit_case_id  BIGINT        NOT NULL,
    finding_type   VARCHAR(100)  NOT NULL,
    severity       VARCHAR(20)   NOT NULL DEFAULT 'LOW',
    description    TEXT,
    recommendation TEXT,
    status         VARCHAR(20)   NOT NULL DEFAULT 'OPEN',
    amount_at_risk NUMERIC(19,4),
    created_date   DATE          NOT NULL,
    created_at     TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT fk_finding_case FOREIGN KEY (audit_case_id) REFERENCES audit_case (id)
);
CREATE INDEX idx_finding_case ON audit_finding (audit_case_id);

CREATE TABLE anomaly_alert (
    id             BIGSERIAL PRIMARY KEY,
    alert_type     VARCHAR(30)   NOT NULL,
    severity       VARCHAR(20)   NOT NULL DEFAULT 'MEDIUM',
    status         VARCHAR(20)   NOT NULL DEFAULT 'OPEN',
    score          NUMERIC(6,4)  NOT NULL,
    expenditure_id BIGINT,
    vendor_id      BIGINT,
    project_id     BIGINT,
    model_version  VARCHAR(60),
    explanation    TEXT,
    factors_json   TEXT,
    detected_at    TIMESTAMPTZ   NOT NULL DEFAULT now(),
    reviewed_by    VARCHAR(120),
    reviewed_at    TIMESTAMPTZ,
    CONSTRAINT fk_alert_expenditure FOREIGN KEY (expenditure_id) REFERENCES expenditure (id),
    CONSTRAINT fk_alert_vendor FOREIGN KEY (vendor_id) REFERENCES vendor (id),
    CONSTRAINT fk_alert_project FOREIGN KEY (project_id) REFERENCES public_project (id)
);
CREATE INDEX idx_alert_status ON anomaly_alert (status);
CREATE INDEX idx_alert_severity ON anomaly_alert (severity);
CREATE INDEX idx_alert_detected ON anomaly_alert (detected_at);

CREATE TABLE review_decision (
    id          BIGSERIAL PRIMARY KEY,
    alert_id    BIGINT        NOT NULL,
    decision    VARCHAR(40)   NOT NULL,
    reviewer    VARCHAR(120)  NOT NULL,
    comments    TEXT,
    decided_at  TIMESTAMPTZ   NOT NULL DEFAULT now(),
    CONSTRAINT fk_decision_alert FOREIGN KEY (alert_id) REFERENCES anomaly_alert (id)
);
CREATE INDEX idx_decision_alert ON review_decision (alert_id);

CREATE TABLE public_report (
    id             BIGSERIAL PRIMARY KEY,
    title          VARCHAR(250) NOT NULL,
    report_type    VARCHAR(30)  NOT NULL,
    period         VARCHAR(60)  NOT NULL,
    summary        TEXT,
    published_at   TIMESTAMPTZ,
    published_by   VARCHAR(120),
    document_ref   VARCHAR(300),
    public_visible BOOLEAN      NOT NULL DEFAULT FALSE,
    budget_id      BIGINT,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT now(),
    CONSTRAINT fk_report_budget FOREIGN KEY (budget_id) REFERENCES budget (id)
);
CREATE INDEX idx_report_public ON public_report (public_visible);

CREATE TABLE audit_log (
    id           BIGSERIAL PRIMARY KEY,
    actor        VARCHAR(120) NOT NULL,
    action       VARCHAR(80)  NOT NULL,
    entity_type  VARCHAR(80)  NOT NULL,
    entity_id    VARCHAR(80),
    details      TEXT,
    ip_address   VARCHAR(60),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
CREATE INDEX idx_audit_log_entity ON audit_log (entity_type, entity_id);
CREATE INDEX idx_audit_log_time ON audit_log (created_at);
