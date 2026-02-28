package com.matter.server.model;

import com.matter.server.cluster.MatterCluster;

import java.util.HashMap;
import java.util.Map;

/**
 * Matter Device Model
 * 
 * 设备是 Matter 网络中的基本单元，包含：
 * - Node ID: 网络中唯一的节点标识
 * - Vendor ID: 厂商标识
 * - Product ID: 产品标识
 * - Endpoints: 设备上的功能端点
 * 
 * 每个 Endpoint 包含多个 Cluster，代表具体的功能。
 */
public class Device {
    
    // Standard Vendor IDs
    public static final int VENDOR_ID_MATTER = 0x0000;
    public static final int VENDOR_ID_GOOGLE = 0x0001;
    public static final int VENDOR_ID_AMAZON = 0x0002;
    public static final int VENDOR_ID_APPLE = 0x0003;
    public static final int VENDOR_ID_SAMSUNG = 0x0004;
    public static final int VENDOR_ID_XIAOMI = 0x0103;
    public static final int VENDOR_ID_TUYA = 0x015A;
    
    // Device Types
    public static final int DEVICE_TYPE_ON_OFF_LIGHT = 0x0100;
    public static final int DEVICE_TYPE_DIMMABLE_LIGHT = 0x0101;
    public static final int DEVICE_TYPE_COLOR_TEMPERATURE_LIGHT = 0x010C;
    public static final int DEVICE_TYPE_ON_OFF_PLUGIN_UNIT = 0x010A;
    public static final int DEVICE_TYPE_DIMMABLE_PLUGIN_UNIT = 0x010B;
    public static final int DEVICE_TYPE_THERMOSTAT = 0x0301;
    public static final int DEVICE_TYPE_DOOR_LOCK = 0x000A;
    public static final int DEVICE_TYPE_OCCUPANCY_SENSOR = 0x000F;
    
    private long nodeId;
    private int vendorId;
    private int productId;
    private String productName;
    private int deviceType;
    private Map<Integer, Map<Integer, MatterCluster>> endpoints;
    private boolean commissioned;
    private String fabricId;
    
    public Device(long nodeId, int vendorId, int productId) {
        this.nodeId = nodeId;
        this.vendorId = vendorId;
        this.productId = productId;
        this.endpoints = new HashMap<>();
        this.commissioned = false;
        
        // Initialize root endpoint (Endpoint 0)
        initRootEndpoint();
    }
    
    /**
     * Initialize root endpoint
     */
    private void initRootEndpoint() {
        Map<Integer, MatterCluster> rootEndpoint = new HashMap<>();
        endpoints.put(0, rootEndpoint);
    }
    
    /**
     * Add endpoint to device
     */
    public void addEndpoint(int endpointId, int endpointType) {
        Map<Integer, MatterCluster> endpoint = new HashMap<>();
        endpoints.put(endpointId, endpoint);
    }
    
    /**
     * Add cluster to endpoint
     */
    public void addCluster(int endpointId, MatterCluster cluster) {
        Map<Integer, MatterCluster> endpoint = endpoints.computeIfAbsent(
            endpointId, k -> new HashMap<>()
        );
        endpoint.put(cluster.getClusterId(), cluster);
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
     * Get all endpoints
     */
    public Map<Integer, Map<Integer, MatterCluster>> getEndpoints() {
        return new HashMap<>(endpoints);
    }
    
    // Getters and Setters
    public long getNodeId() { return nodeId; }
    public void setNodeId(long nodeId) { this.nodeId = nodeId; }
    
    public int getVendorId() { return vendorId; }
    public void setVendorId(int vendorId) { this.vendorId = vendorId; }
    
    public int getProductId() { return productId; }
    public void setProductId(int productId) { this.productId = productId; }
    
    public String getProductName() { return productName; }
    public void setProductName(String productName) { this.productName = productName; }
    
    public int getDeviceType() { return deviceType; }
    public void setDeviceType(int deviceType) { this.deviceType = deviceType; }
    
    public boolean isCommissioned() { return commissioned; }
    public void setCommissioned(boolean commissioned) { this.commissioned = commissioned; }
    
    public String getFabricId() { return fabricId; }
    public void setFabricId(String fabricId) { this.fabricId = fabricId; }
    
    @Override
    public String toString() {
        return String.format("Device[nodeId=%d, vendorId=0x%04X, productId=0x%04X, type=0x%04X, commissioned=%b]",
                nodeId, vendorId, productId, deviceType, commissioned);
    }
}
