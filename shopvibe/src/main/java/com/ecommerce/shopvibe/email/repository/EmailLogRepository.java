package com.ecommerce.shopvibe.email.repository;

import com.ecommerce.shopvibe.email.model.EmailLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EmailLogRepository extends JpaRepository<EmailLog, Long> {

    List<EmailLog> findTop50ByOrderByCreatedAtDesc();

    List<EmailLog> findByRecipientOrderByCreatedAtDesc(String recipient);
}
