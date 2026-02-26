package com.example.ffmpeg.annotation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Set;

public class FontColorValidator implements ConstraintValidator<ValidFontColor, String> {
  private static final Set<String> NAMED_COLORS =
      Set.of(
          "black", "white", "red", "green", "blue", "yellow", "gray", "grey", "cyan", "magenta",
          "silver", "maroon", "olive", "lime", "aqua", "teal", "navy", "fuchsia", "purple"
          // Add more as needed
          );

  private static final String HEX_COLOR_REGEX = "^#([A-Fa-f0-9]{6}|[A-Fa-f0-9]{3})$";

  @Override
  public boolean isValid(String value, ConstraintValidatorContext context) {
    if (value == null || value.trim().isEmpty()) {
      return true;
    }
    return value.matches(HEX_COLOR_REGEX) || NAMED_COLORS.contains(value.toLowerCase());
  }
}
