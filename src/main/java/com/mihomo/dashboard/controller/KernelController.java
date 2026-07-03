package com.mihomo.dashboard.controller;

import com.mihomo.dashboard.service.KernelService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/kernel")
@RequiredArgsConstructor
public class KernelController {

    private final KernelService kernelService;

    @GetMapping
    public String kernelPage(Model model) {
        model.addAttribute("currentPage", "kernel");
        return "kernel";
    }

    // ── Status ──────────────────────────────────────────────

    @GetMapping("/status")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getStatus() {
        return ResponseEntity.ok(kernelService.getStatus());
    }

    // ── Start / Stop ───────────────────────────────────────

    @PostMapping("/start")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> start() {
        boolean ok = kernelService.start();
        return ResponseEntity.ok(kernelService.getStatus());
    }

    @PostMapping("/stop")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> stop() {
        kernelService.stop();
        try { Thread.sleep(500); } catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        return ResponseEntity.ok(kernelService.getStatus());
    }

    // ── Logs ───────────────────────────────────────────────

    @GetMapping("/logs")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getLogs(
            @RequestParam(defaultValue = "100") int limit) {
        List<Map<String, String>> entries = kernelService.getLogs(Math.min(limit, 200));
        return ResponseEntity.ok(Map.of(
                "entries", entries,
                "total", entries.size(),
                "source", kernelService.getStatus().get("logSource")
        ));
    }

    // ── Mode ────────────────────────────────────────────────

    @GetMapping("/mode")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getMode() {
        return ResponseEntity.ok(Map.of("mode", kernelService.getMode()));
    }

    @PutMapping("/mode")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> setMode(@RequestBody Map<String, String> body) {
        String newMode = body.get("mode");
        if (newMode == null || !List.of("rule", "global", "direct").contains(newMode)) {
            return ResponseEntity.badRequest().body(Map.of("success", false, "message", "mode 只能是 rule / global / direct"));
        }
        boolean ok = kernelService.setMode(newMode);
        return ResponseEntity.ok(Map.of(
                "success", ok,
                "mode", kernelService.getMode(),
                "message", ok ? "模式已切换为 " + newMode : "切换失败"
        ));
    }
}
