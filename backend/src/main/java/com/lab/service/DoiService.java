package com.lab.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DOI解析服务
 * 使用CrossRef API获取论文元数据
 *
 * @author lab
 */
@Service
@Slf4j
public class DoiService {

    @Autowired
    private RestTemplate restTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 根据DOI解析论文信息
     */
    public Map<String, Object> fetchByDoi(String doi) {
        try {
            log.info("收到DOI解析请求: {}", doi);

            // 清理DOI格式
            String cleanDoi = doi.trim();
            if (!cleanDoi.startsWith("http")) {
                cleanDoi = "https://doi.org/" + cleanDoi;
            }

            log.info("正在解析DOI: {}", cleanDoi);

            // 调用CrossRef API
            String url = "https://api.crossref.org/works/" + cleanDoi.replace("https://doi.org/", "");
            log.info("请求CrossRef API: {}", url);

            String response = restTemplate.getForObject(url, String.class);
            log.info("CrossRef API响应长度: {}", response != null ? response.length() : 0);

            JsonNode root = objectMapper.readTree(response);
            JsonNode message = root.path("message");

            Map<String, Object> result = new HashMap<>();

            // 基本信息
            result.put("title", parseTitle(message));
            result.put("authors", parseAuthors(message));
            result.put("abstract", parseAbstract(message));
            result.put("venue", parseVenue(message));
            result.put("publicationDate", parsePublicationDate(message));
            result.put("type", parseType(message));
            result.put("doi", message.path("DOI").asText());
            result.put("url", message.path("URL").asText());

            log.info("DOI解析成功: {}", result.get("title"));
            return result;

        } catch (Exception e) {
            log.error("DOI解析失败: {}", doi, e);
            throw new RuntimeException("DOI解析失败: " + e.getMessage(), e);
        }
    }

    /**
     * 解析标题
     */
    private String parseTitle(JsonNode message) {
        JsonNode titles = message.path("title");
        if (titles.isArray() && titles.size() > 0) {
            return titles.get(0).asText();
        }
        return null;
    }

    /**
     * 解析作者列表
     */
    private List<Map<String, Object>> parseAuthors(JsonNode message) {
        List<Map<String, Object>> authors = new ArrayList<>();
        JsonNode authorNodes = message.path("author");

        if (authorNodes.isArray()) {
            for (JsonNode authorNode : authorNodes) {
                Map<String, Object> author = new HashMap<>();

                // 姓名
                String given = authorNode.path("given").asText();
                String family = authorNode.path("family").asText();
                author.put("name", (!given.isEmpty() && !family.isEmpty())
                    ? (given + " " + family)
                    : (!given.isEmpty() ? given : family));

                // ORCID
                String orcid = authorNode.path("ORCID").asText();
                if (!orcid.isEmpty()) {
                    author.put("orcid", orcid);
                }

                // 所属机构
                JsonNode affiliation = authorNode.path("affiliation");
                if (affiliation.isArray() && affiliation.size() > 0) {
                    String affName = affiliation.get(0).path("name").asText();
                    if (!affName.isEmpty()) {
                        author.put("affiliation", affName);
                    }
                }

                // 序号
                author.put("sequence", authorNode.path("sequence").asText());

                authors.add(author);
            }
        }

        return authors;
    }

    /**
     * 解析摘要
     */
    private String parseAbstract(JsonNode message) {
        JsonNode abstractNode = message.path("abstract");
        if (abstractNode.isTextual()) {
            String abstractText = abstractNode.asText();
            // 移除XML标签（如果存在）
            return abstractText.replaceAll("<[^>]+>", "").trim();
        }
        return null;
    }

    /**
     * 解析期刊/会议名称
     */
    private String parseVenue(JsonNode message) {
        // 优先使用容器标题
        JsonNode container = message.path("container-title");
        if (container.isArray() && container.size() > 0) {
            return container.get(0).asText();
        }

        // 备选：使用出版商名称
        String publisher = message.path("publisher").asText();
        return publisher.isEmpty() ? null : publisher;
    }

    /**
     * 解析发表日期
     */
    private String parsePublicationDate(JsonNode message) {
        JsonNode publishedParts = message.path("published-print");
        if (publishedParts.isMissingNode() || publishedParts.isEmpty()) {
            publishedParts = message.path("published-online");
        }

        if (!publishedParts.isMissingNode() && !publishedParts.isEmpty()) {
            JsonNode dateParts = publishedParts.path("date-parts");
            if (dateParts.isArray() && dateParts.size() > 0) {
                JsonNode parts = dateParts.get(0);
                if (parts.isArray()) {
                    List<String> dateList = new ArrayList<>();
                    if (parts.size() > 0) dateList.add(String.valueOf(parts.get(0).asInt()));
                    if (parts.size() > 1) dateList.add(String.format("%02d", parts.get(1).asInt()));
                    if (parts.size() > 2) dateList.add(String.format("%02d", parts.get(2).asInt()));
                    return String.join("-", dateList);
                }
            }
        }

        // 如果没有具体日期，尝试使用年份
        int year = message.path("published-print").path("date-parts").isEmpty()
            ? message.path("published-online").path("date-parts").isEmpty()
                ? message.path("deposited").path("date-parts").path(0).path(0).asInt()
                : message.path("published-online").path("date-parts").path(0).path(0).asInt()
            : message.path("published-print").path("date-parts").path(0).path(0).asInt();

        return year > 0 ? String.valueOf(year) : null;
    }

    /**
     * 解析类型
     */
    private String parseType(JsonNode message) {
        String type = message.path("type").asText();

        // CrossRef类型映射到我们的类型
        switch (type.toLowerCase()) {
            case "journal-article":
                return "journal";
            case "proceedings-article":
            case "conference-paper":
                return "conference";
            case "posted-content":
                return "preprint";
            default:
                return "other";
        }
    }
}
