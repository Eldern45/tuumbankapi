package com.tuum.bankapi.messaging.outbox;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.UUID;

@Mapper
public interface OutboxMapper {

    @Insert("""
            INSERT INTO outbox (routing_key, payload)
            VALUES (#{routingKey}, #{payload}::jsonb)
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id", keyColumn = "id")
    void insert(OutboxEntry entry);

    @Select("""
            SELECT id, routing_key, payload, created_at, sent_at
            FROM outbox
            WHERE sent_at IS NULL
            ORDER BY created_at
            LIMIT #{limit}
            FOR UPDATE SKIP LOCKED
            """)
    List<OutboxEntry> findUnsent(@Param("limit") int limit);

    @Update("""
            UPDATE outbox
            SET sent_at = now()
            WHERE id = #{id}
            """)
    void markSent(@Param("id") UUID id);
}
