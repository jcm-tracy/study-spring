package com.example.studyspring.esb;

import org.apache.ibatis.annotations.Insert;

public interface BizMapper {
    @Insert("INSERT INTO business_payloads(message_id, payload) VALUES (#{messageId}, #{payload})")
    void insertPayload(String messageId, String payload);
}