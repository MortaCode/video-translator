package com.translate.controller;

import com.translate.model.VideoFileInfo;
import com.translate.service.VideoScannerService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.URI;
import java.net.URL;
import java.net.URLConnection;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * REST controller for video file listing, HTTP Range streaming, and CORS proxy.
 */
@RestController
@RequestMapping("/api/videos")
public class VideoController {

    private static final Logger log = LoggerFactory.getLogger(VideoController.class);

    private final VideoScannerService videoScannerService;

    public VideoController(VideoScannerService videoScannerService) {
        this.videoScannerService = videoScannerService;
    }

    /**
     * List all scanned video files.
     */
    @GetMapping
    public List<VideoFileInfo> listVideos() {
        return videoScannerService.scanVideos();
    }

    /**
     * Proxy endpoint: fetches a remote video and streams it to avoid CORS issues.
     * This allows createMediaElementSource to work with external videos.
     */
    @GetMapping("/proxy")
    public ResponseEntity<Resource> proxyVideo(@RequestParam String url,
                                                @RequestHeader(value = "Range", required = false) String rangeHeader) {
        try {
            URL remoteUrl = URI.create(url).toURL();
            URLConnection conn = remoteUrl.openConnection();
            conn.setConnectTimeout(10000);
            conn.setReadTimeout(30000);
            conn.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");

            long fileLength = conn.getContentLengthLong();
            String contentType = conn.getContentType();
            if (contentType == null) contentType = probeContentType(url);

            // No Range — stream full response
            if (rangeHeader == null || !rangeHeader.startsWith("bytes=")) {
                byte[] data = readAllBytes(conn.getInputStream());
                HttpHeaders headers = new HttpHeaders();
                headers.set(HttpHeaders.CONTENT_TYPE, contentType);
                headers.set(HttpHeaders.CONTENT_LENGTH, String.valueOf(data.length));
                headers.set(HttpHeaders.ACCEPT_RANGES, "bytes");
                headers.set(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "*");
                return new ResponseEntity<>(new ByteArrayResource(data), headers, HttpStatus.OK);
            }

            // Range request
            String rangeValue = rangeHeader.substring("bytes=".length());
            String[] parts = rangeValue.split("-");
            long rangeStart = Long.parseLong(parts[0]);
            long rangeEnd = parts.length > 1 && !parts[1].isEmpty()
                    ? Long.parseLong(parts[1])
                    : fileLength > 0 ? fileLength - 1 : rangeStart + 1024 * 1024;

            if (fileLength > 0 && rangeEnd >= fileLength) {
                rangeEnd = fileLength - 1;
            }
            long contentLength = rangeEnd - rangeStart + 1;

            // Re-open with Range header
            URLConnection rangeConn = remoteUrl.openConnection();
            rangeConn.setRequestProperty("User-Agent",
                    "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36");
            rangeConn.setRequestProperty("Range", "bytes=" + rangeStart + "-" + rangeEnd);

            byte[] data = readAllBytes(rangeConn.getInputStream());

            HttpHeaders headers = new HttpHeaders();
            headers.set(HttpHeaders.CONTENT_TYPE, contentType);
            headers.set(HttpHeaders.CONTENT_LENGTH, String.valueOf(data.length));
            headers.set(HttpHeaders.CONTENT_RANGE,
                    "bytes " + rangeStart + "-" + (rangeStart + data.length - 1) + "/" + fileLength);
            headers.set(HttpHeaders.ACCEPT_RANGES, "bytes");
            headers.set(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "*");

            return new ResponseEntity<>(new ByteArrayResource(data), headers, HttpStatus.PARTIAL_CONTENT);

        } catch (Exception e) {
            log.error("Proxy video failed for {}: {}", url, e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).build();
        }
    }

    /**
     * Stream a local video file with HTTP Range support (206 Partial Content).
     */
    @GetMapping("/stream")
    public ResponseEntity<Resource> streamVideo(@RequestParam String path,
                                                 @RequestHeader(value = "Range", required = false) String rangeHeader) {
        File file = new File(path);
        if (!file.exists() || !file.isFile()) {
            return ResponseEntity.notFound().build();
        }

        long fileLength = file.length();

        if (rangeHeader == null || !rangeHeader.startsWith("bytes=")) {
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_TYPE, probeContentType(path))
                    .header(HttpHeaders.CONTENT_LENGTH, String.valueOf(fileLength))
                    .header(HttpHeaders.ACCEPT_RANGES, "bytes")
                    .body(new FileSystemResource(file));
        }

        String rangeValue = rangeHeader.substring("bytes=".length());
        String[] parts = rangeValue.split("-");
        long rangeStart = Long.parseLong(parts[0]);
        long rangeEnd = parts.length > 1 && !parts[1].isEmpty()
                ? Long.parseLong(parts[1])
                : fileLength - 1;

        if (rangeEnd >= fileLength) {
            rangeEnd = fileLength - 1;
        }

        long contentLength = rangeEnd - rangeStart + 1;

        try (RandomAccessFile raf = new RandomAccessFile(file, "r")) {
            raf.seek(rangeStart);
            byte[] data = new byte[(int) contentLength];
            raf.readFully(data);

            HttpHeaders headers = new HttpHeaders();
            headers.set(HttpHeaders.CONTENT_TYPE, probeContentType(path));
            headers.set(HttpHeaders.CONTENT_LENGTH, String.valueOf(contentLength));
            headers.set(HttpHeaders.CONTENT_RANGE,
                    "bytes " + rangeStart + "-" + rangeEnd + "/" + fileLength);
            headers.set(HttpHeaders.ACCEPT_RANGES, "bytes");

            return new ResponseEntity<>(new ByteArrayResource(data), headers, HttpStatus.PARTIAL_CONTENT);
        } catch (IOException e) {
            return ResponseEntity.internalServerError().build();
        }
    }

    private byte[] readAllBytes(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) != -1) {
            out.write(buf, 0, n);
        }
        in.close();
        return out.toByteArray();
    }

    private String probeContentType(String path) {
        try {
            String probe = Files.probeContentType(Path.of(path));
            if (probe != null) return probe;
        } catch (IOException ignored) {
        }
        String lower = path.toLowerCase();
        if (lower.endsWith(".mp4")) return "video/mp4";
        if (lower.endsWith(".webm")) return "video/webm";
        if (lower.endsWith(".mkv")) return "video/x-matroska";
        if (lower.endsWith(".avi")) return "video/x-msvideo";
        if (lower.endsWith(".flv")) return "video/x-flv";
        if (lower.endsWith(".m3u8")) return "application/vnd.apple.mpegurl";
        return "application/octet-stream";
    }
}
