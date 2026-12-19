package com.devops.url_shortener.dto;

import jakarta.validation.constraints.NotBlank;

public record CreateUrlRequest(
        @NotBlank(message = "Original URL cannot be empty")
        String originalUrl
) {}