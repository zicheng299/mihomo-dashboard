package com.mihomo.dashboard.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.mihomo.dashboard.model.ConnectionInfo;
import com.mihomo.dashboard.model.ProxyGroup;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Slf4j
@Service
public class MihomoApiClient {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    public MihomoApiClient(RestTemplate mihomoRestTemplate, ObjectMapper objectMapper) {
        this.restTemplate = mihomoRestTemplate;
        this.objectMapper = objectMapper;
    }

    // ==================== Proxy APIs ====================

    public Map<String, ProxyGroup> getProxies() {
        try {
            String response = get("/proxies");
            JsonNode root = objectMapper.readTree(response);
            JsonNode proxiesNode = root.get("proxies");
            if (proxiesNode == null) return Collections.emptyMap();

            Map<String, ProxyGroup> result = new LinkedHashMap<>();
            proxiesNode.fields().forEachRemaining(entry -> {
                ProxyGroup group = objectMapper.convertValue(entry.getValue(), ProxyGroup.class);
                group.setName(entry.getKey());
                result.put(entry.getKey(), group);
            });
            return result;
        } catch (Exception e) {
            log.debug("Failed to fetch proxies: {}", e.getMessage());
            return Collections.emptyMap();
        }
    }

    public List<ProxyGroup> getProxyGroups() {
        return getProxies().values().stream()
                .filter(g -> g.getAll() != null && !g.getAll().isEmpty())
                .collect(Collectors.toList());
    }

    public boolean switchProxy(String groupName, String nodeName) {
        try {
            String body = objectMapper.writeValueAsString(Map.of("name", nodeName));
            put("/proxies/" + encode(groupName), body);
            return true;
        } catch (Exception e) {
            log.debug("Failed to switch proxy: {}", e.getMessage());
            return false;
        }
    }

    public Integer testDelay(String proxyName, int timeout, String testUrl) {
        try {
            String url = "/proxies/" + encode(proxyName) + "/delay"
                    + "?timeout=" + timeout + "&url=" + encode(testUrl);
            String response = get(url);
            JsonNode root = objectMapper.readTree(response);
            return root.has("delay") ? root.get("delay").asInt() : -1;
        } catch (Exception e) {
            return -1;
        }
    }

    // ==================== Traffic APIs ====================

    /**
     * GET /traffic is an SSE stream in mihomo — each line is a complete JSON object.
     * We read only the first line to get a snapshot, avoiding read-timeout blocking.
     */
    public Map<String, Long> getTraffic() {
        try {
            String response = getFirstLine("/traffic");
            JsonNode root = objectMapper.readTree(response);
            return Map.of(
                    "up", root.has("up") ? root.get("up").asLong() : 0L,
                    "down", root.has("down") ? root.get("down").asLong() : 0L,
                    "upTotal", root.has("upTotal") ? root.get("upTotal").asLong() : 0L,
                    "downTotal", root.has("downTotal") ? root.get("downTotal").asLong() : 0L
            );
        } catch (Exception e) {
            log.debug("Failed to fetch traffic: {}", e.getMessage());
            return Map.of("up", 0L, "down", 0L, "upTotal", 0L, "downTotal", 0L);
        }
    }

    public List<ConnectionInfo> getConnections() {
        try {
            String response = get("/connections");
            JsonNode root = objectMapper.readTree(response);
            JsonNode connections = root.get("connections");
            if (connections == null || !connections.isArray()) return Collections.emptyList();

            return StreamSupport.stream(connections.spliterator(), false)
                    .map(node -> objectMapper.convertValue(node, ConnectionInfo.class))
                    .collect(Collectors.toList());
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }

    public boolean closeConnection(String connectionId) {
        try {
            delete("/connections/" + connectionId);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean closeAllConnections() {
        try {
            delete("/connections");
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ==================== Kernel APIs ====================

    public String getVersion() {
        try {
            String response = get("/version");
            JsonNode root = objectMapper.readTree(response);
            return root.has("version") ? root.get("version").asText() : response;
        } catch (Exception e) {
            log.debug("Failed to fetch version: {}", e.getMessage());
            return null;
        }
    }

    // ==================== Config APIs ====================

    public boolean updateConfig(String rawYaml) {
        try {
            String payload = objectMapper.writeValueAsString(Map.of("payload", rawYaml));
            put("/configs?force=true", payload);
            return true;
        } catch (Exception e) {
            log.debug("Failed to update config: {}", e.getMessage());
            return false;
        }
    }

    // ==================== HTTP helpers ====================

    private String get(String path) {
        ResponseEntity<String> resp = restTemplate.getForEntity(path, String.class);
        return resp.getBody();
    }

    /**
     * GET a path that returns SSE (Server-Sent Events). Reads only the first
     * complete JSON line, then closes the connection. Avoids blocking for the
     * full read-timeout on streaming endpoints like /traffic.
     */
    private String getFirstLine(String path) {
        return restTemplate.execute(path, HttpMethod.GET, null, resp -> {
            try (var reader = new java.io.BufferedReader(
                    new java.io.InputStreamReader(resp.getBody(), java.nio.charset.StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    line = line.trim();
                    if (!line.isEmpty() && line.startsWith("{")) {
                        return line;
                    }
                }
            }
            return "{}";
        });
    }

    private void put(String path, String body) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        HttpEntity<String> entity = new HttpEntity<>(body, headers);
        restTemplate.put(path, entity);
    }

    private void delete(String path) {
        restTemplate.delete(path);
    }

    private String encode(String value) {
        try {
            return URLEncoder.encode(value, StandardCharsets.UTF_8.toString());
        } catch (Exception e) {
            return value;
        }
    }
}
