package com.ecommerce.shopvibe.email.dto;

import com.ecommerce.shopvibe.email.model.EmailLog;
import java.time.LocalDateTime;

public class EmailLogDto {

    private Long id;
    private String recipient;
    private String subject;
    private String templateType;
    private String status;
    private String previewSnippet;
    private String errorMessage;
    private LocalDateTime createdAt;

    public EmailLogDto() {
    }

    public EmailLogDto(Long id, String recipient, String subject, String templateType, String status, String previewSnippet, String errorMessage, LocalDateTime createdAt) {
        this.id = id;
        this.recipient = recipient;
        this.subject = subject;
        this.templateType = templateType;
        this.status = status;
        this.previewSnippet = previewSnippet;
        this.errorMessage = errorMessage;
        this.createdAt = createdAt;
    }

    public static EmailLogDto fromEntity(EmailLog entity) {
        if (entity == null) return null;
        return new EmailLogDto(
                entity.getId(),
                entity.getRecipient(),
                entity.getSubject(),
                entity.getTemplateType(),
                entity.getStatus(),
                entity.getPreviewSnippet(),
                entity.getErrorMessage(),
                entity.getCreatedAt()
        );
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
