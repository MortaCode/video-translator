package com.translate.model;

/**
 * JSON message sent from server to browser with subtitle data.
 */
public class SubtitleMessage {

    private String type;        // "partial", "final", "error", "ready"
    private String original;    // Original recognized text
    private String translated;  // Translated text
    private long timestamp;     // Server timestamp

    public SubtitleMessage() {
    }

    public SubtitleMessage(String type, String original, String translated) {
        this.type = type;
        this.original = original;
        this.translated = translated;
        this.timestamp = System.currentTimeMillis();
    }

    public static SubtitleMessage ready() {
        return new SubtitleMessage("ready", null, null);
    }

    public static SubtitleMessage partial(String original, String translated) {
        return new SubtitleMessage("partial", original, translated);
    }

    public static SubtitleMessage finalResult(String original, String translated) {
        return new SubtitleMessage("final", original, translated);
    }

    public static SubtitleMessage error(String message) {
        return new SubtitleMessage("error", message, null);
    }

    // Getters and setters
    public String getType() { return type; }
    public void setType(String type) { this.type = type; }
    public String getOriginal() { return original; }
    public void setOriginal(String original) { this.original = original; }
    public String getTranslated() { return translated; }
    public void setTranslated(String translated) { this.translated = translated; }
    public long getTimestamp() { return timestamp; }
    public void setTimestamp(long timestamp) { this.timestamp = timestamp; }
}
