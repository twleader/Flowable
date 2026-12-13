-- Single-tenant, one submission per application number. H2 lab only.
create table if not exists nb_case (
    application_no varchar(40) primary key,
    process_id varchar(80) unique,
    rule_version varchar(32) not null,
    route varchar(16) not null,
    policy_no varchar(80) unique
);

create table if not exists nb_decision (
    task_id varchar(80) primary key,
    process_id varchar(80) not null,
    step varchar(40) not null,
    actor varchar(64) not null,
    decision varchar(32) not null,
    recorded_at timestamp with time zone not null
);

create table if not exists nb_outbox (
    event_id varchar(120) primary key,
    process_id varchar(80) not null,
    event_type varchar(32) not null,
    valid_until timestamp with time zone not null
);

-- 第 7 章的獨立實驗。每個照會識別碼綁定一個獨立流程實例。
create table if not exists lab_request (
    request_ref varchar(64) primary key,
    process_id varchar(80) not null unique,
    received_event varchar(64) unique
);

create table if not exists lab_inbox (
    event_id varchar(64) primary key,
    request_ref varchar(64) not null,
    state varchar(16) not null
);

-- 兩個 HTTP 模式共用。由後端填入，核決時不得由前端重送金額或分公司。
create table if not exists nb_scope (
    process_id varchar(80) primary key references nb_case(process_id),
    branch varchar(24) not null,
    amount bigint not null,
    started_by varchar(64) not null,
    started_at timestamp with time zone default current_timestamp not null
);

create table if not exists dispatch (
    op_id varchar(100) primary key, process_id varchar(80) not null,
    command_body varchar(2048) not null, outcome varchar(64) not null
);
