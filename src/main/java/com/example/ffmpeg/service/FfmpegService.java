package com.example.ffmpeg.service;

import com.example.ffmpeg.domain.LabelDTO;
import com.example.ffmpeg.domain.ObjectDto;
import com.example.ffmpeg.domain.VisionResult;
import com.google.api.gax.longrunning.OperationFuture;
import com.google.cloud.speech.v1.*;
import com.google.cloud.texttospeech.v1.*;
import com.google.cloud.translate.Translate;
import com.google.cloud.translate.TranslateOptions;
import com.google.cloud.translate.Translation;
import com.google.cloud.vision.v1.*;
import com.google.protobuf.ByteString;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.StreamUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class FfmpegService{

    @Value("${application.working-directory}")
    private String outputPath;
    private final TextToSpeechClient textToSpeechClient;
    private final SpeechClient speechClient;
    private final Translate translate;
    private final ImageAnnotatorClient visionClient;

    public FfmpegService(TextToSpeechClient textToSpeechClient,SpeechClient speechClient,Translate translate,ImageAnnotatorClient visionClient){
        this.textToSpeechClient=textToSpeechClient;
        this.speechClient=speechClient;
        this.translate=translate;
        this.visionClient=visionClient;
    }

    public ResponseEntity<?> reduceNoise(MultipartFile file){
        if(file.isEmpty()){
            return ResponseEntity.badRequest().body("File is empty.");
        }

        String inputFilename="input_"+UUID.randomUUID()+".wav";
        String outputFilename="output_"+UUID.randomUUID()+".wav";

        try{
            // Save uploaded file to temp location
            File inputFile=new File(System.getProperty("java.io.tmpdir"),inputFilename);
            file.transferTo(inputFile);

            // Save output to the configured working directory
            File workingDir=new File(outputPath);
            if(!workingDir.exists()){
                workingDir.mkdirs(); // Create if not exist
            }

            File outputFile=new File(workingDir,outputFilename);

            // Run FFmpeg with afftdn
            ProcessBuilder pb=new ProcessBuilder(
                    "ffmpeg",
                    "-y",
                    "-i",inputFile.getAbsolutePath(),
                    "-af","afftdn",
                    outputFile.getAbsolutePath()
            );

            pb.redirectErrorStream(true);
            Process process=pb.start();

            StreamUtils.copy(process.getInputStream(),System.out);

            int exitCode=process.waitFor();
            if(exitCode!=0){
                return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                        .body("FFmpeg failed with exit code: "+exitCode);
            }

            byte[] audioBytes=Files.readAllBytes(outputFile.toPath());

            // Cleanup temp input file
            inputFile.delete();

            return ResponseEntity.ok()
                    .header("Content-Type","audio/wav")
                    .header("Content-Disposition","attachment; filename="+outputFilename)
                    .body(audioBytes);

        }catch(Exception e){
            e.printStackTrace();
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body("Error occurred: "+e.getMessage());
        }
    }


    public String autoDubVideo(MultipartFile videoFile, String targetLang) throws Exception {
        String tempDir = System.getProperty("java.io.tmpdir");

        File inputVideo = new File(tempDir, "input_" + UUID.randomUUID() + ".mp4");
        File extractedAudio = new File(tempDir, "extracted_" + UUID.randomUUID() + ".flac");
        File dubbedAudio = new File(tempDir, "dubbed_" + UUID.randomUUID() + ".mp3");
        File outputVideo = new File(outputPath, "output_" + UUID.randomUUID() + ".mp4");

        try {
            // 1. Save uploaded video
            videoFile.transferTo(inputVideo);
            log.info("Input video: {}", inputVideo.getAbsolutePath());

            // 2. Extract audio
            log.info("Extracting audio...");
            runProcess("ffmpeg", "-y", "-i", inputVideo.getAbsolutePath(), "-vn", "-ac", "1", "-acodec", "flac", extractedAudio.getAbsolutePath());

            // 3. Transcribe audio to text
            String transcript = transcribeAudio(extractedAudio);
            log.info("Transcript: {}", transcript);

            // 4. Translate
            String translatedText = translateText(transcript, targetLang);
            log.info("Translated: {}", translatedText);

            // 5. TTS to generate dubbed audio
            synthesizeSpeech(translatedText, targetLang, dubbedAudio);
            log.info("Dubbed audio created: {}", dubbedAudio.getAbsolutePath());

            // 6. Replace audio in video
            runProcess("ffmpeg", "-y", "-i", inputVideo.getAbsolutePath(), "-i", dubbedAudio.getAbsolutePath(),
                    "-c:v", "copy", "-map", "0:v:0", "-map", "1:a:0", "-shortest", outputVideo.getAbsolutePath());
            log.info("Output video: {}", outputVideo.getAbsolutePath());

            return outputVideo.getAbsolutePath();

        } finally {
            inputVideo.delete();
            extractedAudio.delete();
            dubbedAudio.delete();
        }
    }


    private void runProcess(String... command) throws IOException, InterruptedException {
        ProcessBuilder pb = new ProcessBuilder(command);
        pb.redirectErrorStream(true);
        Process process = pb.start();

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                System.out.println(line); // for debugging
            }
        }

        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new RuntimeException("FFmpeg command failed with exit code: " + exitCode);
        }
    }

    private String transcribeAudio(File audioFile) throws Exception {
        // 1. Split the audio into chunks ≤10 MB
        List<File> chunks = splitAudioBySize(audioFile, 9.5); // 55 seconds per chunk

        StringBuilder fullTranscript = new StringBuilder();
        RecognitionConfig config = RecognitionConfig.newBuilder()
                .setEncoding(RecognitionConfig.AudioEncoding.FLAC)
                .setLanguageCode("en-IN")
                .build();

        // 2. Transcribe each chunk sequentially
        for (File chunk : chunks) {
            // load chunk into ByteString
            ByteString content;
            try (InputStream is = new BufferedInputStream(new FileInputStream(chunk))) {
                content = ByteString.readFrom(is);
            }

            RecognitionAudio recognitionAudio = RecognitionAudio.newBuilder()
                    .setContent(content)
                    .build();

            OperationFuture<LongRunningRecognizeResponse, LongRunningRecognizeMetadata> call =
                    speechClient.longRunningRecognizeAsync(config, recognitionAudio);

            LongRunningRecognizeResponse response = call.get();

            // accumulate transcript
            String chunkTranscript = response.getResultsList().stream()
                    .map(r -> r.getAlternativesList().get(0).getTranscript())
                    .collect(Collectors.joining(" "));
            fullTranscript.append(chunkTranscript).append(" ");

            // cleanup chunk file
            chunk.delete();
        }

        return fullTranscript.toString().trim();
    }

    /**
     * Splits the given audio file into chunks not exceeding maxBytes each.
     * Returns a list of chunk files in the same directory.
     */
    private List<File> splitAudioBySize(File inputFile, double maxSizeInMB) throws IOException, InterruptedException {
        File dir = new File(inputFile.getParentFile(), "chunks_" + UUID.randomUUID());
        dir.mkdirs();

        String pattern = new File(dir, "chunk_%03d.flac").getAbsolutePath();

        // 1 MB = 1024 * 1024 = 1048576 bytes
        long maxSizeInBytes = (long) (maxSizeInMB * 1024 * 1024);

        String[] cmd = {
                "ffmpeg", "-y",
                "-i", inputFile.getAbsolutePath(),
                "-f", "segment",
                "-fs", String.valueOf(maxSizeInBytes),
                "-ac", "1",             // mono channel
                "-ar", "16000",         // 16kHz sample rate
                "-acodec", "flac",      // FLAC encoding
                pattern
        };

        ProcessBuilder pb = new ProcessBuilder(cmd).redirectErrorStream(true);
        Process p = pb.start();
        try (BufferedReader r = new BufferedReader(new InputStreamReader(p.getInputStream()))) {
            String line;
            while ((line = r.readLine()) != null) {
                System.out.println(line);
            }
        }
        if (p.waitFor() != 0) {
            throw new RuntimeException("FFmpeg size-based splitting failed");
        }

        File[] files = dir.listFiles((d, name) -> name.startsWith("chunk_") && name.endsWith(".flac"));
        if (files == null) return Collections.emptyList();

        return Arrays.stream(files)
                .sorted(Comparator.comparing(File::getName))
                .collect(Collectors.toList());
    }


    private String translateText(String text, String targetLang) {
        Translation translation = translate.translate(
                text, Translate.TranslateOption.targetLanguage(targetLang));
        return translation.getTranslatedText();
    }

    private void synthesizeSpeech(String text, String targetLang, File outputFile) throws IOException {
        SynthesisInput input = SynthesisInput.newBuilder().setText(text).build();

        VoiceSelectionParams voice = VoiceSelectionParams.newBuilder()
                .setLanguageCode(targetLang.equals("es") ? "es-ES" : "en-IN")
                .setSsmlGender(SsmlVoiceGender.NEUTRAL)
                .build();

        AudioConfig audioConfig = AudioConfig.newBuilder()
                .setAudioEncoding(AudioEncoding.MP3)  // smaller than LINEAR16
                .build();

        SynthesizeSpeechResponse response = textToSpeechClient.synthesizeSpeech(input, voice, audioConfig);

        try (OutputStream out = new FileOutputStream(outputFile)) {
            out.write(response.getAudioContent().toByteArray());
        }
    }

    public VisionResult detectLabelsAndObjects(String imagePath) throws Exception {
        ByteString imgBytes = ByteString.readFrom(Files.newInputStream(Path.of(imagePath)));

        Image img = Image.newBuilder().setContent(imgBytes).build();

        // Two features: LABEL_DETECTION and OBJECT_LOCALIZATION
        Feature labelFeature = Feature.newBuilder().setType(Feature.Type.LABEL_DETECTION).build();
        Feature objectFeature = Feature.newBuilder().setType(Feature.Type.OBJECT_LOCALIZATION).build();

        AnnotateImageRequest request = AnnotateImageRequest.newBuilder()
                .setImage(img)
                .addFeatures(labelFeature)
                .addFeatures(objectFeature)
                .build();

        BatchAnnotateImagesResponse response = visionClient.batchAnnotateImages(List.of(request));
        AnnotateImageResponse res = response.getResponses(0);

        if (res.hasError()) {
            throw new RuntimeException("Vision API error: " + res.getError().getMessage());
        }

        List<LabelDTO> labels = res.getLabelAnnotationsList().stream()
                .map(l -> new LabelDTO(l.getDescription(), l.getScore()))
                .collect(Collectors.toList());

        List<ObjectDto> objects = res.getLocalizedObjectAnnotationsList().stream()
                .map(o -> new ObjectDto(o.getName(), o.getScore()))
                .collect(Collectors.toList());

        return new VisionResult(labels, objects);
    }


    public String replaceAudioInVideo(String inputVideo, String newAudio, String outputPath) {
        List<String> command = new ArrayList<>();
        command.add("ffmpeg");
        command.add("-i");
        command.add(inputVideo);
        command.add("-i");
        command.add(newAudio);
        command.add("-c:v");
        command.add("copy");
        command.add("-map");
        command.add("0:v:0");
        command.add("-map");
        command.add("1:a:0");
        command.add("/Users/gupta/Desktop/data/"+UUID.randomUUID()+".mp4");

        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true); // Merge stderr with stdout

        StringBuilder outputLog = new StringBuilder();

        try {
            // Ensure output directory exists
            File outputFile = new File(outputPath);
            File parentDir = outputFile.getParentFile();
            if (parentDir != null && !parentDir.exists()) {
                boolean dirCreated = parentDir.mkdirs();
                if (!dirCreated) {
                    return "Failed to create output directory: " + parentDir.getAbsolutePath();
                }
            }

            Process process = processBuilder.start();

            // Read FFmpeg output
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    outputLog.append(line).append(System.lineSeparator());
                }
            }

            int exitCode = process.waitFor();
            outputLog.append("Process exited with code: ").append(exitCode);

            // Check if output file exists
            if (exitCode == 0 && outputFile.exists()) {
                outputLog.append("\nOutput video saved to: ").append(outputFile.getAbsolutePath());
            } else {
                outputLog.append("\nFFmpeg failed to generate the output file.");
            }

        } catch (IOException | InterruptedException e) {
            outputLog.append("Exception occurred: ").append(e.getMessage());
        }

        return outputLog.toString();
    }

    private String runFfmpegCommand(List<String> command) {
        StringBuilder outputLog = new StringBuilder();
        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);

        try {
            Process process = processBuilder.start();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream()))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    outputLog.append(line).append(System.lineSeparator());
                }
            }

            int exitCode = process.waitFor();
            outputLog.append("Process exited with code: ").append(exitCode);
        } catch (IOException | InterruptedException e) {
            outputLog.append("Exception occurred: ").append(e.getMessage());
        }

        return outputLog.toString();
    }

    // 1. Replace audio in video
    public String replaceAudio(String videoPath, String audioPath) {
        List<String> cmd = Arrays.asList(
                "ffmpeg", "-i", videoPath,
                "-i", audioPath,
                "-c:v", "copy",
                "-map", "0:v:0",
                "-map", "1:a:0",
                "/Users/gupta/Desktop/data/audio-replaced-video/"+UUID.randomUUID()+".mp4"
        );
        return runFfmpegCommand(cmd);
    }

    // 2. Render video from image sequence
    public String renderFromImages(String imagePattern, int framerate) {
        List<String> cmd = Arrays.asList(
                "ffmpeg", "-framerate", String.valueOf(framerate),
                "-i", imagePattern,
                "-c:v", "libx264",
                "-pix_fmt", "yuv420p",
                "/Users/gupta/Desktop/data/rendered-video/"+UUID.randomUUID()+".mp4"
        );
        return runFfmpegCommand(cmd);
    }

    // 3. Overlay text
    public String overlayText(String inputPath, String text, int fontSize) {
        List<String> cmd = Arrays.asList(
                "ffmpeg", "-i", inputPath,
                "-vf", "drawtext=text='" + text + "':fontcolor=white:fontsize=" + fontSize + ":x=10:y=H-th-10",
                "-codec:a", "copy",
                "/Users/gupta/Desktop/data/overlay-text/"+UUID.randomUUID()+".mp4"
        );
        return runFfmpegCommand(cmd);
    }

    // 4. Burn subtitles
    public String burnSubtitles(String videoPath, String subtitleFile) {
        List<String> cmd = Arrays.asList(
                "ffmpeg", "-i", videoPath,
                "-vf", "subtitles=" + subtitleFile,
                "/Users/gupta/Desktop/data/burn-subtitles/"+UUID.randomUUID()+".mp4"
        );
        return runFfmpegCommand(cmd);
    }

    // 5. Apply video filter (e.g., grayscale)
    public String applyFilter(String inputPath, String filter) {
        List<String> cmd = Arrays.asList(
                "ffmpeg", "-i", inputPath,
                "-vf", filter,
                "/Users/gupta/Desktop/data/gray-scale-filter/"+UUID.randomUUID()+".mp4"
        );
        return runFfmpegCommand(cmd);
    }

    // 6. Merge video + audio (standard)
    public String mergeAudioVideo(String videoPath, String audioPath, String outputPath) {
        List<String> cmd = Arrays.asList(
                "ffmpeg", "-i", videoPath,
                "-i", audioPath,
                "-c:v", "copy",
                "-c:a", "aac",
                "-strict", "experimental",
                "/Users/gupta/Desktop/data/merge-audio/"+UUID.randomUUID()+".mp4"
        );
        return runFfmpegCommand(cmd);
    }
}
