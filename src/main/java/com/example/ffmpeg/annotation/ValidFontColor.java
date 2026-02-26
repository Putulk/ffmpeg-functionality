package com.example.ffmpeg.annotation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = FontColorValidator.class)
@Target({ElementType.FIELD})
@Retention(RetentionPolicy.RUNTIME)
public @interface ValidFontColor {
  String message() default
      "Font color must be a valid hex code (e.g., #FFF or #FFFFFF) or a named color (e.g., red)";

  Class<?>[] groups() default {};

  Class<? extends Payload>[] payload() default {};
}
