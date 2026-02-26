package com.example.ffmpeg.domain;

import com.example.ffmpeg.enums.OverlayOutputType;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
public class OverlayRequest {
    @JsonProperty("overlay-output-type")
    private OverlayOutputType overlayOutputType;

    @JsonProperty("overlay-position")
    private Map<String, DeterminePosition> overlayMap;

    @JsonProperty("do-generate")
    private boolean doGenerate;

    @JsonProperty("generic-file")
    private boolean genericFile;

    @JsonProperty("base-url")
    private String baseUrl;

    @JsonProperty("base-local-path")
    private String baseLocalPath;
}
