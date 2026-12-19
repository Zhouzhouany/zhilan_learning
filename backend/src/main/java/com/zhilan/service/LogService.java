package com.zhilan.service;

import com.zhilan.entity.SysLog;
import com.zhilan.mapper.AdminMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class LogService {
    private final AdminMapper adminMapper;

    public void log(Long userId, String module, String action, String detail) {
        SysLog log = new SysLog();
        log.setUserId(userId);
        log.setModule(module);
        log.setAction(action);
        log.setDetail(detail != null && detail.length() > 480 ? detail.substring(0, 480) : detail);
        log.setIp("127.0.0.1");
        adminMapper.insertLog(log);
    }
}