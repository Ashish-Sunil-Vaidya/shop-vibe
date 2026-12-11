package com.ecommerce.shopvibe.email.controller;

import com.ecommerce.shopvibe.email.dto.EmailLogDto;
import com.ecommerce.shopvibe.email.dto.TestEmailRequest;
import com.ecommerce.shopvibe.email.model.EmailLog;
import com.ecommerce.shopvibe.email.service.EmailService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin/mail")
@PreAuthorize("hasRole('ADMIN')")
public class EmailController {

    private final EmailService emailService;

    public EmailController(EmailService emailService) {
        this.emailService = emailService;
    }

    @GetMapping("/logs")
    public ResponseEntity<List<EmailLogDto>> getEmailLogs() {
        List<EmailLogDto> logs = emailService.getRecentEmailLogs();
        return ResponseEntity.ok(logs);
    }

    @PostMapping("/test")
    public ResponseEntity<EmailLogDto> sendTestEmail(@Valid @RequestBody TestEmailRequest request) {
        EmailLog log = emailService.sendTestEmail(request.getTo(), request.getSubject(), request.getContent());
        return ResponseEntity.ok(EmailLogDto.fromEntity(log));
    }
}
