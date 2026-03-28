package com.example.studyspring.esb;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Select;

public interface IdempotentMapper {
    @Insert("INSERT INTO processed_messages(message_id, processed_at, payload) VALUES (#{messageId}, CURRENT_TIMESTAMP, #{payload})")
    void add(String messageId, String payload);

    @Select("SELECT EXISTS(SELECT 1 FROM processed_messages WHERE message_id = #{messageId})")
    boolean contains(String messageId);
}