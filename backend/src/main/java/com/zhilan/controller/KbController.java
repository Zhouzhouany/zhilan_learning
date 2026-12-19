package com.zhilan.controller;

import com.zhilan.common.Result;
import com.zhilan.dto.KbDtos;
import com.zhilan.entity.KbDocument;
import com.zhilan.service.KbService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/kb")
@RequiredArgsConstructor
public class KbController {
    private final KbService kbService;

    @GetMapping("/documents")
    public Result<List<KbDocument>> documents() {
        return Result.ok(kbService.listDocuments());
    }

    @PostMapping("/documents")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<KbDocument> upload(@RequestParam("file") MultipartFile file,
                                     @RequestParam(value = "title", required = false) String title) {
        return Result.ok(kbService.upload(file, title));
    }

    @DeleteMapping("/documents/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        kbService.deleteDocument(id);
        return Result.ok();
    }

    @PostMapping("/search")
    public Result<List<Map<String, Object>>> search(@Valid @RequestBody KbDtos.SearchRequest req) {
        return Result.ok(kbService.search(req.query(), req.topK() == null ? 5 : req.topK()));
    }
}