begin;

insert into menu (
    code,
    name,
    path,
    icon_name,
    display_order,
    active,
    created_at,
    updated_at
) values
    ('DASHBOARD', '대시보드', '/dashboard', 'LayoutDashboard', 1, true, now(), now()),
    ('BAROMETER', 'ETF 바로미터', '/barometer', 'BarChart3', 2, true, now(), now()),
    ('BAROMETER2', 'ETF 바로미터2', '/barometer2', 'ListOrdered', 3, true, now(), now()),
    ('ETF', 'ETF 관리', '/etf', 'ListOrdered', 4, true, now(), now())
on conflict (code) do update
set
    name = excluded.name,
    path = excluded.path,
    icon_name = excluded.icon_name,
    display_order = excluded.display_order,
    active = true,
    updated_at = now();

update menu
set
    active = false,
    updated_at = now()
where code not in ('DASHBOARD', 'BAROMETER', 'BAROMETER2', 'ETF');

commit;
