-- Create order database and user
CREATE DATABASE orderdb;
CREATE USER order_user WITH PASSWORD 'order_pass';
GRANT ALL PRIVILEGES ON DATABASE orderdb TO order_user;

-- Create inventory database and user
CREATE DATABASE inventorydb;
CREATE USER inventory_user WITH PASSWORD 'inventory_pass';
GRANT ALL PRIVILEGES ON DATABASE inventorydb TO inventory_user;

-- Connect to orderdb and grant schema privileges
\c orderdb;
GRANT ALL ON SCHEMA public TO order_user;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON TABLES TO order_user;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON SEQUENCES TO order_user;

-- Create outbox table for order service
CREATE TABLE IF NOT EXISTS outbox (
    id BIGSERIAL PRIMARY KEY,
    aggregate_id VARCHAR(255) NOT NULL,
    topic VARCHAR(255) NOT NULL,
    payload TEXT NOT NULL,
    sent BOOLEAN DEFAULT FALSE,
    retries INTEGER DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sent_at TIMESTAMP
);

-- Create index for faster queries on unsent messages
CREATE INDEX IF NOT EXISTS idx_outbox_sent ON outbox(sent, created_at);

-- Grant permissions on outbox table
GRANT ALL ON TABLE outbox TO order_user;
GRANT ALL ON SEQUENCE outbox_id_seq TO order_user;

-- Connect to inventorydb and grant schema privileges
\c inventorydb;
GRANT ALL ON SCHEMA public TO inventory_user;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON TABLES TO inventory_user;
ALTER DEFAULT PRIVILEGES IN SCHEMA public GRANT ALL ON SEQUENCES TO inventory_user;

-- Create outbox table for inventory service
CREATE TABLE IF NOT EXISTS outbox (
    id BIGSERIAL PRIMARY KEY,
    aggregate_id VARCHAR(255) NOT NULL,
    topic VARCHAR(255) NOT NULL,
    payload TEXT NOT NULL,
    sent BOOLEAN DEFAULT FALSE,
    retries INTEGER DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    sent_at TIMESTAMP
);

-- Create index for faster queries on unsent messages
CREATE INDEX IF NOT EXISTS idx_outbox_sent ON outbox(sent, created_at);

-- Grant permissions on outbox table
GRANT ALL ON TABLE outbox TO inventory_user;
GRANT ALL ON SEQUENCE outbox_id_seq TO inventory_user;
