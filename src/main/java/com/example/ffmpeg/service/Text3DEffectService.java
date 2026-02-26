package com.example.ffmpeg.service;

import com.example.ffmpeg.domain.TextOverlay;
import com.example.ffmpeg.enums.Text3DEffect;
import com.example.ffmpeg.enums.TextAlignment;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
public class Text3DEffectService{
    /**
     * Builds the complete drawtext filter string with 3D effects applied.
     *
     * @param textConfig Text overlay configuration
     * @param fontPath Full path to the font file
     * @param xPosition X position expression (may include calculations like "100-text_w/2")
     * @param yPosition Y position as integer
     * @return Complete drawtext filter string(s) ready for FFmpeg filter_complex
     */
    public String buildTextFilter(TextOverlay textConfig,String fontPath,
                                  String xPosition,int yPosition) {
        String escapedText = escapeText(textConfig.getTextValue());
        int fontSize = textConfig.getFontSize();
        String fontColor = textConfig.getFontColor();

        Text3DEffect effect = textConfig.getEffect3D();

        if (effect == null || effect == Text3DEffect.NONE) {
            log.debug("Building simple text without 3D effects");
            return buildSimpleText(escapedText, fontPath, fontSize, fontColor, xPosition, yPosition);
        }

        log.info("Building text with 3D effect: {}", effect);

        switch (effect) {
            case SHADOW:
                return buildShadowEffect(escapedText, fontPath, fontSize, fontColor,
                        xPosition, yPosition, textConfig);

            case OUTLINE:
                return buildOutlineEffect(escapedText, fontPath, fontSize, fontColor,
                        xPosition, yPosition, textConfig);

            case DEPTH:
                return buildDepthEffect(escapedText, fontPath, fontSize, fontColor,
                        xPosition, yPosition, textConfig);

            case EMBOSS:
                return buildEmbossEffect(escapedText, fontPath, fontSize, fontColor,
                        xPosition, yPosition, textConfig);

            case NEON:
                return buildNeonEffect(escapedText, fontPath, fontSize, fontColor,
                        xPosition, yPosition, textConfig);

            default:
                log.warn("Unknown 3D effect: {}, falling back to simple text", effect);
                return buildSimpleText(escapedText, fontPath, fontSize, fontColor, xPosition, yPosition);
        }
    }

    /**
     * Escapes special characters in text for FFmpeg drawtext filter.
     */
    private String escapeText(String text) {
        if (text == null) {
            return "";
        }
        // Escape single quotes and other special characters for FFmpeg
        return text.replace("'", "\\'")
                .replace(":", "\\:")
                .replace("%", "\\%");
    }

    /**
     * Builds simple text without any 3D effects.
     */
    private String buildSimpleText(String text, String fontPath, int fontSize,
                                   String fontColor, String xPosition, int yPosition) {
        return String.format(
                "drawtext=text='%s':fontfile=%s:fontsize=%d:fontcolor=%s:x=%s:y=%s, ",
                text, fontPath, fontSize, fontColor, xPosition, yPosition);
    }

    /**
     * SHADOW Effect: Adds a drop shadow behind the text.
     * Creates depth by rendering a darker copy offset from the main text.
     *
     * Properties used:
     * - shadowOffsetX: Horizontal shadow displacement (default: 3)
     * - shadowOffsetY: Vertical shadow displacement (default: 3)
     * - shadowColor: Color of the shadow (default: black)
     */
    private String buildShadowEffect(String text, String fontPath, int fontSize,
                                     String fontColor, String xPosition, int yPosition,
                                     TextOverlay config) {
        int shadowX = config.getShadowOffsetX() != 0 ? config.getShadowOffsetX() : 3;
        int shadowY = config.getShadowOffsetY() != 0 ? config.getShadowOffsetY() : 3;
        String shadowColor = config.getShadowColor() != null ? config.getShadowColor() : "black";

        log.debug("Shadow effect - offsetX: {}, offsetY: {}, color: {}", shadowX, shadowY, shadowColor);

        return String.format(
                "drawtext=text='%s':fontfile=%s:fontsize=%d:fontcolor=%s:shadowcolor=%s:shadowx=%d:shadowy=%d:x=%s:y=%s, ",
                text, fontPath, fontSize, fontColor, shadowColor, shadowX, shadowY, xPosition, yPosition);
    }

