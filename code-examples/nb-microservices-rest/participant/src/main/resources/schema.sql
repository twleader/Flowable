create table if not exists result_log (
    op_id varchar(100) primary key,
    request_body varchar(2048) not null,
    response_body varchar(2048) not null
);
create table if not exists reservation (
    app_no varchar(40) primary key, amount bigint not null, state varchar(16) not null
);
create table if not exists policy (
    app_no varchar(40) primary key, amount bigint not null, policy_no varchar(80) unique not null
);
