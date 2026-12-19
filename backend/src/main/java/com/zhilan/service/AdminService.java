package com.zhilan.service;

import com.zhilan.common.BizException;
import com.zhilan.common.PageResult;
import com.zhilan.entity.SysLog;
import com.zhilan.entity.User;
import com.zhilan.mapper.AdminMapper;
import com.zhilan.mapper.ChatMapper;
import com.zhilan.mapper.UserMapper;
import com.zhilan.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class AdminService {
    private final AdminMapper adminMapper;
    private final UserMapper userMapper;
    private final ChatMapper chatMapper;
    private final LogService logService;

    public Map<String, Object> stats() {
        Map<String, Object> stats = new LinkedHashMap<>();
        Map<String, Object> raw = adminMapper.stats();
        if (raw != null) {
            stats.putAll(raw);
        }
        stats.put("sceneUsage", chatMapper.usageByScene());
        stats.put("recentUsage", chatMapper.recentUsage(10));
        return stats;
    }

    public PageResult<Map<String, Object>> users(String keyword, int page, int size) {
        int p = Math.max(1, page);
        int s = Math.min(100, Math.max(1, size));
        String q = keyword == null ? null : keyword.trim();
        List<User> rows = userMapper.list(q, (p - 1) * s, s);
        long total = userMapper.count(q);
        List<Map<String, Object>> list = new ArrayList<>();
        for (User u : rows) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", u.getId());
            m.put("username", u.getUsername());
            m.put("nickname", u.getNickname());
            m.put("email", u.getEmail());
            m.put("role", u.getRole());
            m.put("status", u.getStatus());
            m.put("createdAt", u.getCreatedAt());
            list.add(m);
        }
        return new PageResult<>(list, total, p, s);
    }

    public void updateUserStatus(Long id, Integer status) {
        if (status == null || (status != 0 && status != 1)) {
            throw new BizException("用户状态只能是 0（停用）或 1（启用）");
        }
        Long current = SecurityUtils.userId();
        if (current.equals(id) && status == 0) {
            throw new BizException("不能停用当前登录的管理员账号");
        }
        User user = userMapper.findById(id);
        if (user == null) {
            throw new BizException(404, "用户不存在");
        }
        userMapper.updateStatus(id, status);
        logService.log(current, "ADMIN", status == 1 ? "ENABLE_USER" : "DISABLE_USER", "用户：" + user.getUsername());
    }

    public Map<String, Object> usage() {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("byScene", chatMapper.usageByScene());
        map.put("recent", chatMapper.recentUsage(50));
        return map;
    }

    public PageResult<SysLog> logs(int page, int size) {
        int p = Math.max(1, page);
        int s = Math.min(100, Math.max(1, size));
        List<SysLog> list = adminMapper.listLogs((p - 1) * s, s);
        return new PageResult<>(list, adminMapper.countLogs(), p, s);
    }
}