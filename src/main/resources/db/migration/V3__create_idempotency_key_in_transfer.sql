alter table transfer add column idempotency_key uuid;
alter table transfer add constraint uq_transfer_idempotency_key unique (idempotency_key);