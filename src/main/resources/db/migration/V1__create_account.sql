
CREATE TABLE account(
                        id uuid PRIMARY KEY,
                        currency varchar(3) NOT NULL,
                        balance numeric(19,2) NOT NULL DEFAULT 0,
                        version bigint NOT NULL DEFAULT 0,
                        created_at timestamptz NOT NULL DEFAULT now(),
                        CONSTRAINT account_balance_not_negative CHECK (balance >= 0)
);