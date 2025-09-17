create type device_type as enum ('GATEWAY', 'SWITCH', 'ACCESS_POINT');

create table if not exists device (
    id                  uuid        primary key,
    mac_address         varchar     not null        unique,
    device_type         device_type not null,
    uplink_mac_address  varchar,
    uplink_device_id    uuid                        references device(id),
    registered_at       timestamptz not null,
    registered_by       uuid        not null        references client(id)
);
