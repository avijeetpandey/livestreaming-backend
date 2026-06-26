package com.avijeet.livestreamingbackend.dto;

import com.avijeet.livestreamingbackend.enums.VideoStatus;

import java.time.Instant;
import java.util.UUID;

public record VideoResponseDto(
        UUID id,
        String title,
        String originalFileName,
        VideoStatus status,
        String playUrl,
        String errorMessage,
        Instant createdAt
) {
}
