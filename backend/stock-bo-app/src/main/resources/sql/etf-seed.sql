begin;

insert into etf_category (
    code,
    name,
    item_label,
    display_order,
    active,
    created_at,
    updated_at
) values
    ('SECTOR', '섹터', '섹터', 1, true, now(), now()),
    ('VALUE_GROWTH', '가치/성장', '구분', 2, true, now(), now()),
    ('GROWTH', '성장', '구분', 3, true, now(), now()),
    ('DIVIDEND', '배당', '구분', 4, true, now(), now()),
    ('INNOVATION', '혁신', '구분', 5, true, now(), now())
on conflict (code) do update
set
    name = excluded.name,
    item_label = excluded.item_label,
    display_order = excluded.display_order,
    active = true,
    updated_at = now();

with seed_etf(category_code, ticker, name, display_order) as (
    values
        ('SECTOR', 'XLK', '정보기술', 1),
        ('SECTOR', 'XLV', '헬스케어', 2),
        ('SECTOR', 'XLF', '금융', 3),
        ('SECTOR', 'XLC', '커뮤니케이션', 4),
        ('SECTOR', 'XLY', '소비순환재', 5),
        ('SECTOR', 'XLP', '경기방어주', 6),
        ('SECTOR', 'XLI', '산업재', 7),
        ('SECTOR', 'XLU', '유틸리티', 8),
        ('SECTOR', 'XLE', '에너지', 9),
        ('SECTOR', 'XLRE', '리츠', 10),
        ('SECTOR', 'XLB', '소재', 11),
        ('VALUE_GROWTH', 'VUG', '대형성장', 1),
        ('VALUE_GROWTH', 'IWP', '중형성장', 2),
        ('VALUE_GROWTH', 'VTV', '대형가치', 3),
        ('VALUE_GROWTH', 'VOE', '중형가치', 4),
        ('GROWTH', 'SOXX', '반도체', 1),
        ('GROWTH', 'SKYY', '클라우드', 2),
        ('GROWTH', 'AIQ', '인공지능', 3),
        ('GROWTH', 'CIBR', '사이버보안', 4),
        ('DIVIDEND', 'VIG', '기술배당', 1),
        ('DIVIDEND', 'SCHD', '배당성장', 2),
        ('DIVIDEND', 'VNQ', '리츠', 3),
        ('DIVIDEND', 'JEPQ', '커버드콜', 4),
        ('INNOVATION', 'BOTZ', '로봇', 1),
        ('INNOVATION', 'URA', '원전', 2),
        ('INNOVATION', 'IBIT', '비트코인', 3),
        ('INNOVATION', 'ARKK', '혁신', 4)
)
insert into etf (
    etf_category_id,
    ticker,
    name,
    provider,
    provider_symbol,
    display_order,
    active,
    created_at,
    updated_at
)
select
    c.etf_category_id,
    s.ticker,
    s.name,
    'TOSSINVEST',
    s.ticker,
    s.display_order,
    true,
    now(),
    now()
from seed_etf s
join etf_category c on c.code = s.category_code
on conflict (ticker) do update
set
    etf_category_id = excluded.etf_category_id,
    name = excluded.name,
    provider = excluded.provider,
    provider_symbol = excluded.provider_symbol,
    display_order = excluded.display_order,
    active = true,
    updated_at = now();

update etf_category
set
    active = false,
    updated_at = now()
where code not in ('SECTOR', 'VALUE_GROWTH', 'DIVIDEND', 'INNOVATION', 'GROWTH');

update etf
set
    active = false,
    updated_at = now()
where ticker not in (
    'XLK', 'XLV', 'XLF', 'XLC', 'XLY', 'XLP', 'XLI', 'XLU', 'XLE', 'XLRE', 'XLB',
    'VUG', 'IWP', 'VTV', 'VOE',
    'SOXX', 'SKYY', 'AIQ', 'CIBR',
    'VIG', 'SCHD', 'VNQ', 'JEPQ',
    'BOTZ', 'URA', 'IBIT', 'ARKK'
);

commit;
