CREATE TABLE currencies (
    id BIGSERIAL PRIMARY KEY,
    code VARCHAR(10) NOT NULL UNIQUE,
    rate NUMERIC(12, 4) NOT NULL CHECK (rate > 0)
);

CREATE TABLE categories (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    user_id BIGINT
);

CREATE TABLE records (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL,
    category_id BIGINT NOT NULL REFERENCES categories(id) ON DELETE CASCADE,
    currency_id BIGINT NOT NULL REFERENCES currencies(id),
    created_at TIMESTAMP WITH TIME ZONE NOT NULL,
    amount NUMERIC(12, 2) NOT NULL CHECK (amount > 0)
);

INSERT INTO currencies (code, rate) VALUES
    ('UAH', 1.0000),
    ('USD', 41.5000),
    ('EUR', 45.0000);
