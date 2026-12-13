create table if not exists bus_outbox (
    message_id varchar(120) primary key,
    topic varchar(100) not null,
    app_no varchar(40) not null,
    payload varchar(2048) not null,
    queued_at timestamp with time zone default current_timestamp not null,
    sent_at timestamp with time zone
);
create table if not exists bus_inbox (
    message_id varchar(120) primary key,
    payload varchar(2048) not null,
    received_at timestamp with time zone default current_timestamp not null
);
