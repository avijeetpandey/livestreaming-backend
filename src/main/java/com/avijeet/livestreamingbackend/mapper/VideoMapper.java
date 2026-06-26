package com.avijeet.livestreamingbackend.mapper;

import com.avijeet.livestreamingbackend.dto.VideoResponseDto;
import com.avijeet.livestreamingbackend.entities.Video;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class VideoMapper {
    @Value("${minio.endpoint}")
    private String minioEndpoint;

    @Value("${minio.bucket-name}")
    private String bucketName;

    public VideoResponseDto toResponseDto(Video video) {
        if(video == null) {
            return null;
        }

        String playUrl = null;

        if(video.getManifestPath() != null) {
            playUrl = String.format("%s/%s/%s",minioEndpoint,bucketName, video.getManifestPath());
        }

        return new VideoResponseDto(
                video.getId(),
                video.getTitle(),
                video.getOriginalFileName(),
                video.getStatus(),
                playUrl,
                video.getErrorMessage(),
                video.getCreatedAt()
        );
    }
}
