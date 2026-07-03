package com.mihomo.dashboard.controller;

import com.mihomo.dashboard.model.ConnectionInfo;
import com.mihomo.dashboard.model.TrafficInfo;
import com.mihomo.dashboard.service.TrafficService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/traffic")
@RequiredArgsConstructor
public class TrafficController {

    private final TrafficService trafficService;

    @GetMapping
    public String trafficPage(Model model) {
        model.addAttribute("currentPage", "traffic");
        return "traffic";
    }

    @GetMapping("/data")
    @ResponseBody
    public ResponseEntity<TrafficInfo> getTrafficData() {
        return ResponseEntity.ok(trafficService.getCurrentTraffic());
    }

    @GetMapping("/connections")
    @ResponseBody
    public ResponseEntity<List<ConnectionInfo>> getConnections() {
        return ResponseEntity.ok(trafficService.getConnections());
    }

    @DeleteMapping("/connections/{id}")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> closeConnection(@PathVariable String id) {
        boolean success = trafficService.closeConnection(id);
        return ResponseEntity.ok(Map.of("success", success, "id", id));
    }

    @DeleteMapping("/connections")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> closeAllConnections() {
        boolean success = trafficService.closeAllConnections();
        return ResponseEntity.ok(Map.of("success", success));
    }

    @GetMapping("/summary")
    @ResponseBody
    public ResponseEntity<Map<String, Object>> getSummary() {
        TrafficInfo traffic = trafficService.getCurrentTraffic();
        List<ConnectionInfo> connections = trafficService.getConnections();
        return ResponseEntity.ok(Map.of(
                "traffic", traffic,
                "connections", connections
        ));
    }
}
