package com.example.parceldelivery.repository;

import com.example.parceldelivery.dto.response.IntakeResponse;
import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class IntakeRepository {
    private final JdbcTemplate db;

    public IntakeRepository(JdbcTemplate db) { this.db = db; }

    public List<IntakeResponse> find(Long parcelId, int limit) {
        return db.query("""
                select parcel_id,sender_city,recipient_city,registered_at,received_at
                from delivery_intake where parcel_id=coalesce(?,parcel_id)
                order by received_at, parcel_id limit ?
                """, (rs, i) -> new IntakeResponse(rs.getLong(1), rs.getString(2), rs.getString(3),
                rs.getTimestamp(4).toInstant(), rs.getTimestamp(5).toInstant()), parcelId, limit);
    }
}
