package com.mihomo.dashboard.service;

import com.mihomo.dashboard.model.ConnectionInfo;
import com.mihomo.dashboard.model.TrafficInfo;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class TrafficService {

    private final MihomoApiClient apiClient;

    private long lastUp = 0;
    private long lastDown = 0;
    private long lastTimestamp = System.currentTimeMillis();

    public TrafficInfo getCurrentTraffic() {
        Map<String, Long> traffic = apiClient.getTraffic();
        long currentUpTotal = traffic.getOrDefault("upTotal", 0L);
        long currentDownTotal = traffic.getOrDefault("downTotal", 0L);
        long now = System.currentTimeMillis();

        long upSpeed = 0;
        long downSpeed = 0;

        if (lastTimestamp > 0 && now > lastTimestamp) {
            double seconds = (now - lastTimestamp) / 1000.0;
            if (seconds > 0.5) {  // at least 500ms between samples for stable speed
                upSpeed = Math.max(0, (long) ((currentUpTotal - lastUp) / seconds));
                downSpeed = Math.max(0, (long) ((currentDownTotal - lastDown) / seconds));
            }
        }

        lastUp = currentUpTotal;
        lastDown = currentDownTotal;
        lastTimestamp = now;

        List<ConnectionInfo> connections = apiClient.getConnections();

        return TrafficInfo.builder()
                .uploadTotal(currentUpTotal)
                .downloadTotal(currentDownTotal)
                .uploadSpeed(upSpeed)
                .downloadSpeed(downSpeed)
                .activeConnections(connections.size())
                .build();
    }

    public List<ConnectionInfo> getConnections() {
        return apiClient.getConnections();
    }

    public boolean closeConnection(String connectionId) {
        return apiClient.closeConnection(connectionId);
    }

    public boolean closeAllConnections() {
        return apiClient.closeAllConnections();
    }
}
