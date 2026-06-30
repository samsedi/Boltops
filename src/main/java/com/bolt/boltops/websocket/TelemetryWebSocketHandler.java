package com.bolt.boltops.websocket;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.TextWebSocketHandler;

import java.io.IOException;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Logger;

@Component
public class TelemetryWebSocketHandler extends TextWebSocketHandler {

    private static final Logger logger = Logger.getLogger(TelemetryWebSocketHandler.class.getName());
    
    // Store active connections
    private final Set<WebSocketSession> sessions = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private final DateTimeFormatter timeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss");

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        sessions.add(session);
        logger.info("New WebSocket connection established: " + session.getId());
        
        // Send initial connection success message
        String logJson = String.format("{\"timestamp\":\"%s\",\"type\":\"system\",\"message\":\"WEBSOCKET SECURE TUNNEL ESTABLISHED\"}", 
            LocalTime.now().format(timeFormatter));
        session.sendMessage(new TextMessage(logJson));
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        sessions.remove(session);
        logger.info("WebSocket connection closed: " + session.getId());
    }
    
    @Scheduled(fixedRate = 5000)
    public void streamTelemetryLogs() {
        if (sessions.isEmpty()) {
            return;
        }

        String[] mockEvents = {
            "GOSSIP: RECEIVED 12 NEW CHANNEL UPDATES",
            "HTLC ROUTING: SUCCESS 420 SATS -> PEER_9",
            "MEMPOOL: FEE RATE SPIKE DETECTED",
            "SYNC: BLOCKCHAIN AT HEIGHT 842915"
        };
        
        String event = mockEvents[(int) (Math.random() * mockEvents.length)];
        String logJson = String.format("{\"timestamp\":\"%s\",\"type\":\"info\",\"message\":\"%s\"}", 
            LocalTime.now().format(timeFormatter), event);

        TextMessage message = new TextMessage(logJson);
        for (WebSocketSession session : sessions) {
            try {
                if (session.isOpen()) {
                    session.sendMessage(message);
                }
            } catch (IOException e) {
                logger.severe("Failed to send WebSocket message: " + e.getMessage());
            }
        }
    }

    public void broadcastLog(String type, String message) {
        if (sessions.isEmpty()) {
            return;
        }

        String logJson = String.format("{\"timestamp\":\"%s\",\"type\":\"%s\",\"message\":\"%s\"}", 
            LocalTime.now().format(timeFormatter), type, message.replace("\"", "\\\""));

        TextMessage textMessage = new TextMessage(logJson);
        for (WebSocketSession session : sessions) {
            try {
                if (session.isOpen()) {
                    session.sendMessage(textMessage);
                }
            } catch (IOException e) {
                logger.severe("Failed to broadcast WebSocket message: " + e.getMessage());
            }
        }
    }
}
