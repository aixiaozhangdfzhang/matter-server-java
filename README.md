# Matter Server Java

Matter 协议服务器 Java 实现。

## 项目概述

Matter 是一个统一的、开源的应用层连接标准，用于智能家居设备。本项目使用 Java 实现 Matter 服务器功能，使设备能够接入 Matter 生态。

### 什么是 Matter？

Matter（原名 Project CHIP - Connected Home over IP）是由 CSA（Connectivity Standards Alliance）开发的智能家居连接标准。主要特点：

- **基于 IP**: 使用 IPv6，支持 Thread 和 Wi-Fi 传输
- **互操作性**: 不同厂商设备可以互相通信
- **安全性**: 内置端到端加密和认证
- **开源**: 规范开源，实现开源

## 项目结构

```
matter-server-java/
├── src/main/java/com/matter/server/
│   ├── MatterServer.java          # 服务器主类
│   ├── protocol/
│   │   └── MatterMessage.java     # Matter 消息结构
│   ├── cluster/
│   │   ├── MatterCluster.java     # Cluster 基类
│   │   ├── OnOffCluster.java      # On/Off Cluster
│   │   └── IdentifyCluster.java   # Identify Cluster
│   ├── security/
│   │   └── SecurityManager.java   # 安全管理（CASE 会话）
│   ├── transport/
│   │   └── UdpTransport.java      # UDP 传输层
│   └── model/
│       └── Device.java            # 设备模型
├── src/test/java/                  # 测试代码
├── pom.xml                         # Maven 配置
└── README.md                       # 本文档
```

## 核心概念

### Endpoint（端点）

设备上的功能单元，每个 Endpoint 包含多个 Cluster。
- Endpoint 0: 根端点（必须存在）
- Endpoint 1-N: 具体功能端点

### Cluster（簇）

功能的抽象，定义了属性、命令和事件。

标准 Cluster 示例：
| Cluster ID | 名称 | 描述 |
|-----------|------|------|
| 0x0003 | Identify | 设备识别 |
| 0x0006 | On/Off | 开关控制 |
| 0x0008 | Level Control | 亮度调节 |
| 0x0102 | Door Lock | 门锁 |
| 0x0201 | Thermostat | 温控器 |
| 0x0402 | Temperature Measurement | 温度测量 |

### Message（消息）

Matter 消息格式：
```
+----------------+----------------+---------------+----------+
| Frame Control  | Message Type   | Exchange ID   | Payload  |
| (2 bytes)      | (1 byte)       | (1 byte)      | (variable)|
+----------------+----------------+---------------+----------+
```

消息类型：
- 0x01: Status Report
- 0x02: Read Request
- 0x03: Read Response
- 0x04: Write Request
- 0x05: Write Response
- 0x06: Invoke Request
- 0x07: Invoke Response

### Security（安全）

Matter 使用 CASE (Cryptographic Authenticated Session Establishment) 建立安全会话：

1. **Sigma1**: 发起方发送随机数和公钥
2. **Sigma2**: 响应方回复公钥和证书
3. **Sigma3**: 发起方确认，会话建立

会话建立后使用 AES-CCM 加密消息。

## 快速开始

### 环境要求

- Java 17+
- Maven 3.8+

### 构建

```bash
cd matter-server-java
mvn clean package
```

### 运行示例

```java
import com.matter.server.MatterServer;
import com.matter.server.cluster.OnOffCluster;

public class Example {
    public static void main(String[] args) throws Exception {
        // 创建服务器
        MatterServer server = new MatterServer(5540);
        
        // 配置设备信息
        server.setNodeId(0x123456789ABCDEF0L);
        server.setFabricId("MATTER-FABRIC-001");
        
        // 获取 On/Off Cluster
        OnOffCluster onOff = server.getCluster(0, 0x0006);
        if (onOff != null) {
            onOff.turnOn();
            System.out.println("Device is ON: " + onOff.isOn());
        }
        
        // 启动服务器
        server.start();
        System.out.println("Matter server started on port 5540");
        
        // 保持运行
        Thread.sleep(Long.MAX_VALUE);
    }
}
```

## 开发指南

### 添加自定义 Cluster

```java
public class MyCustomCluster extends MatterCluster {
    
    public static final int ATTR_MY_ATTRIBUTE = 0x0000;
    public static final int CMD_MY_COMMAND = 0x00;
    
    public MyCustomCluster() {
        super(0xFFFF, "My Custom");
    }
    
    @Override
    protected void initAttributes() {
        attributes.put(ATTR_MY_ATTRIBUTE, "default value");
    }
    
    @Override
    protected void initCommands() {
        commands.put(CMD_MY_COMMAND, new Command(CMD_MY_COMMAND, "MyCommand") {
            @Override
            public CommandResponse execute(Object[] params) {
                // 实现命令逻辑
                return CommandResponse.success("OK");
            }
        });
    }
}
```

### 添加新 Endpoint

```java
Map<Integer, MatterCluster> endpoint1 = new HashMap<>();
endpoint1.put(0x0006, new OnOffCluster());
endpoint1.put(0x0008, new LevelControlCluster());
server.addEndpoint(1, endpoint1);
```

## 参考资料

- [Matter 官方规范](https://csa-iot.org/developer-resource/matter/)
- [Matter SDK (C++)](https://github.com/project-chip/connectedhomeip)
- [Matter 文档](https://project-chip.github.io/connectedhomeip-doc/)

## 许可证

MIT License
