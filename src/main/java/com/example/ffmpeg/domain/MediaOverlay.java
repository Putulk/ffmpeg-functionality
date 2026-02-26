package com.example.ffmpeg.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class MediaOverlay{
    private String mediaUrl;
    @JsonProperty("x-position")
    //  @Min(value = 0, message = "X position must be non-negative")
    private int xPosition;

    @JsonProperty("y-position")
    //  @Min(value = 0, message = "Y position must be non-negative")
    private int yPosition;

    @JsonProperty("height")
    private int height;

    @JsonProperty("width")
    private int width;

    @JsonProperty("rotation-required")
    private boolean rotationRequired;

    @JsonProperty("rotation-angle")
    private int rotationAngle;
}
