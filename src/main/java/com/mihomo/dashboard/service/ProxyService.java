package com.mihomo.dashboard.service;

import com.mihomo.dashboard.model.ProxyGroup;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.*;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProxyService {

    private final MihomoApiClient apiClient;
    private final ExecutorService delayTestExecutor = Executors.newFixedThreadPool(10);

    public Map<String, ProxyGroup> getAllProxies() {
        return apiClient.getProxies();
    }

    public boolean switchProxy(String groupName, String nodeName) {
        return apiClient.switchProxy(groupName, nodeName);
    }

    public Map<String, Integer> testAllDelays(String groupName, int timeout, String testUrl) {
        Map<String, ProxyGroup> proxies = apiClient.getProxies();
        ProxyGroup group = proxies.get(groupName);
        if (group == null || group.getAll() == null) {
            return Collections.emptyMap();
        }

        Map<String, Integer> results = new ConcurrentHashMap<>();
        List<Future<?>> futures = new ArrayList<>();

        for (String nodeName : group.getAll()) {
            if ("DIRECT".equalsIgnoreCase(nodeName)) {
                results.put(nodeName, 0);
                continue;
            }
            if ("REJECT".equalsIgnoreCase(nodeName) || "REJECT-DROP".equalsIgnoreCase(nodeName)) {
                results.put(nodeName, -1);
                continue;
            }
            ProxyGroup nodeInfo = proxies.get(nodeName);
            if (nodeInfo != null && ("Direct".equalsIgnoreCase(nodeInfo.getType())
                    || "Reject".equalsIgnoreCase(nodeInfo.getType()))) {
                results.put(nodeName, "Direct".equalsIgnoreCase(nodeInfo.getType()) ? 0 : -1);
                continue;
            }
            futures.add(delayTestExecutor.submit(() -> {
                Integer delay = apiClient.testDelay(nodeName, timeout, testUrl);
                results.put(nodeName, delay != null ? delay : -1);
            }));
        }

        for (Future<?> future : futures) {
            try {
                future.get(timeout + 2000, TimeUnit.MILLISECONDS);
            } catch (Exception e) {
                log.debug("Delay test timeout for a node in group {}", groupName);
            }
        }

        return results;
    }

    public Integer testSingleDelay(String proxyName, int timeout, String testUrl) {
        return apiClient.testDelay(proxyName, timeout, testUrl);
    }
}
