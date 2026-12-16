create table users
(
    id            uuid primary key,
    email         varchar(255) not null unique,
    password_hash varchar(255) not null,
    created_at    timestamptz  not null default now()
);

alter table account add column owner_id uuid references users(id);

create index idx_account_owner_id on account(owner_id);