CREATE TABLE transfer
(
    id              uuid primary key,
    from_account_id uuid           not null,
    to_account_id   uuid           not null,
    amount          numeric(19, 2) not null,
    currency        varchar(3)     not null,
    status          varchar(20)    not null,
    created_at      timestamptz    not null default now(),
    constraint transfer_amount_not_negative_or_zero check ( amount > 0 ),
    constraint transfer_between_different_accounts check ( from_account_id <> to_account_id ),
    constraint fk_transfer_from_account foreign key (from_account_id) references account (id),
    constraint fk_transfer_to_account foreign key (to_account_id) references account (id)
);

create table ledger_entry
(
    id          uuid primary key,
    account_id  uuid           not null,
    transfer_id uuid           not null,
    amount      numeric(19, 2) not null,
    direction   varchar(10)    not null,
    created_at  timestamptz    not null default now(),
    constraint fk_ledger_account_id foreign key (account_id) references account (id),
    constraint fk_ledger_transfer_id foreign key (transfer_id) references transfer (id),
    constraint ledger_amount_not_negative_or_zero check ( amount > 0 ),
    constraint ledger_direction_only_words check (direction in ('DEBIT', 'CREDIT'))
);

create index idx_ledger_entry_account_created on ledger_entry(account_id, created_at);