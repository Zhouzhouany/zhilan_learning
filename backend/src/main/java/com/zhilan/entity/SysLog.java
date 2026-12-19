package com.zhilan.entity;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class SysLog {
    private Long id;
    private Long userId;
    private String module;
    private String action;
    private String detail;
    private String ip;
    private LocalDateTime createdAt;
    private String nickname;
}