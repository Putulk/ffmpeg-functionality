package com.example.ffmpeg.domain;

import com.example.ffmpeg.enums.OverlayType;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

@Data
public class DeterminePosition{
    @JsonProperty("overlay-type")
    private OverlayType overlayType;

    @JsonProperty("media-config")
    private MediaOverlay mediaOverlay;

    @JsonProperty("text-config")
    private TextOverlay textOverlay;
}
