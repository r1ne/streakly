-- Accounts (F13): every habit now belongs to exactly one account.

create table accounts (
    id            bigserial    primary key,
    -- Stored trimmed and lower-cased by the app, so uniqueness is case-insensitive.
    email         varchar(254) not null,
    -- A bcrypt hash with its {bcrypt} prefix; never the password itself.
    password_hash varchar(100) not null,
    created_at    timestamptz  not null default now(),
    constraint uq_accounts_email unique (email),
    constraint ck_accounts_email_lower check (email = lower(email))
);

-- Habits created before accounts existed have no owner. They are removed (the user's
-- decision in F13); their check-ins go with them through the existing cascade.
delete from habits;

alter table habits
    add column account_id bigint not null references accounts (id) on delete cascade;

-- Serves the per-account list, which is ordered oldest first.
create index ix_habits_account_created on habits (account_id, created_at, id);
