alter table user_daily_stats
    add column if not exists version bigint not null default 0;

