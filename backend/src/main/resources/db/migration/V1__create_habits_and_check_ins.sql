-- Habits and their daily check-ins. See AGENTS.md "Data model".

create table habits (
    id         bigserial    primary key,
    name       varchar(60)  not null,
    created_at timestamptz  not null default now()
);

create table check_ins (
    id         bigserial    primary key,
    habit_id   bigint       not null references habits (id) on delete cascade,
    -- A client-local calendar day (YYYY-MM-DD); never converted through a time zone.
    day        date         not null,
    created_at timestamptz  not null default now(),
    -- One check-in per habit per day. Its index (habit_id first) also serves lookups by habit.
    constraint uq_check_ins_habit_day unique (habit_id, day)
);
