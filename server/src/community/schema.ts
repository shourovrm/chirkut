const STATEMENTS = [
  "CREATE TABLE IF NOT EXISTS meta (name TEXT PRIMARY KEY, value TEXT NOT NULL)",
  // role is 'admin', 'member' or 'pending' (asked to join, not yet approved)
  `CREATE TABLE IF NOT EXISTS members (
    public_key TEXT PRIMARY KEY,
    role TEXT NOT NULL,
    profile TEXT NOT NULL,
    token_hash TEXT,
    push_address TEXT
  )`,
  `CREATE TABLE IF NOT EXISTS messages (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    recipient TEXT NOT NULL,
    body BLOB NOT NULL,
    received_at INTEGER NOT NULL
  )`,
  "CREATE INDEX IF NOT EXISTS messages_by_recipient ON messages (recipient, id)",
  `CREATE TABLE IF NOT EXISTS mailbox_rate (
    recipient TEXT PRIMARY KEY,
    minute INTEGER NOT NULL,
    sent INTEGER NOT NULL
  )`,
  `CREATE TABLE IF NOT EXISTS key_packages (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    owner TEXT NOT NULL,
    data TEXT NOT NULL
  )`,
  "CREATE INDEX IF NOT EXISTS key_packages_by_owner ON key_packages (owner, id)",
  "CREATE TABLE IF NOT EXISTS files (id TEXT PRIMARY KEY, created_at INTEGER NOT NULL)",
  `CREATE TABLE IF NOT EXISTS file_chunks (
    file_id TEXT NOT NULL,
    seq INTEGER NOT NULL,
    data BLOB NOT NULL,
    PRIMARY KEY (file_id, seq)
  )`,
];

export function createTables(sql: SqlStorage): void {
  for (const statement of STATEMENTS) {
    sql.exec(statement);
  }
}
