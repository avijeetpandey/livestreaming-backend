package com.avijeet.livestreamingbackend.repository;

import com.avijeet.livestreamingbackend.entities.Video;
import com.avijeet.livestreamingbackend.enums.VideoStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface VideoRepository extends JpaRepository<Video, UUID> {
    List<Video> findByStatusOrderByCreatedAtDesc(VideoStatus videoStatus);
}
