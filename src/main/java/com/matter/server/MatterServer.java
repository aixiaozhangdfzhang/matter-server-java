package com.matter.server;

import com.matter.server.cluster.MatterCluster;
import com.matter.server.cluster.OnOffCluster;
import com.matter.server.cluster.IdentifyCluster;
import com.matter.server.protocol.MatterMessage;
import com.matter.server.security.SecurityManager;
import com.matter.server.transport.UdpTransport;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Matter Server Main Class
 * 
 * Matter 服务器核心实现，负责：
 * - 设备管理（Endpoint 和 Cluster）
 * - 消息处理（接收和响应 Matter 消息）
 * - 安全会话管理（CASE 会话）
 * - 传输层通信（UDP/TCP）
 */
public class MatterServer {
    
    private static final Logger logger = LoggerFactory.getLogger(MatterServer.class);
    
    // Default Matter port (UDP)
    public static final int MATTER_PORT = 5540;
    
    // Server state
    private boolean running;
    private int port;
    private String fabricId;
    private long nodeId;
    
    // Components
    private UdpTransport transport;
    private SecurityManager securityManager;
    
    // Device model
    private Map<Integer, Map<Integer, MatterCluster>> endpoints;
    private Map<Integer, AtomicInteger> exchangeIdGenerators;
    
    // Callbacks
    private ServerCallback callback;
    
    public interface ServerCallback {
        void onMessageReceived(MatterMessage message, InetSocketAddress sender);
        void onError(Exception e);
        void onServerStarted();
        void onServerStopped();
    }
    
    public MatterServer() {
        this(MATTER_PORT);
    }
    
    public MatterServer(int port) {
        this.port = port;
        this.running = false;
        this.endpoints = new ConcurrentHashMap<>();
        this.exchangeIdGenerators = new ConcurrentHashMap<>();
        this.securityManager = new SecurityManager();
        
        // Initialize default endpoint 0 (root endpoint)
        initRootEndpoint();
    }
    
    /**
     * Initialize root endpoint (Endpoint 0)
     * Endpoint 0 is mandatory and contains basic clusters
     */
    private void initRootEndpoint() {
        Map<Integer, MatterCluster> endpoint0 = new HashMap<>();
        
        // Add Identify cluster
        IdentifyCluster identifyCluster = new IdentifyCluster();
        endpoint0.put(identifyCluster.getClusterId(), identifyCluster);
        
        // Add On/Off cluster (for demonstration)
        OnOffCluster onOffCluster = new OnOffCluster();
        endpoint0.put(onOffCluster.getClusterId(), onOffCluster);
        
        endpoints.put(0, endpoint0);
        logger.info("Initialized root endpoint (Endpoint 0)");
    }
    
    /**
     * Start the server
     */
    public void start() throws IOException {
        if (running) {
            logger.warn("Server is already running");
            return;
        }
        
        logger.info("Starting Matter server on port {}", port);
        
        // Initialize transport
        transport = new UdpTransport(port, new UdpTransport.TransportCallback() {
            @Override
            public void onMessageReceived(byte[] data, InetSocketAddress sender) {
                handleIncomingMessage(data, sender);
            }
            
            @Override
            public void onError(Exception e) {
                if (callback != null) {
                    callback.onError(e);
                }
                logger.error("Transport error", e);
            }
        });
        
        transport.start();
        running = true;
        
        logger.info("Matter server started successfully");
        
        if (callback != null) {
            callback.onServerStarted();
        }
    }
    
    /**
     * Stop the server
     */
    public void stop() {
        if (!running) {
            return;
        }
        
        logger.info("Stopping Matter server");
        
        if (transport != null) {
            transport.stop();
        }
        
        running = false;
        
        logger.info("Matter server stopped");
        
        if (callback != null) {
            callback.onServerStopped();
        }
    }
    
    /**
     * Handle incoming message
     */
    private void handleIncomingMessage(byte[] data, InetSocketAddress sender) {
        try {
            MatterMessage message = MatterMessage.decode(data);
            logger.debug("Received message: {} from {}", message, sender);
            
            if (callback != null) {
                callback.onMessageReceived(message, sender);
            }
            
            // Process message based on type
            processMessage(message, sender);
            
        } catch (Exception e) {
            logger.error("Error processing message", e);
        }
    }
    
