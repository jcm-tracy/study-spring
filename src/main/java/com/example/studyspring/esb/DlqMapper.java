package com.example.studyspring.esb;

import org.apache.ibatis.annotations.Insert;

public interface DlqMapper {
    @Insert("INSERT INTO dlq_messages(message_id, payload, error_message, attempts) VALUES (#{messageId}, #{payload}, #{error}, #{attempts})")
    void saveToDlq(String messageId, String payload, String error, int attempts);
}