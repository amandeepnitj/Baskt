package com.avee.baskt.inventory.upload;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;

import java.sql.PreparedStatement;

@Repository
public class UploadJobRepository {

    private final JdbcTemplate jdbc;

    public UploadJobRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public long create(long storeId, long uploaderId, int totalRows) {
        KeyHolder keys = new GeneratedKeyHolder();
        jdbc.update(con -> {
            PreparedStatement ps = con.prepareStatement("""
                INSERT INTO upload_jobs (store_id, uploader_id, status, total_rows)
                VALUES (?, ?, 'PENDING', ?)
                """, new String[]{"id"});
            ps.setLong(1, storeId);
            ps.setLong(2, uploaderId);
            ps.setInt(3, totalRows);
            return ps;
        }, keys);
        return keys.getKey().longValue();
    }

    public void markCompleted(long jobId, int successRows, int errorRows, String errorReport) {
        jdbc.update("""
            UPDATE upload_jobs
            SET status = ?, success_rows = ?, error_rows = ?, error_report = ?, finished_at = now()
            WHERE id = ?
            """,
                errorRows > 0 ? "FAILED" : "COMPLETED",
                successRows, errorRows, errorReport, jobId);
    }

    public java.util.Optional<UploadJob> findById(long id) {
        return jdbc.query("""
            SELECT id, store_id, uploader_id, status, total_rows, success_rows, error_rows, error_report, created_at
            FROM upload_jobs WHERE id = ?
            """,
                (rs, n) -> new UploadJob(
                        rs.getLong("id"), rs.getLong("store_id"), rs.getLong("uploader_id"),
                        rs.getString("status"), rs.getInt("total_rows"), rs.getInt("success_rows"),
                        rs.getInt("error_rows"), rs.getString("error_report"),
                        rs.getObject("created_at", java.time.OffsetDateTime.class)),
                id).stream().findFirst();
    }
}