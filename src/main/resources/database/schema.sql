PRAGMA foreign_keys = ON;

CREATE TABLE IF NOT EXISTS admin (
    admin_id INTEGER PRIMARY KEY,
    username TEXT NOT NULL UNIQUE DEFAULT 'admin',
    password_hash TEXT NOT NULL DEFAULT 'adminpasswd123',
    created_at TEXT NOT NULL DEFAULT (datetime('now'))
);

INSERT INTO admin (username, password_hash, created_at)
SELECT 'admin', 'adminpasswd123', datetime('now')
WHERE NOT EXISTS (SELECT 1 FROM admin);

CREATE TABLE IF NOT EXISTS members (
    member_id INTEGER PRIMARY KEY AUTOINCREMENT,
    member_code TEXT NOT NULL UNIQUE,
    full_name TEXT NOT NULL,
    contact_number TEXT,
    email TEXT UNIQUE,
    date_registered TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'Active' CHECK(status IN ('Active', 'Inactive'))
);

CREATE TABLE IF NOT EXISTS membership_plans (
    plan_id INTEGER PRIMARY KEY AUTOINCREMENT,
    plan_name TEXT NOT NULL UNIQUE,
    duration_days INTEGER NOT NULL CHECK(duration_days > 0),
    standard_fee INTEGER NOT NULL CHECK(standard_fee >= 0),
    description TEXT,
    status TEXT NOT NULL DEFAULT 'Active' CHECK(status IN ('Active', 'Inactive'))
);

CREATE TABLE IF NOT EXISTS memberships (
    membership_id INTEGER PRIMARY KEY AUTOINCREMENT,
    membership_code TEXT NOT NULL UNIQUE,
    member_id INTEGER NOT NULL,
    plan_id INTEGER NOT NULL,
    start_date TEXT NOT NULL,
    end_date TEXT NOT NULL,
    base_fee INTEGER NOT NULL CHECK(base_fee >= 0),
    custom_fee INTEGER NOT NULL DEFAULT 0,
    total_fee INTEGER NOT NULL CHECK(total_fee >= 0),
    status TEXT NOT NULL DEFAULT 'Active' CHECK(status IN ('Active', 'Expired', 'Suspended', 'Cancelled')),
    CHECK(end_date >= start_date),
    CHECK(total_fee = base_fee + custom_fee),
    UNIQUE(membership_id, member_id),
    FOREIGN KEY (member_id) REFERENCES members(member_id),
    FOREIGN KEY (plan_id) REFERENCES membership_plans(plan_id)
);

CREATE TABLE IF NOT EXISTS payments (
    payment_id INTEGER PRIMARY KEY AUTOINCREMENT,
    payment_code TEXT NOT NULL UNIQUE,
    membership_id INTEGER NOT NULL,
    amount INTEGER NOT NULL CHECK(amount > 0),
    payment_method TEXT NOT NULL CHECK(payment_method IN ('Cash', 'Card')),
    amount_received INTEGER,
    change_amount INTEGER,
    payment_date TEXT NOT NULL,
    status TEXT NOT NULL DEFAULT 'Paid' CHECK(status IN ('Paid', 'Pending', 'Voided', 'Refunded')),
    FOREIGN KEY (membership_id) REFERENCES memberships(membership_id)
);

CREATE TABLE IF NOT EXISTS attendance (
    attendance_id INTEGER PRIMARY KEY AUTOINCREMENT,
    member_id INTEGER NOT NULL,
    membership_id INTEGER,
    check_in TEXT NOT NULL,
    check_out TEXT,
    access_result TEXT NOT NULL CHECK(access_result IN ('Granted', 'Denied')),
    denial_reason TEXT,
    UNIQUE(attendance_id, member_id),
    FOREIGN KEY (member_id) REFERENCES members(member_id),
    FOREIGN KEY (membership_id, member_id) REFERENCES memberships(membership_id, member_id)
);
