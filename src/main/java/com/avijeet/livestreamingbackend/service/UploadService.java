package com.avijeet.livestreamingbackend.service;

import com.avijeet.livestreamingbackend.dto.VideoResponseDto;
import com.avijeet.livestreamingbackend.dto.VideoUploadDto;
import com.avijeet.livestreamingbackend.entities.Video;
import com.avijeet.livestreamingbackend.enums.VideoStatus;
import com.avijeet.livestreamingbackend.mapper.VideoMapper;
import com.avijeet.livestreamingbackend.repository.VideoRepository;
import io.minio.BucketExistsArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.FileInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UploadService {
    private final VideoRepository videoRepository;
    private final AsyncTranscodingService transcodingService;
    private final VideoMapper videoMapper;
    private MinioClient minioClient;

    @Value("${minio.bucket-name}")
    private String bucketName;

    @Transactional
    public VideoResponseDto processVideoUpload(VideoUploadDto uploadDto) throws Exception {
        boolean found = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
        if(!found) {
            minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
        }

        Video video = new Video();
        video.setTitle(uploadDto.title());
        video.setOriginalFileName(uploadDto.file().getOriginalFilename());
        video.setStatus(VideoStatus.PENDING);
        video = videoRepository.save(video);

        Path tempRawFile = Files.createTempFile("raw_" + video.getId() , ".mp4");
        uploadDto.file().transferTo(tempRawFile.toFile());

        String rawObjectKey = "raw/" + video.getId() + "_" + video.getOriginalFileName();
        try(FileInputStream fis = new FileInputStream(tempRawFile.toFile())) {
            minioClient.putObject(PutObjectArgs.builder()
                            .bucket(bucketName)
                            .object(rawObjectKey)
                            .stream(fis, tempRawFile.toFile().length() , -1)
                            .contentType(uploadDto.file().getContentType())
                    .build());
        }

        transcodingService.transcodeAndChunk(video.getId(), tempRawFile);

        return videoMapper.toResponseDto(video);
    }

    @Transactional
    public VideoResponseDto getVideoById(UUID id) {
        Video video = videoRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Video does not found"));

        return videoMapper.toResponseDto(video);
    }
}
