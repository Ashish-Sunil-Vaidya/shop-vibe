package com.ecommerce.shopvibe.notification.service;

import com.ecommerce.shopvibe.common.exception.ResourceNotFoundException;
import com.ecommerce.shopvibe.notification.dto.NotificationDto;
import com.ecommerce.shopvibe.notification.dto.NotificationSummaryResponse;
import com.ecommerce.shopvibe.notification.model.Notification;
import com.ecommerce.shopvibe.notification.model.NotificationType;
import com.ecommerce.shopvibe.notification.repository.NotificationRepository;
import com.ecommerce.shopvibe.user.model.Role;
import com.ecommerce.shopvibe.user.model.User;
import com.ecommerce.shopvibe.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final UserRepository userRepository;

    public NotificationService(NotificationRepository notificationRepository,
                               UserRepository userRepository) {
        this.notificationRepository = notificationRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public NotificationSummaryResponse getUserNotificationSummary(User user) {
        List<Notification> list = notificationRepository.findByUserIdOrderByCreatedAtDesc(user.getId());
        long unread = notificationRepository.countByUserIdAndReadFalse(user.getId());

        List<NotificationDto> dtos = list.stream()
                .map(NotificationDto::fromEntity)
                .collect(Collectors.toList());

        return new NotificationSummaryResponse(unread, dtos);
    }

    @Transactional
    public NotificationDto markAsRead(Long id, User user) {
        Notification notification = notificationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found with ID: " + id));

        if (notification.getUser() != null && !notification.getUser().getId().equals(user.getId()) && user.getRole() != Role.ADMIN) {
            throw new IllegalArgumentException("Unauthorized to update this notification");
        }

        notification.setRead(true);
        Notification saved = notificationRepository.save(notification);
        return NotificationDto.fromEntity(saved);
    }

    @Transactional
    public void markAllAsRead(User user) {
        List<Notification> unreadList = notificationRepository.findByUserIdAndReadFalse(user.getId());
        for (Notification n : unreadList) {
            n.setRead(true);
        }
        notificationRepository.saveAll(unreadList);
    }

    @Transactional
    public Notification sendNotification(User user, String title, String message, NotificationType type, String referenceId) {
        Notification notification = new Notification(user, title, message, type, referenceId);
        return notificationRepository.save(notification);
    }

    @Transactional
    public void notifyRole(Role role, String title, String message, NotificationType type, String referenceId) {
        List<User> targetUsers = userRepository.findByRole(role);
        for (User u : targetUsers) {
            notificationRepository.save(new Notification(u, title, message, type, referenceId));
        }
    }
}
