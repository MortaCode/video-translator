package com.translate.service;

import com.translate.model.VideoFileInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Stream;

/**
 * Scans local directories for video files.
 * Searches QQ Browser cache, Downloads, Videos, and custom directories.
 */
@Service
public class VideoScannerService {

    private static final Logger log = LoggerFactory.getLogger(VideoScannerService.class);
    private static final Set<String> VIDEO_EXTENSIONS = Set.of(
            ".mp4", ".webm", ".mkv", ".avi", ".flv", ".mov", ".wmv", ".m4v", ".ts", ".m3u8"
    );

    @Value("${video.scan.dirs:}")
    private String customDirs;

    /**
     * Scan all configured directories for video files.
     */
    public List<VideoFileInfo> scanVideos() {
        List<VideoFileInfo> videos = new ArrayList<>();
        Set<String> seen = new HashSet<>();

        // 1. QQ Browser cache directory
        String qqBrowserDir = System.getenv("LOCALAPPDATA");
        if (qqBrowserDir != null) {
            scanDir(new File(qqBrowserDir, "Tencent\\QQBrowser\\Video").toPath(), "qq-browser", videos, seen);
            scanDir(new File(qqBrowserDir, "Tencent\\QQBrowser\\Cache").toPath(), "qq-browser", videos, seen);
        }

        // 2. User Downloads
        String userHome = System.getProperty("user.home");
        if (userHome != null) {
            scanDir(Path.of(userHome, "Downloads"), "user-dir", videos, seen);
            scanDir(Path.of(userHome, "Videos"), "user-dir", videos, seen);
            scanDir(Path.of(userHome, "Desktop"), "user-dir", videos, seen);
        }

        // 3. Custom directories from config
        if (customDirs != null && !customDirs.isBlank()) {
            for (String dir : customDirs.split(",")) {
                scanDir(Path.of(dir.trim()), "custom", videos, seen);
            }
        }

        // Sort by last modified descending
        videos.sort((a, b) -> Long.compare(b.getLastModified(), a.getLastModified()));
        log.info("Scanned {} video files", videos.size());
        return videos;
    }

    private void scanDir(Path dir, String source, List<VideoFileInfo> videos, Set<String> seen) {
        if (!Files.isDirectory(dir)) {
            return;
        }
        try (Stream<Path> stream = Files.walk(dir, 2)) {
            stream.filter(Files::isRegularFile)
                    .filter(p -> {
                        String name = p.getFileName().toString().toLowerCase();
                        for (String ext : VIDEO_EXTENSIONS) {
                            if (name.endsWith(ext)) return true;
                        }
                        return false;
                    })
                    .forEach(p -> {
                        String absPath = p.toAbsolutePath().toString();
                        if (seen.add(absPath)) {
                            try {
                                long size = Files.size(p);
                                if (size > 1024 * 1024) { // Skip files smaller than 1MB
                                    videos.add(new VideoFileInfo(
                                            p.getFileName().toString(),
                                            absPath,
                                            size,
                                            Files.getLastModifiedTime(p).toMillis(),
                                            source
                                    ));
                                }
                            } catch (Exception ignored) {
                            }
                        }
                    });
        } catch (Exception e) {
            log.debug("Could not scan directory {}: {}", dir, e.getMessage());
        }
    }
}
