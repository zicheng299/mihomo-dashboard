# Mihomo Dashboard

基于 Spring Boot + Thymeleaf 的 mihomo 内核管理面板，前后端不分离。

## 功能

- **仪表盘**: 实时流量图表、代理组概览、最近连接
- **代理管理**: 查看代理组、切换节点、延迟测速
- **流量监控**: 实时上传/下载速度、活跃连接列表、关闭连接
- **配置编辑**: YAML 语法高亮编辑、配置验证、应用与重载

## 技术栈

- JDK 17
- Gradle 7.4.1
- Spring Boot 2.7.18
- Thymeleaf (服务端渲染)
- Bootstrap 5 + Chart.js (前端UI)
- CodeMirror (YAML编辑器)
- WebClient (与 mihomo REST API 通信)

## 快速开始

### 前置条件

1. 确保 mihomo 内核正在运行，REST API 端口 9090 可访问
2. JDK 17
3. Gradle 7.4.1

### 构建与运行

```bash
# 生成 Gradle Wrapper（首次）
gradle wrapper --gradle-version 7.4.1

# 构建
./gradlew build

# 运行
./gradlew bootRun
```

启动后访问 http://localhost:8080

### 配置

编辑 `src/main/resources/application.yml` 修改 mihomo API 地址:

```yaml
mihomo:
  api:
    base-url: http://127.0.0.1:9090    # mihomo REST API 地址
  process:
    executable-path: ../mihomo-windows-386-go125.exe
    work-dir: ../
    config-file: config.yaml
```

## 项目结构

```
mihomo-dashboard/
├── build.gradle
├── settings.gradle
├── src/main/java/com/mihomo/dashboard/
│   ├── MihomoDashboardApplication.java    # 入口
│   ├── config/
│   │   ├── AppConfig.java                 # mihomo API 配置
│   │   └── WebMvcConfig.java              # Web MVC 配置
│   ├── controller/
│   │   ├── HomeController.java            # 仪表盘页面
│   │   ├── ProxyController.java           # 代理管理 API
│   │   ├── TrafficController.java         # 流量监控 API
│   │   └── ConfigController.java          # 配置编辑 API
│   ├── service/
│   │   ├── MihomoApiClient.java           # mihomo REST API 客户端
│   │   ├── ProxyService.java              # 代理业务逻辑
│   │   ├── TrafficService.java            # 流量业务逻辑
│   │   └── ConfigService.java             # 配置业务逻辑
│   └── model/
│       ├── ProxyGroup.java                # 代理组模型
│       ├── ProxyNode.java                 # 代理节点模型
│       ├── TrafficInfo.java               # 流量信息模型
│       ├── ConnectionInfo.java            # 连接信息模型
│       └── MihomoConfig.java              # 配置模型
└── src/main/resources/
    ├── application.yml
    ├── static/
    │   ├── css/dashboard.css
    │   └── js/{proxy,traffic,config}.js
    └── templates/
        ├── fragments/{header,sidebar}.html
        ├── index.html                     # 仪表盘
        ├── proxy.html                     # 代理管理
        ├── traffic.html                   # 流量监控
        └── config.html                    # 配置编辑
```
