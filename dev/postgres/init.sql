create table if not exists client (
    id          uuid        primary key,
    name        varchar     not null unique,
    created_at  timestamptz not null
);

insert into client (id, name, created_at) values ('f6cdb006-7791-4c4e-a8ab-447973889172', 'devices', now());
