package com.zhilan.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.zhilan.common.BizException;
import lombok.RequiredArgsConstructor;
import okhttp3.HttpUrl;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import org.springframework.stereotype.Service;
import org.springframework.web.util.HtmlUtils;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

/**
 * 从 B 站检索公开视频课程。
 * 使用 B 站匿名指纹接口获取 buvid3/buvid4 Cookie 后再调用搜索接口，避免直接请求触发 412 风控。
 */
@Service
@RequiredArgsConstructor
public class BilibiliService {
    private static final String USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36";
    private static final Pattern TAG_PATTERN = Pattern.compile("<[^>]+>");
    private static final Pattern BV_PATTERN = Pattern.compile("^BV[0-9A-Za-z]{8,}$");
    private static final long COOKIE_TTL_MS = 6 * 60 * 60 * 1000L;
    private static final long CACHE_TTL_MS = 10 * 60 * 1000L;
    private static final int MAX_VIDEOS = 6;

    private final ObjectMapper objectMapper;
    private final OkHttpClient httpClient = new OkHttpClient.Builder()
            .connectTimeout(Duration.ofSeconds(8))
            .readTimeout(Duration.ofSeconds(12))
            .writeTimeout(Duration.ofSeconds(8))
            .build();
    private final Map<String, CacheEntry> cache = new ConcurrentHashMap<>();

    private volatile String buvid3;
    private volatile String buvid4;
    private volatile long cookieAt;