    /**
     * OUTLINE Effect: Adds a border around the text.
     * Creates a stroke effect for better visibility against any background.
     *
     * Properties used:
     * - borderWidth: Width of the border in pixels (default: 3)
     * - borderColor: Color of the border (default: black)
     */
    private String buildOutlineEffect(String text, String fontPath, int fontSize,
                                      String fontColor, String xPosition, int yPosition,
                                      TextOverlay config) {
        int borderWidth = config.getBorderWidth() != 0 ? config.getBorderWidth() : 3;
        String borderColor = config.getBorderColor() != null ? config.getBorderColor() : "black";

        log.debug("Outline effect - width: {}, color: {}", borderWidth, borderColor);

        return String.format(
                "drawtext=text='%s':fontfile=%s:fontsize=%d:fontcolor=%s:borderw=%d:bordercolor=%s:x=%s:y=%s, ",
                text, fontPath, fontSize, fontColor, borderWidth, borderColor, xPosition, yPosition);
    }

    /**
     * DEPTH Effect: Creates 3D depth by layering multiple text copies.
     * Each layer is slightly offset to create a perspective effect.
     *
     * Properties used:
     * - depthLayers: Number of background layers (default: 5)
     * - depthColor: Color of the depth layers (default: black)
     */
    private String buildDepthEffect(String text, String fontPath, int fontSize,
                                    String fontColor, String xPosition, int yPosition,
                                    TextOverlay config) {
        int depthLayers = config.getDepthLayers() != 0 ? config.getDepthLayers() : 5;
        String depthColor = config.getDepthColor() != null ? config.getDepthColor() : "black";

        log.debug("Depth effect - layers: {}, color: {}", depthLayers, depthColor);

        StringBuilder result = new StringBuilder();

        // Draw depth layers from back to front
        for (int i = depthLayers; i > 0; i--) {
            String offsetX = xPosition + "+" + i;
            String offsetY = String.valueOf(yPosition + i);

            result.append(String.format(
                    "drawtext=text='%s':fontfile=%s:fontsize=%d:fontcolor=%s:x=%s:y=%s, ",
                    text, fontPath, fontSize, depthColor, offsetX, offsetY));
        }

        // Draw the front text on top
        result.append(String.format(
                "drawtext=text='%s':fontfile=%s:fontsize=%d:fontcolor=%s:x=%s:y=%s, ",
                text, fontPath, fontSize, fontColor, xPosition, yPosition));

        return result.toString();
    }

    /**
     * EMBOSS Effect: Creates an engraved or raised appearance.
     * Uses highlights and shadows to simulate a 3D surface effect.
     *
     * Properties used:
     * - highlightColor: Color for the highlight (top-left) (default: white)
     * - shadowColor: Color for the shadow (bottom-right) (default: black)
     */
    private String buildEmbossEffect(String text, String fontPath, int fontSize,
                                     String fontColor, String xPosition, int yPosition,
                                     TextOverlay config) {
        String highlightColor = config.getHighlightColor() != null ? config.getHighlightColor() : "white";
        String shadowColor = config.getShadowColor() != null ? config.getShadowColor() : "black";

        log.debug("Emboss effect - highlight: {}, shadow: {}", highlightColor, shadowColor);

        StringBuilder result = new StringBuilder();

        // Shadow layer (bottom-right) - creates the depth
        result.append(String.format(
                "drawtext=text='%s':fontfile=%s:fontsize=%d:fontcolor=%s:x=%s+2:y=%s, ",
                text, fontPath, fontSize, shadowColor, xPosition, yPosition + 2));

        // Highlight layer (top-left) - creates the raised appearance
        result.append(String.format(
                "drawtext=text='%s':fontfile=%s:fontsize=%d:fontcolor=%s:x=%s-1:y=%s, ",
                text, fontPath, fontSize, highlightColor, xPosition, yPosition - 1));

        // Main text in the middle
        result.append(String.format(
                "drawtext=text='%s':fontfile=%s:fontsize=%d:fontcolor=%s:x=%s:y=%s, ",
                text, fontPath, fontSize, fontColor, xPosition, yPosition));

        return result.toString();
    }

