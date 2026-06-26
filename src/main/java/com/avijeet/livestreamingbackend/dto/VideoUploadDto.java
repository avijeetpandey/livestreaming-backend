package com.avijeet.livestreamingbackend.dto;

import org.springframework.web.multipart.MultipartFile;

public record VideoUploadDto(
        String title,
        MultipartFile file
) { }
