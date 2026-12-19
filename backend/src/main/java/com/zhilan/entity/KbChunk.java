package com.zhilan.entity;

import lombok.Data;

@Data
public class KbChunk {
    private Long id;
    private Long documentId;
    private Integer chunkIndex;
    private String content;
    private Integer tokenCount;
    // joined for search results
    private String documentTitle;
    private Double score;
}