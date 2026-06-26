package com.avijeet.livestreamingbackend.service;

import com.avijeet.livestreamingbackend.entities.Video;
import com.avijeet.livestreamingbackend.enums.VideoStatus;
import com.avijeet.livestreamingbackend.repository.VideoRepository;
import com.github.kokorin.jaffree.ffmpeg.FFmpeg;
import com.github.kokorin.jaffree.ffmpeg.UrlInput;
import com.github.kokorin.jaffree.ffmpeg.UrlOutput;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AsyncTranscodingService {
    private final VideoRepository videoRepository;
    private MinioClient minioClient;

    @Value("${minio.bucket-name}")
    private String bucketName;

    @Async
    public void transcodeAndChunk(UUID videoId, Path localRawFile) {
        Video video = videoRepository.findById(videoId).orElseThrow();
        video.setStatus(VideoStatus.PROCESSING);
        videoRepository.save(video);

        Path tempWorkDir = null;
        try {
            tempWorkDir = Files.createTempDirectory("hls_" + videoId);
            Path manifestOutputPath = tempWorkDir.resolve("master.m3u8");

            FFmpeg.atPath()
                    .addInput(UrlInput.fromPath(localRawFile))
                    .addOutput(UrlOutput.toPath(manifestOutputPath)
                            .addArguments("-profile:v","basline")
                            .addArguments("-level","3.0")
                            .addArguments("-start_number","0")
                            .addArguments("-hls_time","6")
                            .addArguments("-hls_list_size","0")
                            .addArguments("-f","hls")
                    ).execute();

            try(var stream = Files.list(tempWorkDir)) {
                for(Path chunkPath: stream.toList()) {
                    File file = chunkPath.toFile();
                    String objectName = "videos/" + videoId + "/" + file.getName();
                    String contentType = file.getName().endsWith(".m3u8") ? "application/x-mpegURL" : "video/MP2T";

                    try(FileInputStream fis = new FileInputStream((file))) {
                        minioClient.putObject(PutObjectArgs.builder()
                                        .bucket(bucketName)
                                        .object(objectName)
                                        .stream(fis,file.length(), -1)
                                        .contentType(contentType)
                                .build());
                    }
                }
            }


        } catch (Exception e) {
            video.setStatus(VideoStatus.FAILED);
            video.setErrorMessage(e.getMessage());
            videoRepository.save(video);
        } finally {
            try {
                if(localRawFile != null) {
                    Files.deleteIfExists(localRawFile);
                }
                if(tempWorkDir != null) {
                    try (var walk = Files.walk(tempWorkDir)) {
                        walk.sorted((a,b) -> b.compareTo(a)).map(Path::toFile).forEach(File::delete);
                    }
                }
            } catch (Exception ignored) {}
        }
    }
}
