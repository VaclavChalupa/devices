create table if not exists client (
    id          uuid        primary key,
    name        varchar     not null unique,
    created_at  timestamptz not null
);
