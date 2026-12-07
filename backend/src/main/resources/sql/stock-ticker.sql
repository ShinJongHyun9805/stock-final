create table if not exists stock_ticker (
    symbol varchar(20) primary key,
    name varchar(255) not null,
    english_name varchar(255),
    market varchar(12) not null
);
