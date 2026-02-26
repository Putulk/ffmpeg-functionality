package com.example.ffmpeg.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.data.annotation.Id;
import org.springframework.web.multipart.MultipartFile;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class FfmpegEntity{
    @Id
    private String id;
    private MultipartFile inputFile;
    private String targetLanguage;

}
