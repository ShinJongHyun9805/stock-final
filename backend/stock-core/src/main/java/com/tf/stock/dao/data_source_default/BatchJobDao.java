package com.tf.stock.dao.data_source_default;

import com.tf.stock.common.exception.NotFoundException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class BatchJobDao {
    public static final String WATCH = "WATCH_DAILY_COLLECTION";
    private final JdbcTemplate db;

    public record Job(String jobCode, String jobName, String cronExpression, String timezone, String useYn) {}

    public Job get(String code) {
        return db.query("""
                select job_code, job_name, cron_expression, timezone, use_yn from batch_job where job_code=?
                """, (rs, i) -> new Job(rs.getString(1), rs.getString(2), rs.getString(3),
                rs.getString(4), rs.getString(5)), code).stream().findFirst()
                .orElseThrow(() -> new NotFoundException("잡 정의가 없습니다."));
    }

    public List<Job> active() {
        return db.query("""
                select job_code, job_name, cron_expression, timezone, use_yn
                from batch_job where use_yn='Y' order by job_code
                """, (rs, i) -> new Job(rs.getString(1), rs.getString(2), rs.getString(3),
                rs.getString(4), rs.getString(5)));
    }

    public boolean enabled(String code) {
        return Boolean.TRUE.equals(db.queryForObject(
                "select exists(select 1 from batch_job where job_code=? and use_yn='Y')", Boolean.class, code));
    }

    @Transactional
    public Job setUseYn(String code, String useYn) {
        db.update("update batch_job set use_yn=?, updated_at=now() where job_code=? and use_yn<>?",
                useYn, code, useYn);
        return get(code);
    }
}
