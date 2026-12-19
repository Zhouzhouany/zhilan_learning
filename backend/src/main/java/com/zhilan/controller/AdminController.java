package com.zhilan.controller;

import com.zhilan.common.PageResult;
import com.zhilan.common.Result;
import com.zhilan.entity.SysLog;
import com.zhilan.service.AdminService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {
    private final AdminService adminService;

    @GetMapping("/stats")
    public Result<Map<String, Object>> stats() {
        return Result.ok(adminService.stats());
    }

    @GetMapping("/users")
    public Result<PageResult<Map<String, Object>>> users(@RequestParam(defaultValue = "1") int page,
                                                         @RequestParam(defaultValue = "20") int size,
                                                         @RequestParam(required = false) String keyword) {
        return Result.ok(adminService.users(keyword, page, size));
    }

    @PatchMapping("/users/{id}/status")
    public Result<Void> updateUserStatus(@PathVariable Long id, @RequestBody Map<String, Integer> body) {
        adminService.updateUserStatus(id, body.get("status"));
        return Result.ok();
    }

    @GetMapping("/usage")
    public Result<Map<String, Object>> usage() {
        return Result.ok(adminService.usage());
    }

    @GetMapping("/logs")
    public Result<PageResult<SysLog>> logs(@RequestParam(defaultValue = "1") int page,
                                           @RequestParam(defaultValue = "20") int size) {
        return Result.ok(adminService.logs(page, size));
    }
}