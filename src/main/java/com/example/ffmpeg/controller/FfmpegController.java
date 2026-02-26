package com.example.ffmpeg.controller;

import com.example.ffmpeg.domain.LabelDTO;
import com.example.ffmpeg.domain.VisionResult;
import com.example.ffmpeg.service.FfmpegService;
import com.google.cloud.vision.v1.EntityAnnotation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/ffmpeg")
public class FfmpegController{

    @Autowired
    FfmpegService ffmpegService;

    @PostMapping("/audio/reduce-noise")
    public ResponseEntity<?> reduceNoise(@RequestPart("file") MultipartFile file){
        return new ResponseEntity<>(ffmpegService.reduceNoise(file),HttpStatus.OK);
    }

    @PostMapping("/auto-dub")
    public ResponseEntity<?> autoDubVideo(@RequestPart("file") MultipartFile videoFile, @RequestPart String targetLang) {
        try {
            String outputPath = ffmpegService.autoDubVideo(videoFile, targetLang);
            return ResponseEntity.ok("Dubbed video saved at: " + outputPath);
        } catch (Exception e) {
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error occurred: " + e.getMessage());
        }
    }

    @PostMapping("/image-label-detection")
    public VisionResult detectLabels(@RequestParam String imagePath) throws Exception{
        return ffmpegService.detectLabelsAndObjects(imagePath);
    }

    @PostMapping("/replace-audio")
    public ResponseEntity<String> replaceAudio(
            @RequestParam("inputVideo") MultipartFile inputVideo,
            @RequestParam("newAudio") MultipartFile newAudio) {

        try {
            // Save input files to temp directory
            File tempVideo = File.createTempFile("input_" + UUID.randomUUID(), ".mp4");
            File tempAudio = File.createTempFile("audio_" + UUID.randomUUID(), ".mp3");
            File outputVideo = new File(tempVideo.getParent(), "output_" + UUID.randomUUID() + ".mp4");

            inputVideo.transferTo(tempVideo);
            newAudio.transferTo(tempAudio);

            // Run FFmpeg process
            String result = ffmpegService.replaceAudioInVideo(
                    tempVideo.getAbsolutePath(),
                    tempAudio.getAbsolutePath(),
                    outputVideo.getAbsolutePath()
            );

            // Optional: clean up temp input files
            tempVideo.delete();
            tempAudio.delete();

            return ResponseEntity.ok("FFmpeg Output:\n" + result + "\nOutput File: " + outputVideo.getAbsolutePath());

        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body("Error: " + e.getMessage());
        }
    }

}
