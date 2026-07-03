package com.mihomo.dashboard.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TrafficInfo {
    private long uploadTotal;
    private long downloadTotal;
    private long uploadSpeed;
    private long downloadSpeed;
    private int activeConnections;
    private String uptime;
}
