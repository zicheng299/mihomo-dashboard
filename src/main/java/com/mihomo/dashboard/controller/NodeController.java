package com.mihomo.dashboard.controller;

import com.mihomo.dashboard.model.ProxyNode;
import com.mihomo.dashboard.service.NodeService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/nodes")
@RequiredArgsConstructor
public class NodeController {

    private final NodeService nodeService;

    @GetMapping
    public String nodesPage(Model model) {
        model.addAttribute("currentPage", "nodes");
        return "nodes";
    }

    // ── REST CRUD ──────────────────────────────────────────────

    @GetMapping("/list")
    @ResponseBody
    public ResponseEntity<List<ProxyNode>> list() {
        return ResponseEntity.ok(nodeService.listNodes());
    }

    @GetMapping("/{name}")
    @ResponseBody
    public ResponseEntity<ProxyNode> get(@PathVariable String name) {
        ProxyNode node = nodeService.getNode(name);
        return node != null ? ResponseEntity.ok(node) : ResponseEntity.notFound().build();
    }

    @PostMapping
    @ResponseBody
    public ResponseEntity<Map<String, Object>> create(@RequestBody ProxyNode node) {
        if (node.getName() == null || node.getName().isBlank()
                || node.getType() == null || node.getServer() == null || node.getPort() == null) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "必填字段：name, type, server, port"));
        }
        if (!"anytls".equals(node.getType()) && !"vless".equals(node.getType()) && !"hysteria2".equals(node.getType())) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "type 仅支持 anytls、vless 或 hysteria2"));
        }

        // ── defaults ──
        applyDefaults(node);

        boolean ok = nodeService.addNode(node);
        return ResponseEntity.ok(Map.of("success", ok, "message", ok ? "节点已添加" : "节点名重复"));
    }

    @PutMapping("/{name}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> update(@PathVariable String name, @RequestBody ProxyNode node) {
        applyDefaults(node);
        boolean ok = nodeService.updateNode(name, node);
        return ResponseEntity.ok(Map.of("success", ok, "message", ok ? "节点已更新" : "节点不存在"));
    }

    @DeleteMapping("/{name}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> delete(@PathVariable String name) {
        boolean ok = nodeService.deleteNode(name);
        return ResponseEntity.ok(Map.of("success", ok, "message", ok ? "节点已删除（代理组已自动更新）" : "节点不存在"));
    }

    // ── internal ──

    private void applyDefaults(ProxyNode node) {
        if ("vless".equals(node.getType())) {
            // vless 固定走 reality
            if (node.getRealityOpts() == null) {
                node.setRealityOpts(new ProxyNode.RealityOpts());
            }
        }
    }
}
