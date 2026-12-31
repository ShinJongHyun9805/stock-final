package com.tf.stock.dao.data_source_default;

import com.tf.stock.dao.data_source_default.BatchJobDao;
import java.time.LocalDate;
import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.ConnectionCallback;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

@Repository
@RequiredArgsConstructor
public class BatchRunDao {
    private final JdbcTemplate db;

    // 연결 단위 잠금만 유지하고 외부 요청 중에는 트랜잭션을 열지 않는다.
    public void exclusively(String code, Runnable work) {
        db.execute((ConnectionCallback<Void>) connection -> {
            try (var statement = connection.prepareStatement("select pg_try_advisory_lock(73493,?)");
                 var unlock = connection.prepareStatement("select pg_advisory_unlock(73493,?)")) {
                int key = BatchJobDao.WATCH.equals(code) ? 20261230 : code.hashCode();
                statement.setInt(1, key);
                unlock.setInt(1, key);
                try (var result = statement.executeQuery()) {
                    if (!result.next() || !result.getBoolean(1)) return null;
                }
                try {
                    work.run();
                } finally {
                    unlock.execute();
                }
            }
            return null;
        });
    }

    @Transactional
    public long start(String code, LocalDate through, int count) {
        db.update("""
                update batch_run set status='INTERRUPTED',finished_at=localtimestamp,updated_at=localtimestamp
                where batch_type=? and status='RUNNING'
                """, code);
        return db.queryForObject("""
                insert into batch_run(created_at,updated_at,batch_type,failed_count,started_at,status,
                    success_count,target_date,total_count)
                values (localtimestamp,localtimestamp,?,0,localtimestamp,'RUNNING',0,?,?) returning batch_run_id
                """, Long.class, code, through, count);
    }

    public void finish(long run, String status) {
        db.update("""
                update batch_run set status=?,finished_at=localtimestamp,updated_at=localtimestamp
                where batch_run_id=?
                """, status, run);
    }
}
