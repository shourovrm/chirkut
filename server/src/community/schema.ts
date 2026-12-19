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
  // Handed out again and again when no ordinary package is left; one per member.
  "CREATE TABLE IF NOT EXISTS last_resort_key_packages (owner TEXT PRIMARY KEY, data TEXT NOT NULL)",
  // Takes of one member's packages by one taker in one hour; taker is a member key or 'token'.
  `CREATE TABLE IF NOT EXISTS key_package_takes (
    owner TEXT NOT NULL,
    taker TEXT NOT NULL,
    hour INTEGER NOT NULL,
    taken INTEGER NOT NULL,
    PRIMARY KEY (owner, taker)
  )`,
  // A member's loan of a mailbox. guest_key and token_hash are set when the guest uses the pass.
  `CREATE TABLE IF NOT EXISTS guests (
    pass_hash TEXT PRIMARY KEY,
    member_key TEXT NOT NULL,
    expires_at INTEGER NOT NULL,
    guest_key TEXT,
    token_hash TEXT
  )`,
  "CREATE INDEX IF NOT EXISTS guests_by_guest ON guests (guest_key)",
  // Signed admin decisions, in order; seq counts from 0. See records.ts.
  `CREATE TABLE IF NOT EXISTS admin_records (
    seq INTEGER PRIMARY KEY,
    action TEXT NOT NULL,
    subject TEXT NOT NULL,
    signer TEXT NOT NULL,
    data TEXT NOT NULL DEFAULT '',
    signature TEXT NOT NULL
  )`,
  "CREATE TABLE IF NOT EXISTS files (id TEXT PRIMARY KEY, created_at INTEGER NOT NULL)",
  // Who stored a file and how big it is, for the quotas; apart from files so old data needs no migration.
  "CREATE TABLE IF NOT EXISTS file_owners (file_id TEXT PRIMARY KEY, owner TEXT NOT NULL, size INTEGER NOT NULL)",
  "CREATE INDEX IF NOT EXISTS file_owners_by_owner ON file_owners (owner)",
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
