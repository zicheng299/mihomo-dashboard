package com.mihomo.dashboard.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@JsonIgnoreProperties(ignoreUnknown = true)
public class ProxyGroup {
    private String name;
    private String type;
    private String now;
    private List<String> all;
    private Map<String, Object> extra;

    @JsonProperty("isGroup")
    private boolean group;

    public boolean isSelector() {
        return "Selector".equalsIgnoreCase(type) || "URLTest".equalsIgnoreCase(type)
                || "Fallback".equalsIgnoreCase(type) || "LoadBalance".equalsIgnoreCase(type);
    }
}
