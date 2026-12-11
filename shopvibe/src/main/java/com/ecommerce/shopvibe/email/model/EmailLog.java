package com.ecommerce.shopvibe.email.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "email_logs")
public class EmailLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 180)
    private String recipient;

    @Column(nullable = false, length = 255)
    private String subject;

    @Column(name = "template_type", nullable = false, length = 60)
    private String templateType;

    @Column(nullable = false, length = 30)
    private String status; // SENT, SIMULATED_DEV, FAILED

    @Column(name = "preview_snippet", columnDefinition = "TEXT")
    private String previewSnippet;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public EmailLog() {
    }

    public EmailLog(String recipient, String subject, String templateType, String status, String previewSnippet, String errorMessage) {
        this.recipient = recipient;
        this.subject = subject;
        this.templateType = templateType;
        this.status = status;
        this.previewSnippet = previewSnippet;
        this.errorMessage = errorMessage;
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getRecipient() {
        return recipient;
    }

    public void setRecipient(String recipient) {
        this.recipient = recipient;
    }

    public String getSubject() {
        return subject;
    }

    public void setSubject(String subject) {
        this.subject = subject;
    }

    public String getTemplateType() {
        return templateType;
    }

    public void setTemplateType(String templateType) {
        this.templateType = templateType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getPreviewSnippet() {
        return previewSnippet;
    }

    public void setPreviewSnippet(String previewSnippet) {
        this.previewSnippet = previewSnippet;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
