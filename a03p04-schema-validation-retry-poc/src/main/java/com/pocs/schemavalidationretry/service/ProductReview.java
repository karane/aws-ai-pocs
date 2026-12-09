package com.pocs.schemavalidationretry.service;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProductReview(
        @NotBlank(message = "productName must not be blank")
        @Size(max = 100, message = "productName must be at most 100 characters")
        String productName,

        @Min(value = 1, message = "rating must be between 1 and 5")
        @Max(value = 5, message = "rating must be between 1 and 5")
        int rating,

        @Pattern(regexp = "positive|neutral|negative", message = "sentiment must be exactly one of: positive, neutral, negative")
        String sentiment,

        @NotBlank(message = "summary must not be blank")
        @Size(max = 280, message = "summary must be at most 280 characters")
        String summary,

        @DecimalMin(value = "0.0", message = "confidenceScore must be between 0.0 and 1.0")
        @DecimalMax(value = "1.0", message = "confidenceScore must be between 0.0 and 1.0")
        double confidenceScore) {
}
