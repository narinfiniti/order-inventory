package com.example.bfforchestrator.service;

import com.google.firebase.messaging.FirebaseMessaging;
import com.google.firebase.messaging.Message;
import com.google.firebase.messaging.Notification;
import org.springframework.stereotype.Service;

@Service
public class NotificationService {
  public void notifyFrontend(String userToken, String title, String body) {
    Message message = Message.builder()
        .setToken(userToken)
        .setNotification(Notification.builder().setTitle(title).setBody(body).build())
        .build();
    FirebaseMessaging.getInstance().sendAsync(message);
  }
}
