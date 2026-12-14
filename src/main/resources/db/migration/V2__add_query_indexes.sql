-- PostgreSQL does not index foreign keys automatically.
-- Every query in the app filters by the current user, and the dashboard filters by date range,
-- so these indexes back the most frequent lookups.

CREATE INDEX IF NOT EXISTS idx_categories_user_id ON categories (user_id);
CREATE INDEX IF NOT EXISTS idx_transactions_user_id_date ON transactions (user_id, date);
CREATE INDEX IF NOT EXISTS idx_transactions_category_id ON transactions (category_id);