    public Map<String, Object> searchCourse(String course, String knowledgePoint) {
        String c = cleanKeyword(course, "计算机课程");
        String kp = cleanKeyword(knowledgePoint, c);

        List<String> queries = new ArrayList<>();
        String primary = buildQuery(c, kp);
        queries.add(primary);
        if (!kp.equalsIgnoreCase(c)) {
            queries.add(kp + " 教程");
        }
        queries.add(c + " 教程");

        Map<String, Map<String, Object>> merged = new LinkedHashMap<>();
        String usedQuery = primary;
        for (String q : queries) {
            List<Map<String, Object>> rows = searchVideos(q, 12);
            if (!rows.isEmpty() && merged.isEmpty()) {
                usedQuery = q;
            }
            for (Map<String, Object> row : rows) {
                merged.putIfAbsent(String.valueOf(row.get("bvid")), row);
                if (merged.size() >= MAX_VIDEOS) break;
            }
            if (merged.size() >= MAX_VIDEOS) break;
        }
        if (merged.isEmpty()) {
            throw new BizException(502, "没有在 B 站找到相关视频课程，试试换成更具体的知识点名称后重新生成");
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("source", "BILIBILI");
        result.put("query", usedQuery);
        result.put("videos", new ArrayList<>(merged.values()));
        return result;
    }

    private String buildQuery(String course, String knowledgePoint) {
        if (knowledgePoint.equalsIgnoreCase(course)) {
            return course + " 教程";
        }
        return course + " " + knowledgePoint;
    }

    private List<Map<String, Object>> searchVideos(String keyword, int limit) {
        String cacheKey = keyword + "|" + limit;
        CacheEntry cached = cache.get(cacheKey);
        long now = System.currentTimeMillis();
        if (cached != null && now - cached.createdAt < CACHE_TTL_MS) {
            return cached.videos;
        }
        try {
            JsonNode result = requestSearch(keyword);
            List<Map<String, Object>> videos = parseResults(result, limit);
            cache.put(cacheKey, new CacheEntry(videos, now));
            return videos;
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException(502, "B 站视频检索暂时不可用，请稍后重试");
        }
    }

    private JsonNode requestSearch(String keyword) throws Exception {
        for (int attempt = 0; attempt < 2; attempt++) {
            String[] cookies = ensureCookies(attempt > 0);
            HttpUrl url = Objects.requireNonNull(HttpUrl.parse("https://api.bilibili.com/x/web-interface/search/type"))
                    .newBuilder()
                    .addQueryParameter("search_type", "video")
                    .addQueryParameter("keyword", keyword)
                    .addQueryParameter("page", "1")
                    .build();
            Request request = new Request.Builder()
                    .url(url)
                    .header("User-Agent", USER_AGENT)
                    .header("Referer", "https://search.bilibili.com/")
                    .header("Accept", "application/json, text/plain, */*")
                    .header("Cookie", "buvid3=" + cookies[0] + "; buvid4=" + cookies[1])
                    .get()
                    .build();
            try (Response response = httpClient.newCall(request).execute()) {
                if (response.code() == 412 && attempt == 0) {
                    cookieAt = 0;
                    continue;
                }
                if (!response.isSuccessful() || response.body() == null) {
                    throw new BizException(502, "B 站视频检索失败（HTTP " + response.code() + "），请稍后重试");
                }
                JsonNode root = objectMapper.readTree(response.body().string());
                int code = root.path("code").asInt(-1);
                if (code == 0) {
                    return root.path("data").path("result");
                }
                if ((code == -412 || code == -799) && attempt == 0) {
                    cookieAt = 0;
                    continue;
                }
                throw new BizException(502, "B 站搜索返回异常（code " + code + "），请稍后重试");
            }
        }
        throw new BizException(502, "B 站视频检索触发访问限制，请稍等片刻后重试");
    }

    private String[] ensureCookies(boolean refresh) throws Exception {
        long now = System.currentTimeMillis();
        if (!refresh && buvid3 != null && buvid4 != null && now - cookieAt < COOKIE_TTL_MS) {
            return new String[]{buvid3, buvid4};
        }
        synchronized (this) {
            if (!refresh && buvid3 != null && buvid4 != null && System.currentTimeMillis() - cookieAt < COOKIE_TTL_MS) {
                return new String[]{buvid3, buvid4};
            }
            Request request = new Request.Builder()
                    .url("https://api.bilibili.com/x/frontend/finger/spi")
                    .header("User-Agent", USER_AGENT)
                    .header("Referer", "https://www.bilibili.com/")
                    .get()
                    .build();
            try (Response response = httpClient.newCall(request).execute()) {
                if (!response.isSuccessful() || response.body() == null) {
                    throw new BizException(502, "无法连接 B 站，请检查网络后重试");
                }
                JsonNode root = objectMapper.readTree(response.body().string());
                String b3 = root.path("data").path("b_3").asText("");
                String b4 = root.path("data").path("b_4").asText("");
                if (root.path("code").asInt(-1) != 0 || b3.isBlank() || b4.isBlank()) {
                    throw new BizException(502, "获取 B 站访问凭证失败，请稍后重试");
                }
                buvid3 = b3;
                buvid4 = b4;
                cookieAt = System.currentTimeMillis();
                return new String[]{buvid3, buvid4};
            }
        }
    }

    private List<Map<String, Object>> parseResults(JsonNode result, int limit) {
        List<Map<String, Object>> videos = new ArrayList<>();
        if (result == null || !result.isArray()) {
            return videos;
        }
        for (JsonNode item : result) {
            if (videos.size() >= limit) break;
            if (!"video".equals(item.path("type").asText())) continue;
            String bvid = item.path("bvid").asText("").trim();
            if (!BV_PATTERN.matcher(bvid).matches()) continue;
            if (item.path("is_charge_video").asInt(0) == 1) continue;
            String title = cleanText(item.path("title").asText(""));
            if (title.isBlank()) continue;

            String author = cleanText(item.path("author").asText(""));
            String duration = item.path("duration").asText("").trim();
            long play = item.path("play").asLong(0);
            String description = cleanText(item.path("description").asText(""));
            if (description.length() > 140) {
                description = description.substring(0, 140) + "…";
            }

            Map<String, Object> video = new LinkedHashMap<>();
            video.put("bvid", bvid);
            video.put("title", title);
            video.put("author", author.isBlank() ? "B 站 UP 主" : author);
            video.put("cover", normalizeCover(item.path("pic").asText("")));
            video.put("url", "https://www.bilibili.com/video/" + bvid);
            video.put("embedUrl", "https://player.bilibili.com/player.html?bvid=" + bvid + "&page=1&high_quality=1&danmaku=0");
            video.put("duration", duration.isBlank() ? "时长未知" : duration);
            video.put("play", play);
            video.put("playText", formatPlay(play));
            video.put("description", description);
            video.put("tags", parseTags(item.path("tag").asText("")));
            videos.add(video);
        }
        return videos;
    }

    private String normalizeCover(String raw) {
        String pic = raw == null ? "" : raw.trim();
        if (pic.startsWith("//")) {
            return "https:" + pic;
        }
        if (pic.startsWith("http://")) {
            return "https://" + pic.substring("http://".length());
        }
        return pic;
    }

    private List<String> parseTags(String raw) {
        List<String> tags = new ArrayList<>();
        if (raw == null || raw.isBlank()) {
            return tags;
        }
        for (String part : raw.split(",")) {
            String tag = cleanText(part);
            if (!tag.isBlank() && !tags.contains(tag)) {
                tags.add(tag);
            }
            if (tags.size() >= 4) break;
        }
        return tags;
    }

    private String cleanText(String raw) {
        if (raw == null) return "";
        String noTags = TAG_PATTERN.matcher(raw).replaceAll("");
        String text = HtmlUtils.htmlUnescape(noTags).replace('\u00a0', ' ');
        return text.replaceAll("\\s+", " ").trim();
    }

    private String cleanKeyword(String value, String fallback) {
        String text = value == null ? "" : value.replaceAll("[\\r\\n]+", " ").trim();
        if (text.isBlank()) {
            text = fallback;
        }
        return text.length() > 60 ? text.substring(0, 60) : text;
    }

    private String formatPlay(long play) {
        if (play >= 100_000_000L) {
            return String.format(Locale.ROOT, "%.1f 亿", play / 100_000_000.0);
        }
        if (play >= 10_000L) {
            return String.format(Locale.ROOT, "%.1f 万", play / 10_000.0);
        }
        return String.valueOf(Math.max(0, play));
    }

    private record CacheEntry(List<Map<String, Object>> videos, long createdAt) {
    }
}