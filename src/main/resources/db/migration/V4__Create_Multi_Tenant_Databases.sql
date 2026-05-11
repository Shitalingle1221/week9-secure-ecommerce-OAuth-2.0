-- Create shared database for common data
CREATE DATABASE IF NOT EXISTS ecommerce_shared;

-- Create tenant-specific databases
CREATE DATABASE IF NOT EXISTS ecommerce_tenant1;
CREATE DATABASE IF NOT EXISTS ecommerce_tenant2;
CREATE DATABASE IF NOT EXISTS ecommerce_tenant3;

-- Grant permissions to all databases
GRANT ALL PRIVILEGES ON DATABASE ecommerce_shared TO ecommerce_user;
GRANT ALL PRIVILEGES ON DATABASE ecommerce_tenant1 TO ecommerce_user;
GRANT ALL PRIVILEGES ON DATABASE ecommerce_tenant2 TO ecommerce_user;
GRANT ALL PRIVILEGES ON DATABASE ecommerce_tenant3 TO ecommerce_user;

-- Create tenant management table in shared database
\c ecommerce_shared;

CREATE TABLE tenant_configurations (
    id BIGSERIAL PRIMARY KEY,
    tenant_id VARCHAR(50) NOT NULL UNIQUE,
    database_name VARCHAR(100) NOT NULL,
    database_host VARCHAR(255) DEFAULT 'localhost',
    database_port INTEGER DEFAULT 5432,
    is_active BOOLEAN DEFAULT TRUE,
    max_connections INTEGER DEFAULT 25,
    storage_limit_mb BIGINT DEFAULT 256,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Create index for tenant configurations
CREATE INDEX idx_tenant_configurations_tenant_id ON tenant_configurations(tenant_id);
CREATE INDEX idx_tenant_configurations_active ON tenant_configurations(is_active);

-- Insert default tenant configurations
INSERT INTO tenant_configurations (tenant_id, database_name, max_connections, storage_limit_mb) VALUES 
    ('tenant1', 'ecommerce_tenant1', 25, 256),
    ('tenant2', 'ecommerce_tenant2', 25, 256),
    ('tenant3', 'ecommerce_tenant3', 25, 256);

-- Create connection pool monitoring table
CREATE TABLE connection_pool_stats (
    id BIGSERIAL PRIMARY KEY,
    tenant_id VARCHAR(50) NOT NULL,
    instance_id VARCHAR(50) NOT NULL,
    active_connections INTEGER DEFAULT 0,
    total_connections INTEGER DEFAULT 0,
    max_connections INTEGER DEFAULT 25,
    utilization_percentage DECIMAL(5,2) DEFAULT 0.00,
    recorded_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Create index for connection pool stats
CREATE INDEX idx_connection_pool_stats_tenant_instance ON connection_pool_stats(tenant_id, instance_id);
CREATE INDEX idx_connection_pool_stats_recorded_at ON connection_pool_stats(recorded_at);

-- Create trigger to update updated_at timestamp
CREATE OR REPLACE FUNCTION update_updated_at_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ language 'plpgsql';

CREATE TRIGGER update_tenant_configurations_updated_at 
    BEFORE UPDATE ON tenant_configurations 
    FOR EACH ROW 
    EXECUTE FUNCTION update_updated_at_column();

-- Switch to tenant1 database and create tenant-specific structure
\c ecommerce_tenant1;

-- Create tenant-specific tables (same structure as main database)
CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    password VARCHAR(100),
    provider VARCHAR(50) DEFAULT 'local',
    provider_id VARCHAR(100),
    image_url VARCHAR(255),
    status VARCHAR(20) DEFAULT 'ACTIVE',
    email_verified BOOLEAN DEFAULT FALSE,
    account_non_locked BOOLEAN DEFAULT TRUE,
    account_non_expired BOOLEAN DEFAULT TRUE,
    credentials_non_expired BOOLEAN DEFAULT TRUE,
    enabled BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS roles (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(200),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id)
);

-- Create indexes for tenant1
CREATE INDEX idx_users_email_tenant1 ON users(email);
CREATE INDEX idx_users_status_tenant1 ON users(status);
CREATE INDEX idx_roles_name_tenant1 ON roles(name);

-- Insert default roles for tenant1
INSERT INTO roles (name, description) VALUES 
    ('USER', 'Regular user role'),
    ('MANAGER', 'Tenant manager role') 
ON CONFLICT DO NOTHING;

-- Switch to tenant2 database and create structure
\c ecommerce_tenant2;

-- Create same structure for tenant2
CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    password VARCHAR(100),
    provider VARCHAR(50) DEFAULT 'local',
    provider_id VARCHAR(100),
    image_url VARCHAR(255),
    status VARCHAR(20) DEFAULT 'ACTIVE',
    email_verified BOOLEAN DEFAULT FALSE,
    account_non_locked BOOLEAN DEFAULT TRUE,
    account_non_expired BOOLEAN DEFAULT TRUE,
    credentials_non_expired BOOLEAN DEFAULT TRUE,
    enabled BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS roles (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(200),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id)
);

