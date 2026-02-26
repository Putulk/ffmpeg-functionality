package com.example.ffmpeg.domain;

import com.example.ffmpeg.annotation.ValidFontColor;
import com.example.ffmpeg.enums.Text3DEffect;
import com.example.ffmpeg.enums.TextAlignment;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import lombok.Data;

@Data
public class TextOverlay{
    @JsonProperty("font-size")
    private int fontSize;

    @JsonProperty("alignment")
    private TextAlignment alignment;

    @JsonProperty("x-position")
    private int xPosition;

    @JsonProperty("y-position")
    private int yPosition;

    @JsonProperty("font-file-path")
    private String fontFilePath;

    @ValidFontColor
    @JsonProperty("font-color")
    private String fontColor;

    @JsonProperty("font-file-name")
    private String fontFileName;

    @JsonProperty("text-value")
    private String textValue;

    @JsonProperty("rotation-required")
    private boolean rotationRequired;

    @JsonProperty("rotation-angle")
    private int rotationAngle;

    @JsonProperty("effect-3d-required")
    private boolean effect3dRequired;

    @JsonProperty("effect-3d")
    private Text3DEffect effect3D = Text3DEffect.NONE;

    // Shadow effect properties
    @JsonProperty("shadow-offset-x")
    private int shadowOffsetX = 3;

    @JsonProperty("shadow-offset-y")
    private int shadowOffsetY = 3;

    @JsonProperty("shadow-color")
    private String shadowColor = "black";

    // Outline/Border effect properties
    @JsonProperty("border-width")
    private int borderWidth = 3;

    @JsonProperty("border-color")
    private String borderColor = "black";

    // Depth effect properties
    @JsonProperty("depth-layers")
    private int depthLayers = 5;

    @JsonProperty("depth-color")
    private String depthColor = "black";

    // Emboss effect properties
    @JsonProperty("highlight-color")
    private String highlightColor = "white";

    // Neon/Glow effect properties
    @JsonProperty("glow-color")
    private String glowColor;

    @AssertTrue(message = "Either fontFilePath or fontFileName must be provided (or both).")
    public boolean isFontFilePathOrNameValid() {
        return (fontFilePath != null && !fontFilePath.trim().isEmpty())
                || (fontFileName != null && !fontFileName.trim().isEmpty());
    }
}
