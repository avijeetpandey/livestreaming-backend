package com.avijeet.livestreamingbackend.controller;

import com.avijeet.livestreamingbackend.dto.VideoResponseDto;
import com.avijeet.livestreamingbackend.dto.VideoUploadDto;
import com.avijeet.livestreamingbackend.service.UploadService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/videos")
@CrossOrigin(origins = "*")
@RequiredArgsConstructor
public class UploadController {
    private final UploadService uploadService;

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<VideoResponseDto> uploadVideo(@RequestParam("title") String title,
                                                        @RequestParam("file")MultipartFile file) {
        try {
            VideoUploadDto uploadDto = new VideoUploadDto(title, file);
            VideoResponseDto responseDto = uploadService.processVideoUpload(uploadDto);
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(responseDto);
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    @GetMapping("{id}")
    public ResponseEntity<VideoResponseDto> getVideoStatus(@PathVariable UUID id) {
        try {
            VideoResponseDto responseDto = uploadService.getVideoById(id);
            return ResponseEntity.ok(responseDto);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