    /**
     * NEON Effect: Creates glowing neon text.
     * Uses multiple shadow layers with transparency to create a glow effect.
     *
     * Properties used:
     * - glowColor: Color of the glow (default: uses fontColor)
     */
    private String buildNeonEffect(String text, String fontPath, int fontSize,
                                   String fontColor, String xPosition, int yPosition,
                                   TextOverlay config) {
        String glowColor = config.getGlowColor() != null ? config.getGlowColor() : fontColor;

        log.debug("Neon effect - glow color: {}", glowColor);

        StringBuilder result = new StringBuilder();

        // Outer glow layer (largest, most transparent)
        result.append(String.format(
                "drawtext=text='%s':fontfile=%s:fontsize=%d:fontcolor=%s@0.3:shadowcolor=%s@0.3:shadowx=0:shadowy=0:x=%s:y=%s, ",
                text, fontPath, fontSize + 4, glowColor, glowColor, xPosition, yPosition));

        // Middle glow layer
        result.append(String.format(
                "drawtext=text='%s':fontfile=%s:fontsize=%d:fontcolor=%s@0.5:shadowcolor=%s@0.5:shadowx=0:shadowy=0:x=%s:y=%s, ",
                text, fontPath, fontSize + 2, glowColor, glowColor, xPosition, yPosition));

        // Inner bright text (full opacity)
        result.append(String.format(
                "drawtext=text='%s':fontfile=%s:fontsize=%d:fontcolor=%s:x=%s:y=%s, ",
                text, fontPath, fontSize, fontColor, xPosition, yPosition));

        return result.toString();
    }

    /**
     * Validates text configuration for 3D effects.
     *
     * @param textConfig Configuration to validate
     * @throws IllegalArgumentException if configuration is invalid
     */
    public void validateTextConfig(TextOverlay textConfig) {
        if (textConfig == null) {
            throw new IllegalArgumentException("TextOverlay configuration cannot be null");
        }

        if (textConfig.getTextValue() == null || textConfig.getTextValue().trim().isEmpty()) {
            throw new IllegalArgumentException("Text value cannot be null or empty");
        }

        if (textConfig.getFontSize() <= 0) {
            throw new IllegalArgumentException("Font size must be greater than 0");
        }

        if (textConfig.getFontColor() == null || textConfig.getFontColor().trim().isEmpty()) {
            throw new IllegalArgumentException("Font color cannot be null or empty");
        }

        Text3DEffect effect = textConfig.getEffect3D();
        if (effect != null && effect != Text3DEffect.NONE) {
            validateEffectSpecificConfig(effect, textConfig);
        }
    }

    /**
     * Validates effect-specific configuration parameters.
     */
    private void validateEffectSpecificConfig(Text3DEffect effect, TextOverlay config) {
        switch (effect) {
            case DEPTH:
                if (config.getDepthLayers() < 1) {
                    log.warn("Depth layers should be at least 1, using default value");
                }
                break;

            case OUTLINE:
                if (config.getBorderWidth() < 1) {
                    log.warn("Border width should be at least 1, using default value");
                }
                break;

            default:
                // Other effects don't require specific validation
                break;
        }
    }

    /**
     * Calculates the X position expression based on alignment.
     *
     * @param baseX Base X position from configuration
     * @param alignment Text alignment type
     * @return Expression string for X position (e.g., "100", "100-text_w/2")
     */
    public String calculateXPosition(int baseX, TextAlignment alignment) {
        if (alignment == null || alignment == TextAlignment.Left) {
            return String.valueOf(baseX);
        } else if (alignment == TextAlignment.Center) {
            return baseX + "-(text_w/2)";
        } else { // RIGHT_ALIGNMENT
            return baseX + "-text_w";
        }
    }
}
