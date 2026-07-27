package com.placementradar.repository;

import com.placementradar.model.EmailRecord;
import com.placementradar.model.enums.ApplicationStage;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;
import java.util.Optional;

public interface EmailRecordRepository extends MongoRepository<EmailRecord, String> {

    Optional<EmailRecord> findByGmailMessageId(String gmailMessageId);

    List<EmailRecord> findByUserId(String userId);

    List<EmailRecord> findByUserIdAndStage(String userId, ApplicationStage stage);

    List<EmailRecord> findByUserIdAndOaDateTimeIsNotNull(String userId);
}