-- Create indexes for tenant2
CREATE INDEX idx_users_email_tenant2 ON users(email);
CREATE INDEX idx_users_status_tenant2 ON users(status);
CREATE INDEX idx_roles_name_tenant2 ON roles(name);

-- Insert default roles for tenant2
INSERT INTO roles (name, description) VALUES 
    ('USER', 'Regular user role'),
    ('MANAGER', 'Tenant manager role') 
ON CONFLICT DO NOTHING;

-- Switch to tenant3 database and create structure
\c ecommerce_tenant3;

-- Create same structure for tenant3
CREATE TABLE IF NOT EXISTS users (
    id BIGSERIAL PRIMARY KEY,
    email VARCHAR(100) NOT NULL UNIQUE,
    name VARCHAR(100) NOT NULL,
    password VARCHAR(100),
    provider VARCHAR(50) DEFAULT 'local',
    provider_id VARCHAR(100),
    image_url VARCHAR(255),
    status VARCHAR(20) DEFAULT 'ACTIVE',
    email_verified BOOLEAN DEFAULT FALSE,
    account_non_locked BOOLEAN DEFAULT TRUE,
    account_non_expired BOOLEAN DEFAULT TRUE,
    credentials_non_expired BOOLEAN DEFAULT TRUE,
    enabled BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS roles (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(50) NOT NULL UNIQUE,
    description VARCHAR(200),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE IF NOT EXISTS user_roles (
    user_id BIGINT NOT NULL,
    role_id BIGINT NOT NULL,
    PRIMARY KEY (user_id, role_id)
);

-- Create indexes for tenant3
CREATE INDEX idx_users_email_tenant3 ON users(email);
CREATE INDEX idx_users_status_tenant3 ON users(status);
CREATE INDEX idx_roles_name_tenant3 ON roles(name);

-- Insert default roles for tenant3
INSERT INTO roles (name, description) VALUES 
    ('USER', 'Regular user role'),
    ('MANAGER', 'Tenant manager role') 
ON CONFLICT DO NOTHING;

-- Create triggers for all tenant databases
\c ecommerce_tenant1;
CREATE TRIGGER update_users_updated_at_tenant1 
    BEFORE UPDATE ON users 
    FOR EACH ROW 
    EXECUTE FUNCTION update_updated_at_column();
CREATE TRIGGER update_roles_updated_at_tenant1 
    BEFORE UPDATE ON roles 
    FOR EACH ROW 
    EXECUTE FUNCTION update_updated_at_column();

\c ecommerce_tenant2;
CREATE TRIGGER update_users_updated_at_tenant2 
    BEFORE UPDATE ON users 
    FOR EACH ROW 
    EXECUTE FUNCTION update_updated_at_column();
CREATE TRIGGER update_roles_updated_at_tenant2 
    BEFORE UPDATE ON roles 
    FOR EACH ROW 
    EXECUTE FUNCTION update_updated_at_column();

\c ecommerce_tenant3;
CREATE TRIGGER update_users_updated_at_tenant3 
    BEFORE UPDATE ON users 
    FOR EACH ROW 
    EXECUTE FUNCTION update_updated_at_column();
CREATE TRIGGER update_roles_updated_at_tenant3 
    BEFORE UPDATE ON roles 
    FOR EACH ROW 
    EXECUTE FUNCTION update_updated_at_column();

-- Return to shared database
\c ecommerce_shared;
