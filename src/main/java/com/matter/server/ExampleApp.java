package com.matter.server;

import com.matter.server.cluster.OnOffCluster;
import com.matter.server.cluster.IdentifyCluster;
import com.matter.server.protocol.MatterMessage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.InetSocketAddress;

/**
 * Example Matter Server Application
 * 
 * 演示如何创建和运行 Matter 服务器
 */
public class ExampleApp {
    
    private static final Logger logger = LoggerFactory.getLogger(ExampleApp.class);
    
    public static void main(String[] args) {
        logger.info("Starting Matter Server Example");
        
        try {
            // 创建服务器实例
            MatterServer server = new MatterServer(5540);
            
            // 配置设备信息
            server.setNodeId(0x123456789ABCDEF0L);
            server.setFabricId("MATTER-FABRIC-001");
            
            // 设置回调
            server.setCallback(new MatterServer.ServerCallback() {
                @Override
                public void onMessageReceived(MatterMessage message, InetSocketAddress sender) {
                    logger.info("Received message from {}: {}", sender, message);
                    
                    // 处理消息
                    switch (message.getMessageType()) {
                        case MatterMessage.MSG_TYPE_READ_REQUEST:
                            logger.debug("Handling read request");
                            break;
                        case MatterMessage.MSG_TYPE_WRITE_REQUEST:
                            logger.debug("Handling write request");
                            break;
                        case MatterMessage.MSG_TYPE_INVOKE_REQUEST:
                            logger.debug("Handling invoke request");
                            break;
                    }
                }
                
                @Override
                public void onError(Exception e) {
                    logger.error("Server error", e);
                }
                
                @Override
                public void onServerStarted() {
                    logger.info("Server started successfully");
                }
                
                @Override
                public void onServerStopped() {
                    logger.info("Server stopped");
                }
            });
            
            // 获取并配置 Cluster
            OnOffCluster onOffCluster = server.getCluster(0, 0x0006);
            if (onOffCluster != null) {
                onOffCluster.setStateChangeListener(on -> {
                    logger.info("Device state changed: {}", on ? "ON" : "OFF");
                });
            }
            
            IdentifyCluster identifyCluster = server.getCluster(0, 0x0003);
            if (identifyCluster != null) {
                identifyCluster.setIdentifyCallback(new IdentifyCluster.IdentifyCallback() {
                    @Override
                    public void onIdentifyStart() {
                        logger.info("Identify mode started");
                    }
                    
                    @Override
                    public void onIdentifyStop() {
                        logger.info("Identify mode stopped");
                    }
                    
                    @Override
                    public void onIdentifyTick(int remainingSeconds) {
                        if (remainingSeconds % 5 == 0) {
                            logger.info("Identify remaining: {}s", remainingSeconds);
                        }
                    }
                });
            }
            
            // 启动服务器
            server.start();
            
            logger.info("Matter server running on port {}", server.getPort());
            logger.info("Node ID: 0x{}", Long.toHexString(server.getNodeId()));
            logger.info("Fabric ID: {}", server.getFabricId());
            
            // 演示：控制设备
            if (onOffCluster != null) {
                logger.info("Turning device ON...");
                onOffCluster.turnOn();
                Thread.sleep(1000);
                
                logger.info("Turning device OFF...");
                onOffCluster.turnOff();
                Thread.sleep(1000);
                
                logger.info("Toggling device...");
                onOffCluster.toggle();
            }
            
            // 演示：识别模式
            if (identifyCluster != null) {
                logger.info("Starting identify mode for 5 seconds...");
                identifyCluster.startIdentify(5);
                Thread.sleep(6000);
            }
            
            // 保持运行（实际应用中应该持续运行）
            logger.info("Server is running. Press Ctrl+C to stop.");
            
            // 添加关闭钩子
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                logger.info("Shutting down...");
                server.stop();
            }));
            
            // 保持主线程运行
            Thread.sleep(Long.MAX_VALUE);
            
        } catch (Exception e) {
            logger.error("Error running server", e);
            System.exit(1);
        }
    }
}
