package com.example.ffmpeg.utils;

import lombok.extern.slf4j.Slf4j;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Slf4j
public class OverlayUtils{

  //  public static String buildOverlayFilter(
  //      List<DeterminePositionRequest> overlayDataList, String outputPath) {
  //    StringBuilder drawTextFilter = new StringBuilder();
  //
  //    for (int i = 0; i < overlayDataList.size(); i++) {
  //      DeterminePositionRequest value = overlayDataList.get(i);
  //      int fontSize;
  //      String color, fontFilePath, textValue;
  //
  //      String xPosition = String.valueOf(value.getXPosition());
  //      String yPosition = String.valueOf(value.getYPosition());
  //      if (value.getOverlayType().equals(OverlayType.OVERLAY_TYPE_IMAGE)
  //          || value.getOverlayType().equals(OverlayType.OVERLAY_TYPE_GIF)) {
  //        drawTextFilter.append(String.format("[1:v] overlay=%s:%s", xPosition, yPosition));
  //      } else {
  //        color = value.getFontColor();
  //        fontFilePath = value.getFontFilePath().getUrl();
  //        fontSize = value.getFontSize();
  //        textValue = value.getTextValue().replace(":", "\\:");
  //
  //        drawTextFilter.append(
  //            String.format(
  //
  // "drawtext=text='%s':fontfile=%s:fontsize=%d:fontcolor=%s:borderw=5:bordercolor=black:x=%s:y=%s",
  //                textValue, fontFilePath, fontSize, color, xPosition, yPosition));
  //      }
  //
  //      if (i != overlayDataList.size() - 1) {
  //        drawTextFilter.append(", ");
  //      }
  //    }

  //    log.info("Generated FFmpeg Drawtext Filter: {}", drawTextFilter);
  //    return drawTextFilter.toString();
  //  }

  public static void executeCommand(List<String> command) throws IOException, InterruptedException {
    log.info("COMMAND: {}", command);
    ProcessBuilder processBuilder = new ProcessBuilder(command);
    processBuilder.inheritIO();
    Process process = processBuilder.start();
    int exitCode = process.waitFor();
    if (exitCode != 0) {
      throw new RuntimeException("Command execution failed with exit code: " + exitCode);
    }
  }

  //  public static String buildAnimatedTextFilter(
  //      List<DeterminePositionRequest> overlayDataList, String fontFilePath) {
  //    StringBuilder drawTextFilter = new StringBuilder();
  //
  //    for (int i = 0; i < overlayDataList.size(); i++) {
  //      DeterminePositionRequest value = overlayDataList.get(i);
  //      int fontSize = value.getFontSize();
  //      String color = value.getFontColor();
  //      String textValue = value.getTextValue().replace(":", "\\:"); // Escape colons
  //
  //      // Sine wave movement animation for Y position
  //      String animatedY = "600+20*sin(2*PI*t)";
  //
  //      drawTextFilter.append(
  //          String.format(
  //
  // "drawtext=text='%s':fontfile=%s:fontsize=%d:fontcolor=%s:borderw=5:bordercolor=black:x=(w-text_w)/2:y=%s",
  //              textValue, fontFilePath, fontSize, color, animatedY));
  //
  //      if (i != overlayDataList.size() - 1) {
  //        drawTextFilter.append(", ");
  //      }
  //    }
  //
  //    log.info("Generated FFmpeg Animated Text Filter: {}", drawTextFilter);
  //    return drawTextFilter.toString();
  //  }

  //  public static String buildOverlayFilterForVideo(
  //      List<DeterminePositionRequest> overlayDataList, String fontFilePath) {
  //    StringBuilder filterComplex = new StringBuilder();
  //    int heyWidth = 0; // Track "HEY" width
  //
  //    for (int i = 0; i < overlayDataList.size(); i++) {
  //      DeterminePositionRequest value = overlayDataList.get(i);
  //      int fontSize = value.getFontSize();
  //      String xPosition, yPosition;
  //      String textValue =
  //          value
  //              .getTextValue()
  //              .replace(":", "\\\\:")
  //              .replace("'", "\\'"); // Escape colons and quotes
  //      String color = value.getFontColor();
  //
  //      // Determine X position
  //      if (value.getXPosition() == -1) {
  //        xPosition = "(w-text_w)/2";
  //      } else {
  //        xPosition = String.valueOf(value.getXPosition()); // Place after "HEY"
  //      }
  //
  //      // Determine Y position
  //      if (value.getYPosition() == -1) {
  //        yPosition = "(h-text_h)/2";
  //      } else {
  //        yPosition = String.valueOf(value.getYPosition());
  //      }
  //
  //      String drawTextLabel = "txt" + i;
  //      String rotatedLabel = "rotated" + i;
  //
  //      // Append drawtext filter
  //      filterComplex.append(
  //          String.format(
  //
  // "[0:v]drawtext=text='%s':fontfile='%s':fontsize=%d:fontcolor=%s:borderw=5:bordercolor=black:x=%s:y=%s[%s];",
  //              textValue, fontFilePath, fontSize, color, xPosition, yPosition, drawTextLabel));
  //
  //      // Apply rotation separately
  //      filterComplex.append(
  //          String.format(
  //              "[%s]format=rgba,rotate=-20*PI/180:c=none:ow=rotw(iw):oh=roth(ih)[%s];",
  //              drawTextLabel, rotatedLabel));
  //
  //      // Overlay rotated text on the original video
  //      filterComplex.append(
  //          String.format(
  //              "[0:v][%s]overlay=(W-w)/2:(H-h)/2[%s];",
  //              rotatedLabel, "out" + i // Output label for final processing
  //              ));
  //    }
  //
  //    // Remove last unnecessary `;`
  //    if (filterComplex.length() > 0) {
  //      filterComplex.setLength(filterComplex.length() - 1);
  //    }
  //
  //    log.info("Generated FFmpeg Drawtext Filter: {}", filterComplex);
  //    return filterComplex.toString();
  //  }

  public static String downloadFontFromS3(String s3Url, String workingDirectory)
      throws IOException {

    String bucketName;
    String key;

    // Handle s3:// and https:// URLs
    if (s3Url.startsWith("s3://")) {
      String s3Path = s3Url.substring(5); // remove 's3://'
      int slashIndex = s3Path.indexOf('/');
      if (slashIndex == -1) {
        throw new IllegalArgumentException("Invalid S3 URI: " + s3Url);
      }
      bucketName = s3Path.substring(0, slashIndex);
      key = s3Path.substring(slashIndex + 1);
    } else {
      if (!s3Url.startsWith("http://") && !s3Url.startsWith("https://")) {
        s3Url = "https://" + s3Url;
      }
      URL url = new URL(s3Url);
      bucketName = url.getHost().split("\\.")[0];
      key = url.getPath().substring(1);
    }

    String fileName = key.substring(key.lastIndexOf('/') + 1);
    Path localPath = Path.of(workingDirectory, fileName);

    // Ensure working directory exists
    Files.createDirectories(Path.of(workingDirectory));

    log.info("Font downloaded or found locally at: {}", localPath);
    return localPath.toString();
  }
}
