package com.zhilan.entity;

import lombok.Data;

@Data
public class KgEdge {
    private Long id;
    private Long userId;
    private Long sourceId;
    private Long targetId;
    private String relation;
    private Integer weight;
}