    /**
     * Process Matter message
     */
    private void processMessage(MatterMessage message, InetSocketAddress sender) {
        switch (message.getMessageType()) {
            case MatterMessage.MSG_TYPE_READ_REQUEST:
                handleReadRequest(message, sender);
                break;
            case MatterMessage.MSG_TYPE_WRITE_REQUEST:
                handleWriteRequest(message, sender);
                break;
            case MatterMessage.MSG_TYPE_INVOKE_REQUEST:
                handleInvokeRequest(message, sender);
                break;
            default:
                logger.debug("Unhandled message type: {}", message.getMessageType());
        }
    }
    
    /**
     * Handle Read Request
     */
    private void handleReadRequest(MatterMessage request, InetSocketAddress sender) {
        // Parse request payload to get attribute paths
        // For now, send a simple response
        MatterMessage response = new MatterMessage();
        response.setMessageType(MatterMessage.MSG_TYPE_READ_RESPONSE);
        response.setExchangeId(request.getExchangeId());
        response.setFrameControl(MatterMessage.FLAG_SERVER_MESSAGE);
        
        // TODO: Implement proper attribute reading
        response.setPayload(new byte[]{0x00}); // Placeholder
        
        sendMessage(response, sender);
    }
    
    /**
     * Handle Write Request
     */
    private void handleWriteRequest(MatterMessage request, InetSocketAddress sender) {
        // Parse request and update attributes
        MatterMessage response = new MatterMessage();
        response.setMessageType(MatterMessage.MSG_TYPE_WRITE_RESPONSE);
        response.setExchangeId(request.getExchangeId());
        response.setFrameControl(MatterMessage.FLAG_SERVER_MESSAGE);
        
        // TODO: Implement proper attribute writing
        response.setPayload(new byte[]{0x00}); // Success status
        
        sendMessage(response, sender);
    }
    
    /**
     * Handle Invoke Request (Command execution)
     */
    private void handleInvokeRequest(MatterMessage request, InetSocketAddress sender) {
        // Parse command and execute
        MatterMessage response = new MatterMessage();
        response.setMessageType(MatterMessage.MSG_TYPE_INVOKE_RESPONSE);
        response.setExchangeId(request.getExchangeId());
        response.setFrameControl(MatterMessage.FLAG_SERVER_MESSAGE);
        
        // TODO: Implement proper command execution
        response.setPayload(new byte[]{0x00}); // Success status
        
        sendMessage(response, sender);
    }
    
    /**
     * Send message
     */
    private void sendMessage(MatterMessage message, InetSocketAddress recipient) {
        if (transport != null && transport.isRunning()) {
            byte[] data = message.encode();
            transport.send(data, recipient);
            logger.debug("Sent message: {} to {}", message, recipient);
        }
    }
    
    /**
     * Add endpoint
     */
    public void addEndpoint(int endpointId, Map<Integer, MatterCluster> clusters) {
        endpoints.put(endpointId, clusters);
        logger.info("Added endpoint {} with {} clusters", endpointId, clusters.size());
    }
    
    /**
     * Get cluster from endpoint
     */
    @SuppressWarnings("unchecked")
    public <T extends MatterCluster> T getCluster(int endpointId, int clusterId) {
        Map<Integer, MatterCluster> endpoint = endpoints.get(endpointId);
        if (endpoint != null) {
            return (T) endpoint.get(clusterId);
        }
        return null;
    }
    
    /**
     * Get next exchange ID for a connection
     */
    public int getNextExchangeId(String connectionId) {
        return exchangeIdGenerators
            .computeIfAbsent(connectionId, k -> new AtomicInteger(1))
            .getAndIncrement();
    }
    
    /**
     * Set server callback
     */
    public void setCallback(ServerCallback callback) {
        this.callback = callback;
    }
    
    /**
     * Get security manager
     */
    public SecurityManager getSecurityManager() {
        return securityManager;
    }
    
    /**
     * Check if server is running
     */
    public boolean isRunning() {
        return running;
    }
    
    /**
     * Get server port
     */
    public int getPort() {
        return port;
    }
    
    /**
     * Set node ID
     */
    public void setNodeId(long nodeId) {
        this.nodeId = nodeId;
    }
    
    /**
     * Get node ID
     */
    public long getNodeId() {
        return nodeId;
    }
    
    /**
     * Set fabric ID
     */
    public void setFabricId(String fabricId) {
        this.fabricId = fabricId;
    }
    
    /**
     * Get fabric ID
     */
    public String getFabricId() {
        return fabricId;
    }
}
