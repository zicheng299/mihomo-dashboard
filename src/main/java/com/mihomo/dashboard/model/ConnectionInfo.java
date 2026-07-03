package com.mihomo.dashboard.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ConnectionInfo {
    private String id;
    private Metadata metadata;
    private long upload;
    private long download;
    private String start;
    private List<String> chains;
    private String rule;
    private String rulePayload;

    @Data
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class Metadata {
        private String network;
        private String type;
        private String sourceIP;
        private String destinationIP;
        private String sourcePort;
        private String destinationPort;
        private String host;
        @JsonProperty("dnsMode")
        private String dnsMode;
    }

    public String getSourceAddress() {
        if (metadata == null) return "unknown";
        return metadata.getSourceIP() + ":" + metadata.getSourcePort();
    }

    public String getDestinationAddress() {
        if (metadata == null) return "unknown";
        return metadata.getHost() != null ? metadata.getHost()
                : metadata.getDestinationIP() + ":" + metadata.getDestinationPort();
    }

    public String getChainDisplay() {
        return chains != null ? String.join(" → ", chains) : "direct";
    }
}
