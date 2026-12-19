package com.zhilan.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class KbDocument {
    private Long id;
    private String title;
    private String filename;
    private String fileType;
    private Long size;
    private String status;
    private Integer chunkCount;
    private Long uploadedBy;
    private LocalDateTime createdAt;
}