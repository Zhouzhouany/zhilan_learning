package com.zhilan.controller;

import com.zhilan.common.BizException;
import com.zhilan.common.Result;
import com.zhilan.service.BilibiliService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/videos")
@RequiredArgsConstructor
public class VideoController {
    private final BilibiliService bilibiliService;

    /**
     * 视频导览：按课程 / 知识点实时检索 B 站公开视频，不写入资源库、不占用 AI 额度。
     */
    @GetMapping("/guide")
    public Result<Map<String, Object>> guide(@RequestParam(required = false) String course,
                                             @RequestParam(required = false) String knowledgePoint) {
        String c = course == null ? "" : course.trim();
        String kp = knowledgePoint == null ? "" : knowledgePoint.trim();
        if (c.isBlank() && kp.isBlank()) {
            throw new BizException("请选择课程或输入知识点");
        }
        if (c.isBlank()) {
            c = kp;
        }
        if (kp.isBlank()) {
            kp = c;
        }
        if (c.length() > 60 || kp.length() > 60) {
            throw new BizException("课程或知识点最多 60 个字");
        }
        return Result.ok(bilibiliService.searchCourse(c, kp));
    }
}