package com.example.ffmpeg.enums;

public enum Text3DEffect{
    NONE,

    /**
     * Shadow effect - adds a drop shadow behind the text
     * Uses: shadowOffsetX, shadowOffsetY, shadowColor
     */
    SHADOW,

    /**
     * Outline effect - adds a border/stroke around the text
     * Uses: borderWidth, borderColor
     */
    OUTLINE,

    /**
     * Depth effect - creates 3D depth by layering multiple copies
     * Uses: depthLayers, depthColor
     */
    DEPTH,

    /**
     * Emboss effect - creates engraved/raised appearance
     * Uses: shadowColor, highlightColor
     */
    EMBOSS,

    /**
     * Neon effect - creates glowing neon text
     * Uses: glowColor (defaults to fontColor if not set)
     */
    NEON
}
