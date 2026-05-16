package com.translate.model;

/**
 * Info about a scanned local video file.
 */
public class VideoFileInfo {

    private String name;
    private String path;
    private long size;          // bytes
    private long lastModified;  // epoch millis
    private String source;      // "qq-browser", "user-dir", "custom"

    public VideoFileInfo() {
    }

    public VideoFileInfo(String name, String path, long size, long lastModified, String source) {
        this.name = name;
        this.path = path;
        this.size = size;
        this.lastModified = lastModified;
        this.source = source;
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }
    public long getSize() { return size; }
    public void setSize(long size) { this.size = size; }
    public long getLastModified() { return lastModified; }
    public void setLastModified(long lastModified) { this.lastModified = lastModified; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
}
