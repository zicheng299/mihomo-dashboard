package com.mihomo.dashboard.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ProxyNode {

    // ═══ common ═══
    private String name;
    private String type;        // anytls | vless
    private String server;
    private Integer port;
    private String sni;

    // ═══ anytls ═══
    private String password;

    // ═══ vless (reality) ═══
    private String uuid;

    @com.fasterxml.jackson.annotation.JsonProperty("reality-opts")
    @com.fasterxml.jackson.annotation.JsonAlias("realityOpts")
    private RealityOpts realityOpts;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class RealityOpts {
        @com.fasterxml.jackson.annotation.JsonProperty("public-key")
        @com.fasterxml.jackson.annotation.JsonAlias("publicKey")
        private String publicKey;

        @com.fasterxml.jackson.annotation.JsonProperty("short-id")
        @com.fasterxml.jackson.annotation.JsonAlias("shortId")
        private String shortId;
    }

    // ═══ hysteria2 ═══
    private String ports;

    @com.fasterxml.jackson.annotation.JsonProperty("skip-cert-verify")
    @com.fasterxml.jackson.annotation.JsonAlias("skipCertVerify")
    private Boolean skipCertVerify;

    private String obfs;

    @com.fasterxml.jackson.annotation.JsonProperty("obfs-password")
    @com.fasterxml.jackson.annotation.JsonAlias("obfsPassword")
    private String obfsPassword;

    private String up;
    private String down;
}
