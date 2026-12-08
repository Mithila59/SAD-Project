
CREATE TABLE IF NOT EXISTS party (
    id BIGSERIAL PRIMARY KEY,
    name TEXT NOT NULL,
    type TEXT NOT NULL,
    country TEXT NOT NULL,
    address TEXT
);

CREATE TABLE IF NOT EXISTS lot (
    id BIGSERIAL PRIMARY KEY,
    code TEXT NOT NULL UNIQUE,
    kind TEXT NOT NULL,
    party_id BIGINT REFERENCES party(id),
    quantity NUMERIC NOT NULL,
    unit TEXT NOT NULL,
    mass_kg NUMERIC NOT NULL,
    remaining_kg NUMERIC NOT NULL,
    recycled_pct NUMERIC NOT NULL DEFAULT 0,
    status TEXT NOT NULL DEFAULT 'ACTIVE'
);

CREATE TABLE IF NOT EXISTS lot_link (
    parent_lot_id BIGINT NOT NULL REFERENCES lot(id),
    child_lot_id BIGINT NOT NULL REFERENCES lot(id),
    mass_kg NUMERIC NOT NULL,
    process TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS ix_link_child
ON lot_link(child_lot_id);

CREATE INDEX IF NOT EXISTS ix_link_parent
ON lot_link(parent_lot_id);

CREATE TABLE IF NOT EXISTS lot_event (
    id BIGSERIAL PRIMARY KEY,
    lot_id BIGINT NOT NULL REFERENCES lot(id),
    type TEXT NOT NULL,
    quantity NUMERIC NOT NULL,
    unit TEXT NOT NULL,
    note TEXT,
    created_at TEXT NOT NULL,
    prev_hash TEXT NOT NULL,
    hash TEXT NOT NULL
);

CREATE INDEX IF NOT EXISTS ix_event_lot
ON lot_event(lot_id, id);

-- Facility information

CREATE TABLE IF NOT EXISTS facility (
    id BIGSERIAL PRIMARY KEY,
    party_id BIGINT NOT NULL REFERENCES party(id),
    name TEXT NOT NULL,
    facility_type TEXT NOT NULL,
    identifier TEXT NOT NULL UNIQUE,
    location TEXT NOT NULL
);

-- Production lines

CREATE TABLE IF NOT EXISTS production_line (
    id BIGSERIAL PRIMARY KEY,
    facility_id BIGINT NOT NULL REFERENCES facility(id),
    name TEXT NOT NULL,
    line_code TEXT NOT NULL UNIQUE,
    active BOOLEAN NOT NULL DEFAULT TRUE
);

-- Evidence and certificates

CREATE TABLE IF NOT EXISTS evidence (
    id BIGSERIAL PRIMARY KEY,
    party_id BIGINT REFERENCES party(id),
    lot_id BIGINT REFERENCES lot(id),
    evidence_type TEXT NOT NULL,
    issuer TEXT NOT NULL,
    scope TEXT,
    file_name TEXT,
    storage_path TEXT,
    valid_from DATE,
    valid_until DATE,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT evidence_owner_check
    CHECK (party_id IS NOT NULL OR lot_id IS NOT NULL)
);

CREATE INDEX IF NOT EXISTS ix_evidence_expiry
ON evidence(valid_until);

CREATE INDEX IF NOT EXISTS ix_evidence_party
ON evidence(party_id);

-- Process footprint

CREATE TABLE IF NOT EXISTS process_footprint (
    id BIGSERIAL PRIMARY KEY,
    lot_id BIGINT NOT NULL REFERENCES lot(id),
    process TEXT NOT NULL,
    water_liters NUMERIC NOT NULL DEFAULT 0,
    energy_kwh NUMERIC NOT NULL DEFAULT 0,
    co2e_kg NUMERIC NOT NULL DEFAULT 0,
    recorded_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE INDEX IF NOT EXISTS ix_footprint_lot
ON process_footprint(lot_id);

-- Passport versions

CREATE TABLE IF NOT EXISTS passport_version (
    id BIGSERIAL PRIMARY KEY,
    lot_id BIGINT NOT NULL REFERENCES lot(id),
    version_no INTEGER NOT NULL,
    snapshot JSONB NOT NULL,
    created_at TIMESTAMPTZ NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE(lot_id, version_no)
);

CREATE INDEX IF NOT EXISTS ix_passport_lot_version
ON passport_version(lot_id, version_no DESC);

-- Brand access

CREATE TABLE IF NOT EXISTS brand_access (
    id BIGSERIAL PRIMARY KEY,
    username TEXT NOT NULL,
    party_id BIGINT NOT NULL REFERENCES party(id),
    UNIQUE(username, party_id)
);

-- Emission factors

CREATE TABLE IF NOT EXISTS emission_factor (
    id BIGSERIAL PRIMARY KEY,
    process TEXT NOT NULL,
    factor_type TEXT NOT NULL,
    factor_value NUMERIC NOT NULL CHECK (factor_value >= 0),
    unit TEXT NOT NULL,
    valid_from DATE NOT NULL DEFAULT CURRENT_DATE,
    valid_until DATE,
    UNIQUE(process, factor_type, valid_from)
);
