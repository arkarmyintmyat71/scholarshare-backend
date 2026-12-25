package com.scholarshare.scholarshare_backend.services.implementation;

import com.scholarshare.scholarshare_backend.dto.responses.NotificationResponse;
import com.scholarshare.scholarshare_backend.entities.Notification;
import com.scholarshare.scholarshare_backend.exceptions.NotFoundException;
import com.scholarshare.scholarshare_backend.mappers.NotificationMapper;
import com.scholarshare.scholarshare_backend.repositories.NotificationRepo;
import com.scholarshare.scholarshare_backend.securities.CurrentUser;
import com.scholarshare.scholarshare_backend.services.NotificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepo notificationRepo;
    private final CurrentUser currentUser;
    private final NotificationMapper notificationMapper;

    @Override
    @Transactional(readOnly = true)
    public List<NotificationResponse> latest() {
        return notificationMapper.toResponses(
                notificationRepo.findTop50ByRecipientIdOrderByCreatedAtDesc(currentUser.require().getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public long unreadCount() {
        return notificationRepo.countByRecipientIdAndReadFalse(currentUser.require().getId());
    }

    @Override
    @Transactional
    public void markRead(Long id) {
        // Someone else's notification answers "not found".
        Notification notification = notificationRepo.findByIdAndRecipientId(id, currentUser.require().getId())
                .orElseThrow(() -> new NotFoundException("Notification not found"));
        notification.setRead(true);
    }

    @Override
    @Transactional
    public void markAllRead() {
        notificationRepo.findByRecipientIdAndReadFalse(currentUser.require().getId())
                .forEach(notification -> notification.setRead(true));
    }
}
