package com.translate.websocket;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.translate.asr.VoskRecognizer;
import com.translate.model.SubtitleMessage;
import com.translate.translate.BaiduTranslator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import org.vosk.Recognizer;
import org.springframework.web.socket.BinaryMessage;
import org.springframework.web.socket.CloseStatus;
import org.springframework.web.socket.TextMessage;
import org.springframework.web.socket.WebSocketSession;
import org.springframework.web.socket.handler.AbstractWebSocketHandler;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Component
public class AudioWebSocketHandler extends AbstractWebSocketHandler {

    private static final Logger log = LoggerFactory.getLogger(AudioWebSocketHandler.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    private final VoskRecognizer voskRecognizer;
    private final BaiduTranslator translator;
    private final Map<String, SessionState> sessions = new ConcurrentHashMap<>();

    public AudioWebSocketHandler(VoskRecognizer voskRecognizer, BaiduTranslator translator) {
        this.voskRecognizer = voskRecognizer;
        this.translator = translator;
    }

    @Override
    public void afterConnectionEstablished(WebSocketSession session) throws Exception {
        log.info("WebSocket connected: {}", session.getId());
        Recognizer recognizer = voskRecognizer.createRecognizer();
        sessions.put(session.getId(), new SessionState(recognizer));
        sendJson(session, SubtitleMessage.ready());
    }

    @Override
    protected void handleBinaryMessage(WebSocketSession session, BinaryMessage message) throws Exception {
        SessionState state = sessions.get(session.getId());
        if (state == null) return;

        ByteBuffer buffer = message.getPayload().order(ByteOrder.LITTLE_ENDIAN);
        byte[] pcm = new byte[buffer.remaining()];
        buffer.get(pcm);

        if (pcm.length == 0) return;

        // Feed PCM to Vosk
        boolean hasResult = state.recognizer.acceptWaveForm(pcm, pcm.length);
        state.lastActivity = System.currentTimeMillis();

        // Get partial result (interim recognition)
        String partialJson = state.recognizer.getPartialResult();
        if (partialJson != null && !partialJson.isEmpty()) {
            String text = extractText(partialJson);
            if (text != null && !text.isBlank()) {
                String translated = translator.translate(text, "auto");
                sendJson(session, SubtitleMessage.partial(text, translated));
            }
        }

        // Get final result (complete utterance)
        if (hasResult) {
            String resultJson = state.recognizer.getResult();
            if (resultJson != null && !resultJson.isEmpty()) {
                String text = extractText(resultJson);
                if (text != null && !text.isBlank()) {
                    state.finalHistory.append(text).append(" ");
                    String translated = translator.translate(text, "auto");
                    sendJson(session, SubtitleMessage.finalResult(text, translated));
                }
            }
        }
    }

    @Override
    protected void handleTextMessage(WebSocketSession session, TextMessage message) throws Exception {
        String payload = message.getPayload();
        if ("reset".equals(payload)) {
            SessionState state = sessions.get(session.getId());
            if (state != null) {
                state.recognizer.reset();
            }
        }
    }

    @Override
    public void afterConnectionClosed(WebSocketSession session, CloseStatus status) throws Exception {
        log.info("WebSocket disconnected: {} (status={})", session.getId(), status);
        SessionState state = sessions.remove(session.getId());
        if (state != null) {
            state.recognizer.close();
        }
    }

    @Override
    public void handleTransportError(WebSocketSession session, Throwable exception) throws Exception {
        log.error("WebSocket error for session {}: {}", session.getId(), exception.getMessage());
        SessionState state = sessions.remove(session.getId());
        if (state != null) {
            state.recognizer.close();
        }
    }

    private void sendJson(WebSocketSession session, SubtitleMessage msg) throws IOException {
        if (session.isOpen()) {
            String json = MAPPER.writeValueAsString(msg);
            session.sendMessage(new TextMessage(json));
        }
    }

    private String extractText(String json) {
        try {
            JsonNode node = MAPPER.readTree(json);
            JsonNode textNode = node.has("partial") ? node.get("partial") : node.get("text");
            return textNode != null ? textNode.asText("").trim() : "";
        } catch (Exception e) {
            return "";
        }
    }

    private static class SessionState {
        final Recognizer recognizer;
        final StringBuilder finalHistory = new StringBuilder();
        long lastActivity;

        SessionState(Recognizer recognizer) {
            this.recognizer = recognizer;
            this.lastActivity = System.currentTimeMillis();
        }
    }
}
