package com.example.ffmpeg.service;

import com.example.ffmpeg.domain.DeterminePosition;
import com.example.ffmpeg.domain.MediaOverlay;
import com.example.ffmpeg.domain.OverlayRequest;
import com.example.ffmpeg.domain.TextOverlay;
import com.example.ffmpeg.enums.OverlayType;
import com.example.ffmpeg.enums.Text3DEffect;
import com.example.ffmpeg.enums.TextAlignment;
import com.example.ffmpeg.utils.OverlayUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class ImageOverlayService {
    @Value("${application.working-directory}")
    private String workingDirectory;
    private static final Object lockMonitor = new Object();

    @Autowired
    private Text3DEffectService text3DEffectService;


    public OverlayRequest generateOverlayImage(OverlayRequest overlayRequest) throws Exception {
        if (overlayRequest == null) {
            throw new IllegalArgumentException("OverlayRequest cannot be null");
        }
        if (overlayRequest.getOverlayMap() == null || overlayRequest.getOverlayMap().isEmpty()) {
            throw new IllegalArgumentException("overlay-map cannot be null or empty");
        }

        return overlayRequest;
    }


    /**
     * Resolves the font file path from TextOverlay configuration.
     * Uses fontFilePath if available, otherwise uses fontFileName from working directory.
     */
    private String resolveFontPath(TextOverlay textConfig) throws FileNotFoundException {
        String localFontPath = textConfig.getFontFilePath();

        // If fontFilePath is not provided, use fontFileName from working directory
        if (localFontPath == null || localFontPath.trim().isEmpty()) {
            if (textConfig.getFontFileName() == null || textConfig.getFontFileName().trim().isEmpty()) {
                throw new IllegalArgumentException(
                        "Either fontFilePath or fontFileName must be provided");
            }
            localFontPath = workingDirectory + File.separator + textConfig.getFontFileName();
        }

        // Verify font file exists
        File fontFile = new File(localFontPath);
        if (!fontFile.exists()) {
            throw new FileNotFoundException("Font file not found: " + localFontPath);
        }

        return localFontPath;
    }

    /**
     * Builds the final FFmpeg filter complex string.
     */
    private String buildFinalFilterComplex(
            String baseFilters, String textFilters, String lastOutputStream) {
        boolean hasBaseFilters = !baseFilters.isEmpty();
        boolean hasTextFilters = !textFilters.isEmpty();

        log.info(
                "Building filter complex - Base filters: {}, Text filters: {}",
                hasBaseFilters ? "YES" : "NO",
                hasTextFilters ? "YES" : "NO");

        if (!hasBaseFilters && !hasTextFilters) {
            throw new IllegalStateException(
                    "No overlays to process - both image and text filters are empty");
        }

        if (hasBaseFilters && !hasTextFilters) {
            log.info("Using only base (image/mask) filters");
            return baseFilters.substring(0, baseFilters.length() - 2);
        }

        if (!hasBaseFilters && hasTextFilters) {
            log.info("Using only text filters");
            String cleanedTextFilters = textFilters.substring(0, textFilters.length() - 2);
            return "[0:v]" + cleanedTextFilters;
        }

        log.info("Using both base and text filters");
        String cleanedBaseFilters = baseFilters.substring(0, baseFilters.length() - 2);
        String cleanedTextFilters = textFilters.substring(0, textFilters.length() - 2);
        return cleanedBaseFilters + "; " + lastOutputStream + cleanedTextFilters + " [final]";
    }

    /**
     * Builds the complete FFmpeg command.
     */
    private List<String> buildFFmpegCommand(String baseImagePath, List<String> imageInputs,
                                            String finalFilterComplex, String lastOutputStream,
                                            boolean hasImage, String outputImage) {
        List<String> command = new ArrayList<>();
        command.add("ffmpeg");
        command.add("-i");
        command.add(baseImagePath);

        // Add all image overlay inputs
        for (String input : imageInputs) {
            command.add("-i");
            command.add(input);
        }

        command.add("-filter_complex");
        command.add(finalFilterComplex);

        if (hasImage) {
            command.add("-map");
            command.add(lastOutputStream);
        }

        command.add("-frames:v");
        command.add("1");
        command.add("-update");
        command.add("1");
        command.add("-y");
        command.add(outputImage);

        return command;
    }

    /**
     * Prepares a local file from URL or local path.
     * Since everything is local, this just validates the file exists.
     * If it's a URL pattern, extract filename and check in working directory.
     */
    private String prepareLocalFile(String urlOrPath) throws Exception {
        try {
            log.info("Preparing file from: {}", urlOrPath);

            File file = new File(urlOrPath);

            // If absolute path exists, use it directly
            if (file.isAbsolute() && file.exists()) {
                log.info("Using absolute path: {}", urlOrPath);
                return urlOrPath;
            }

            String localFilePath = workingDirectory + File.separator + urlOrPath;

            file = new File(localFilePath);
            if (!file.exists()) {
                throw new FileNotFoundException("File not found: " + localFilePath);
            }

            log.info("Using local file: {}", localFilePath);
            return localFilePath;

        } catch (Exception e) {
            log.error("!!! Failed to prepare file from: {}", urlOrPath);
            log.error("Error: {}", e.getMessage(), e);
            throw e;
        }
    }

    private static boolean matchFileSha(Path sourcePath,Path targetPath) {
        try {
            byte[] sourceHash = calculateSHA256(sourcePath);
            byte[] targetHash = calculateSHA256(targetPath);
            return Arrays.equals(sourceHash, targetHash);
        } catch (IOException|NoSuchAlgorithmException e) {
            log.error("Error calculating file hashes: {}", e.getMessage());
            return false;
        }
    }

    private static byte[] calculateSHA256(Path filePath)
            throws IOException, NoSuchAlgorithmException {
        byte[] fileBytes = Files.readAllBytes(filePath);
        MessageDigest digest = MessageDigest.getInstance("SHA-256");
        return digest.digest(fileBytes);
    }
    /**
     * Cleans up temporary files.
     */
    private void cleanupFiles(List<String> filesToBeDeleted) {
        for (String filePath : filesToBeDeleted) {
            try {
                File file = new File(filePath);
                if (file.exists() && file.delete()) {
                    log.debug("Deleted temporary file: {}", filePath);
                }
            } catch (Exception e) {
                log.warn("Failed to delete temporary file: {}", filePath, e);
            }
        }
    }
}
