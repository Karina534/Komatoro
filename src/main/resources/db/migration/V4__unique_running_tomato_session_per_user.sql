create unique index if not exists uk_tomato_sessions_user_running
    on tomato_sessions (user_id)
    where status = 'RUNNING';

