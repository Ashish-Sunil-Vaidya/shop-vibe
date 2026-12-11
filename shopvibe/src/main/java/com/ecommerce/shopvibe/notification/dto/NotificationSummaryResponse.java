package com.ecommerce.shopvibe.notification.dto;

import java.util.List;

public class NotificationSummaryResponse {

    private long unreadCount;
    private List<NotificationDto> notifications;

    public NotificationSummaryResponse() {
    }

    public NotificationSummaryResponse(long unreadCount, List<NotificationDto> notifications) {
        this.unreadCount = unreadCount;
        this.notifications = notifications;
    }

    public long getUnreadCount() {
        return unreadCount;
    }

    public void setUnreadCount(long unreadCount) {
        this.unreadCount = unreadCount;
    }

    public List<NotificationDto> getNotifications() {
        return notifications;
    }

    public void setNotifications(List<NotificationDto> notifications) {
        this.notifications = notifications;
    }
}
