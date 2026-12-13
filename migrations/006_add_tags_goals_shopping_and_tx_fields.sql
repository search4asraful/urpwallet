CREATE TABLE IF NOT EXISTS tags (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    color TEXT NOT NULL DEFAULT '#10B981',
    note TEXT,
    status TEXT NOT NULL DEFAULT 'active',
    created_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS goals (
    id TEXT PRIMARY KEY,
    name TEXT NOT NULL,
    target_amount REAL NOT NULL,
    current_amount REAL NOT NULL DEFAULT 0.0,
    currency TEXT NOT NULL DEFAULT 'BDT',
    deadline TEXT,
    color TEXT NOT NULL DEFAULT '#10B981',
    icon TEXT NOT NULL DEFAULT 'Target',
    note TEXT,
    status TEXT NOT NULL DEFAULT 'active',
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

CREATE TABLE IF NOT EXISTS shopping_items (
    id TEXT PRIMARY KEY,
    title TEXT NOT NULL,
    quantity TEXT NOT NULL DEFAULT '1',
    estimated_price REAL,
    currency TEXT NOT NULL DEFAULT 'BDT',
    category TEXT NOT NULL DEFAULT 'General',
    note TEXT,
    is_checked INTEGER NOT NULL DEFAULT 0,
    priority TEXT NOT NULL DEFAULT 'normal',
    created_at TEXT NOT NULL,
    updated_at TEXT NOT NULL
);

ALTER TABLE transactions ADD COLUMN warranty_in_month INTEGER NOT NULL DEFAULT 0;
ALTER TABLE transactions ADD COLUMN tag_ids TEXT NOT NULL DEFAULT '[]';
