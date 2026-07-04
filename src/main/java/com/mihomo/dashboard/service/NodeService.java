package com.mihomo.dashboard.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.fasterxml.jackson.dataformat.yaml.YAMLGenerator;
import com.mihomo.dashboard.model.ProxyNode;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.*;

@Slf4j
@Service
public class NodeService {

    private static final String MIHOMO_DIR = System.getenv().getOrDefault("MIHOMO_PATH", "C:\\Develop\\mihomo");
    private static final Path CONFIG_PATH = Path.of(MIHOMO_DIR, "config.yaml");
    private static final Path CONFIG_BACKUP = Path.of(MIHOMO_DIR, "config.yaml.bak");

    private final ObjectMapper yamlMapper = new ObjectMapper(new YAMLFactory()
            .disable(YAMLGenerator.Feature.WRITE_DOC_START_MARKER));
    private final ObjectMapper jsonMapper = new ObjectMapper();
    private final MihomoApiClient apiClient;

    public NodeService(MihomoApiClient apiClient) {
        this.apiClient = apiClient;
    }

    // ─────────────────────────────────────────────────────────────────

    public List<ProxyNode> listNodes() {
        return loadProxiesFromConfig();
    }

    public ProxyNode getNode(String name) {
        return loadProxiesFromConfig().stream()
                .filter(n -> name.equals(n.getName()))
                .findFirst().orElse(null);
    }

    /**
     * Add a new node. Validates uniqueness of name.
     * After write, calls mihomo API to reload config.
     */
    public boolean addNode(ProxyNode node) {
        List<ProxyNode> nodes = loadProxiesFromConfig();
        if (nodes.stream().anyMatch(n -> node.getName().equals(n.getName()))) {
            log.warn("Duplicate node name: {}", node.getName());
            return false;
        }
        nodes.add(node);
        return saveAndReload(nodes);
    }

    public boolean updateNode(String oldName, ProxyNode updated) {
        List<ProxyNode> nodes = loadProxiesFromConfig();
        for (int i = 0; i < nodes.size(); i++) {
            if (oldName.equals(nodes.get(i).getName())) {
                nodes.set(i, updated);
                return saveAndReload(nodes);
            }
        }
        return false;
    }

    public boolean deleteNode(String name) {
        List<ProxyNode> nodes = loadProxiesFromConfig();
        boolean removed = nodes.removeIf(n -> name.equals(n.getName()));
        if (!removed) return false;
        return saveAndReload(nodes);
    }

    // ── File I/O ───────────────────────────────────────────────────

    /**
     * Read proxies array from config.yaml into ProxyNode list.
     */
    @SuppressWarnings("unchecked")
    private List<ProxyNode> loadProxiesFromConfig() {
        try {
            ObjectNode root = (ObjectNode) yamlMapper.readTree(CONFIG_PATH.toFile());
            if (!root.has("proxies") || !root.get("proxies").isArray()) {
                return new ArrayList<>();
            }
            ArrayNode arr = (ArrayNode) root.get("proxies");
            List<ProxyNode> nodes = new ArrayList<>();
            for (JsonNode n : arr) {
                ProxyNode pn = jsonMapper.treeToValue(n, ProxyNode.class);
                nodes.add(pn);
            }
            return nodes;
        } catch (IOException e) {
            log.error("Failed to read config: {}", e.getMessage());
            return new ArrayList<>();
        }
    }

    /**
     * Overwrite config.yaml proxies section + sync "Proxy" proxy-group.
     */
    private boolean saveAndReload(List<ProxyNode> nodes) {
        try {
            ObjectNode root = (ObjectNode) yamlMapper.readTree(CONFIG_PATH.toFile());

            // 1. Replace proxies array
            ArrayNode newArr = jsonMapper.createArrayNode();
            for (ProxyNode n : nodes) {
                ObjectNode nodeObj = jsonMapper.convertValue(n, ObjectNode.class);
                injectDefaults(nodeObj, n.getType());
                removeNulls(nodeObj);
                newArr.add(nodeObj);
            }
            root.set("proxies", newArr);

            // 2. Sync "Proxy" proxy-group: all node names + DIRECT
            syncProxyGroup(root, nodes);

            Files.copy(CONFIG_PATH, CONFIG_BACKUP, StandardCopyOption.REPLACE_EXISTING);
            yamlMapper.writeValue(CONFIG_PATH.toFile(), root);
            log.info("config.yaml updated ({} proxies)", nodes.size());

            // 3. Hot-reload: push the raw YAML to mihomo API so it picks up immediately
            try {
                String rawYaml = Files.readString(CONFIG_PATH);
                apiClient.updateConfig(rawYaml);
                log.info("mihomo config hot-reloaded");
            } catch (IOException e) {
                log.warn("Hot-reload failed (will apply on next restart): {}", e.getMessage());
            }

            return true;
        } catch (IOException e) {
            log.error("Failed to write config: {}", e.getMessage());
            return false;
        }
    }

    /**
     * Rebuild the "Proxy" proxy-group's proxies list from current nodes.
     */
    private void syncProxyGroup(ObjectNode root, List<ProxyNode> nodes) {
        JsonNode groups = root.get("proxy-groups");
        if (groups == null || !groups.isArray()) return;

        ArrayNode groupArr = (ArrayNode) groups;
        for (JsonNode g : groupArr) {
            if (g.isObject() && "Proxy".equals(g.get("name").asText())) {
                ObjectNode groupObj = (ObjectNode) g;
                ArrayNode proxyList = jsonMapper.createArrayNode();
                for (ProxyNode n : nodes) {
                    proxyList.add(n.getName());
                }
                proxyList.add("DIRECT");
                groupObj.set("proxies", proxyList);
                break;
            }
        }
    }

    @SuppressWarnings("unchecked")
    private void injectDefaults(ObjectNode node, String type) {
        // common defaults
        if (!node.has("udp") || node.get("udp").isNull()) {
            node.put("udp", true);
        }

        if ("anytls".equals(type)) {
            // all good, only name/server/port/password/sni + udp
        } else if ("hysteria2".equals(type)) {
            if (!node.has("skip-cert-verify") || node.get("skip-cert-verify").isNull()) {
                node.put("skip-cert-verify", true);
            }
            if (!node.has("up") || node.get("up").isNull()) {
                node.put("up", 0);
            }
            if (!node.has("down") || node.get("down").isNull()) {
                node.put("down", 0);
            }
        } else if ("vless".equals(type)) {
            node.put("network", "tcp");
            node.put("flow", "xtls-rprx-vision");
            node.put("tls", true);
            node.put("encryption", "none");
            node.put("client-fingerprint", "chrome");
            // sni → servername (vless top-level field)
            if (node.has("sni") && !node.get("sni").isNull()) {
                String sni = node.get("sni").asText();
                node.put("servername", sni);
            }
        }
    }

    private static void removeNulls(ObjectNode node) {
        var it = node.fieldNames();
        List<String> toRemove = new ArrayList<>();
        while (it.hasNext()) {
            String k = it.next();
            JsonNode child = node.get(k);
            if (child.isNull()) {
                toRemove.add(k);
            } else if (child.isObject()) {
                removeNulls((ObjectNode) child);
                if (child.isEmpty()) toRemove.add(k);
            }
        }
        node.remove(toRemove);
    }
}
