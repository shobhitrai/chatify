package com.sbit.chatify.service.impl;

import com.sbit.chatify.constant.MessageConstant;
import com.sbit.chatify.constant.SocketConstant;
import com.sbit.chatify.model.SocketResponse;
import com.sbit.chatify.service.NotificationService;
import com.sbit.chatify.service.SocketService;
import com.sbit.chatify.utility.ApplicationShutdownState;
import com.sbit.chatify.websocket.SocketUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.WebSocketSession;

import java.io.EOFException;
import java.io.IOException;
import java.util.Optional;

@Slf4j
@Service
public class SocketServiceImpl implements SocketService {

    @Autowired
    private NotificationService notificationService;

    @Override
    public void register(WebSocketSession session) {
        try {
            String userId = extractUserId(session);

            if (userId == null) {
                log.warn("WebSocket registration failed: userId missing");
                safeClose(session, CloseStatus.NOT_ACCEPTABLE);
                return;
            }

            SocketUtil.addConnection(userId, session);
            notificationService.sendOnlineNotificationToContacts(userId);

            log.info("WebSocket connected | userId={} | sessionId={} | total={}",
                    userId, session.getId(), SocketUtil.getConnectionSize());

        } catch (Exception e) {
            log.error("WebSocket registration error", e);
            safeClose(session, CloseStatus.SERVER_ERROR);
        }
    }

    @Override
    public boolean validateHttpSession(WebSocketSession session) {
        try {
            String userId = extractUserId(session);

            if (userId == null) {
                log.warn("Invalid HttpSession detected");
                sendInvalidSessionAndClose(session);
                return false;
            }
            return true;
        } catch (Exception e) {
            log.error("Exception in validateHttpSession {}", e.getMessage());
            return false;
        }
    }

    @Override
    public void transportError(WebSocketSession session, Throwable exception) {
        try {
            log.debug("Transport error | sessionId={}", session.getId());
            if (ApplicationShutdownState.isShuttingDown())
                return;

            String userId = SocketUtil.getUserIdFromConnection(session);

            if (exception instanceof EOFException) {
                log.debug("Client disconnected abruptly | sessionId={} | userId={}", session.getId(), userId);
            } else {
                log.warn("WebSocket transport error | sessionId={} | userId={}", session.getId(), userId);
            }
        } catch (Exception e) {
            log.error("Exception in transportError {}", e.getMessage());
        }

    }

    @Override
    public void closeConnection(WebSocketSession session, CloseStatus status) {
        try {
            String userId = SocketUtil.getUserIdFromConnection(session);

            log.info("WebSocket closing | userId={} | code={} | reason={}",
                    userId, status.getCode(), status.getReason());

            safeClose(session, status);
            if (ApplicationShutdownState.isShuttingDown()) {
                log.info("Application is shutting down, skipping offline notification");
                return;
            }
            notificationService.sendOfflineNotificationToContacts(userId);
        } catch (Exception e) {
            log.error("Exception in closeConnection {}", e.getMessage());
        }

    }

    /* ================= INTERNAL ================= */

    private void sendInvalidSessionAndClose(WebSocketSession session) {
        String userId = SocketUtil.getUserIdFromConnection(session);

        if (userId != null) {
            SocketUtil.send(SocketResponse.builder()
                    .type(SocketConstant.INVALID_SESSION)
                    .userId(userId)
                    .build());
        }
        safeClose(session, CloseStatus.NORMAL);
    }

    private void safeClose(WebSocketSession session, CloseStatus status) {
        try {
            String userId = SocketUtil.getUserIdFromConnection(session);
            if (userId != null) {
                SocketUtil.removeConnection(userId);
            }

            if (session != null && session.isOpen()) {
                session.close(status);
            }

        } catch (IOException e) {
            log.error("Error closing WebSocket", e);
        }
    }

    private String extractUserId(WebSocketSession session) {
        return Optional.ofNullable(session.getAttributes().get(MessageConstant.USER_ID))
                .map(Object::toString)
                .orElse(null);
    }
}
