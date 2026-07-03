package com.mihomo.dashboard.controller;

import com.mihomo.dashboard.model.ProxyGroup;
import com.mihomo.dashboard.service.ProxyService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@Controller
@RequestMapping("/proxy")
@RequiredArgsConstructor
public class ProxyController {

    private final ProxyService proxyService;

    @GetMapping
    public String proxyPage(Model model) {
        model.addAttribute("currentPage", "proxy");
        return "proxy";
    }

    @GetMapping("/data")
    @ResponseBody
    public ResponseEntity<Map<String, ProxyGroup>> getProxyData() {
        return ResponseEntity.ok(proxyService.getAllProxies());
    }

    @PostMapping("/switch")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> switchProxy(
            @RequestParam String group,
            @RequestParam String node) {
        boolean success = proxyService.switchProxy(group, node);
        return ResponseEntity.ok(Map.of(
                "success", success,
                "group", group,
                "node", node
        ));
    }

    @GetMapping("/delay")
    @ResponseBody
    public ResponseEntity<Map<String, Integer>> testDelay(
            @RequestParam String group,
            @RequestParam(defaultValue = "5000") int timeout,
            @RequestParam(defaultValue = "https://www.gstatic.com/generate_204") String url) {
        Map<String, Integer> results = proxyService.testAllDelays(group, timeout, url);
        return ResponseEntity.ok(results);
    }

    @GetMapping("/delay/{proxyName}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> testSingleDelay(
            @PathVariable String proxyName,
            @RequestParam(defaultValue = "5000") int timeout,
            @RequestParam(defaultValue = "https://www.gstatic.com/generate_204") String url) {
        Integer delay = proxyService.testSingleDelay(proxyName, timeout, url);
        return ResponseEntity.ok(Map.of(
                "proxyName", proxyName,
                "delay", delay != null ? delay : -1
        ));
    }
}
