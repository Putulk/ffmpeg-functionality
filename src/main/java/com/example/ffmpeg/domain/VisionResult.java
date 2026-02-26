package com.example.ffmpeg.domain;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class VisionResult{
    private List<LabelDTO> labels;
    private List<ObjectDto> objects;
}
