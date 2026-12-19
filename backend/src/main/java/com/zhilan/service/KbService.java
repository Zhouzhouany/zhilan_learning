package com.zhilan.service;

import com.zhilan.common.BizException;
import com.zhilan.entity.KbChunk;
import com.zhilan.entity.KbDocument;
import com.zhilan.mapper.KbMapper;
import com.zhilan.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class KbService {
    private final KbMapper kbMapper;
    private final LogService logService;

    @Value("${app.upload-dir}")
    private String uploadDir;

    public List<KbDocument> listDocuments() {
        return kbMapper.listDocuments();
    }

    @Transactional
    public KbDocument upload(MultipartFile file, String title) {
        Long userId = SecurityUtils.userId();
        if (file == null || file.isEmpty()) {
            throw new BizException("请选择要上传的文件");
        }
        String filename = file.getOriginalFilename() == null ? "document.txt" : file.getOriginalFilename();
        String ext = "";
        int dot = filename.lastIndexOf('.');
        if (dot >= 0) ext = filename.substring(dot + 1).toLowerCase();
        if (!List.of("pdf", "docx", "md", "txt").contains(ext)) {
            throw new BizException("仅支持 PDF、DOCX、MD、TXT 文件");
        }
        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw new BizException("读取上传文件失败");
        }
        if (bytes.length > 20 * 1024 * 1024) {
            throw new BizException("文件不能超过 20MB");
        }
        String text = extractText(bytes, ext);
        if (text == null || text.trim().length() < 20) {
            throw new BizException("文档解析后内容过少，请检查文件是否为可提取文字的 PDF");
        }
        List<String> chunks = splitChunks(text);
        if (chunks.isEmpty()) {
            throw new BizException("没有切分出有效内容");
        }
        try {
            Path dir = Path.of(uploadDir, "kb").toAbsolutePath().normalize();
            Files.createDirectories(dir);
            Files.write(dir.resolve(UUID.randomUUID() + "." + ext), bytes);
        } catch (IOException ignored) {
            // 磁盘留档失败不影响入库与检索
        }
        KbDocument doc = new KbDocument();
        doc.setTitle(title == null || title.isBlank() ? filename.replaceAll("\\.[^.]+$", "") : title.trim());
        doc.setFilename(filename);
        doc.setFileType(ext.toUpperCase());
        doc.setSize((long) bytes.length);
        doc.setStatus("PROCESSING");
        doc.setChunkCount(0);
        doc.setUploadedBy(userId);
        kbMapper.insertDocument(doc);
        for (int i = 0; i < chunks.size(); i++) {
            KbChunk chunk = new KbChunk();
            chunk.setDocumentId(doc.getId());
            chunk.setChunkIndex(i);
            chunk.setContent(chunks.get(i));
            chunk.setTokenCount(Math.max(1, chunks.get(i).length() / 2));
            kbMapper.insertChunk(chunk);
        }
        kbMapper.updateChunkCount(doc.getId(), chunks.size());
        logService.log(userId, "KB", "UPLOAD", "上传知识库文档：" + doc.getTitle() + "（" + chunks.size() + " 个片段）");
        return kbMapper.findDocument(doc.getId());
    }

    public void deleteDocument(Long id) {
        KbDocument doc = kbMapper.findDocument(id);
        if (doc == null) {
            throw new BizException(404, "文档不存在");
        }
        kbMapper.deleteDocument(id);
        logService.log(SecurityUtils.userId(), "KB", "DELETE", "删除知识库文档：" + doc.getTitle());
    }

    public List<Map<String, Object>> search(String query, int topK) {
        String q = query == null ? "" : query.trim();
        if (q.isEmpty()) {
            return List.of();
        }
        int limit = Math.min(10, Math.max(1, topK));
        List<KbChunk> hits;
        try {
            hits = kbMapper.searchFulltext(q, limit);
        } catch (Exception e) {
            hits = new ArrayList<>();
        }
        if (hits == null || hits.isEmpty()) {
            hits = fallbackSearch(q, limit);
        }
        List<Map<String, Object>> results = new ArrayList<>();
        for (KbChunk c : hits) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("chunkId", c.getId());
            map.put("documentId", c.getDocumentId());
            map.put("documentTitle", c.getDocumentTitle());
            map.put("content", c.getContent());
            map.put("score", c.getScore());
            results.add(map);
        }
        return results;
    }

    public String buildContext(String query, int topK) {
        List<Map<String, Object>> hits = search(query, topK);
        if (hits.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        int i = 1;
        for (Map<String, Object> hit : hits) {
            sb.append("[").append(i++).append("] 来源：").append(hit.get("documentTitle"))
                    .append("｜片段：").append(hit.get("content")).append("\n");
        }
        return sb.toString();
    }

    private List<KbChunk> fallbackSearch(String query, int limit) {
        LinkedHashMap<Long, KbChunk> found = new LinkedHashMap<>();
        addHits(found, kbMapper.searchLike(query, limit), limit);
        if (found.isEmpty()) {
            for (String token : fallbackTokens(query)) {
                addHits(found, kbMapper.searchLike(token, 3), limit);
                if (found.size() >= limit) break;
            }
        }
        return new ArrayList<>(found.values());
    }

    private void addHits(Map<Long, KbChunk> target, List<KbChunk> rows, int limit) {
        for (KbChunk c : rows) {
            if (target.size() >= limit) return;
            target.putIfAbsent(c.getId(), c);
        }
    }

    private List<String> fallbackTokens(String query) {
        LinkedHashSet<String> tokens = new LinkedHashSet<>();
        Matcher m = Pattern.compile("[A-Za-z0-9_+]{2,}").matcher(query);
        while (m.find()) tokens.add(m.group());
        Matcher zh = Pattern.compile("[\\u4e00-\\u9fa5]{2,}").matcher(query);
        while (zh.find()) {
            String s = zh.group();
            for (int i = 0; i + 2 <= s.length(); i++) {
                tokens.add(s.substring(i, i + 2));
                if (tokens.size() >= 16) break;
            }
        }
        return new ArrayList<>(tokens);
    }

    private String extractText(byte[] bytes, String ext) {
        try {
            if ("pdf".equals(ext)) {
                try (PDDocument doc = Loader.loadPDF(bytes)) {
                    PDFTextStripper stripper = new PDFTextStripper();
                    return stripper.getText(doc);
                }
            }
            if ("docx".equals(ext)) {
                try (XWPFDocument doc = new XWPFDocument(new ByteArrayInputStream(bytes));
                     XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
                    return extractor.getText();
                }
            }
            return new String(bytes, StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new BizException("解析文件失败：" + e.getMessage());
        }
    }

    private List<String> splitChunks(String text) {
        String clean = text.replace("\r", "").replace("\u0000", "").trim();
        List<String> chunks = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        for (String para : clean.split("\\n+")) {
            String p = para.trim().replaceAll("[ \\t]+", " ");
            if (p.isEmpty()) continue;
            if (p.length() > 480) {
                if (cur.length() > 0) {
                    chunks.add(cur.toString().trim());
                    cur.setLength(0);
                }
                for (int i = 0; i < p.length(); i += 440) {
                    String part = p.substring(i, Math.min(p.length(), i + 440)).trim();
                    if (!part.isEmpty()) chunks.add(part);
                }
                continue;
            }
            if (cur.length() + p.length() + 1 > 520 && cur.length() > 0) {
                chunks.add(cur.toString().trim());
                cur.setLength(0);
            }
            cur.append(p).append('\n');
        }
        if (cur.length() > 0) {
            String last = cur.toString().trim();
            if (!last.isEmpty()) chunks.add(last);
        }
        return chunks;
    }
}