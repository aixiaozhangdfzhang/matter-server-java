package com.matter.server.cluster;

import java.util.HashMap;
import java.util.Map;

/**
 * Matter Cluster Base Class
 * 
 * Cluster 是 Matter 协议中设备功能的抽象单元。
 * 每个 Cluster 定义了一组 Attributes（属性）、Commands（命令）和 Events（事件）。
 * 
 * 标准 Cluster 列表（部分）：
 * - 0x0003: Identify Cluster
 * - 0x0004: Groups Cluster
 * - 0x0005: Scenes Cluster
 * - 0x0006: On/Off Cluster
 * - 0x0008: Level Control Cluster
 * - 0x0102: Door Lock Cluster
 * - 0x0201: Thermostat Cluster
 * - 0x0300: Color Control Cluster
 * - 0x0400: Illuminance Measurement Cluster
 * - 0x0402: Temperature Measurement Cluster
 * - 0x0403: Pressure Measurement Cluster
 */
public abstract class MatterCluster {
    
    protected int clusterId;
    protected String clusterName;
    protected int revision;
    protected Map<Integer, Object> attributes;
    protected Map<Integer, Command> commands;
    
    public MatterCluster(int clusterId, String clusterName) {
        this.clusterId = clusterId;
        this.clusterName = clusterName;
        this.revision = 1;
        this.attributes = new HashMap<>();
        this.commands = new HashMap<>();
        initAttributes();
        initCommands();
    }
    
    /**
     * Initialize cluster-specific attributes
     */
    protected abstract void initAttributes();
    
    /**
     * Initialize cluster-specific commands
     */
    protected void initCommands() {
        // Default: no commands
    }
    
    /**
     * Read attribute value
     */
    public Object readAttribute(int attributeId) {
        return attributes.get(attributeId);
    }
    
    /**
     * Write attribute value
     */
    public boolean writeAttribute(int attributeId, Object value) {
        if (attributes.containsKey(attributeId)) {
            attributes.put(attributeId, value);
            onAttributeWrite(attributeId, value);
            return true;
        }
        return false;
    }
    
    /**
     * Callback when attribute is written
     */
    protected void onAttributeWrite(int attributeId, Object value) {
        // Override in subclasses for custom behavior
    }
    
    /**
     * Execute command
     */
    public CommandResponse executeCommand(int commandId, Object[] params) {
        Command cmd = commands.get(commandId);
        if (cmd != null) {
            return cmd.execute(params);
        }
        return CommandResponse.error("Command not supported");
    }
    
    /**
     * Get cluster ID
     */
    public int getClusterId() {
        return clusterId;
    }
    
    /**
     * Get cluster name
     */
    public String getClusterName() {
        return clusterName;
    }
    
    /**
     * Get all attributes
     */
    public Map<Integer, Object> getAttributes() {
        return new HashMap<>(attributes);
    }
    
    // Standard attribute IDs
    public static final int ATTR_CLUSTER_REVISION = 0xFFFD;
    public static final int ATTR_FEATURE_MAP = 0xFFFC;
    
    // Command class
    public static abstract class Command {
        private int commandId;
        private String name;
        
        public Command(int commandId, String name) {
            this.commandId = commandId;
            this.name = name;
        }
        
        public abstract CommandResponse execute(Object[] params);
        
        public int getCommandId() { return commandId; }
        public String getName() { return name; }
    }
    
    // Command Response class
    public static class CommandResponse {
        private boolean success;
        private Object result;
        private String error;
        
        public CommandResponse(boolean success, Object result, String error) {
            this.success = success;
            this.result = result;
            this.error = error;
        }
        
        public static CommandResponse success(Object result) {
            return new CommandResponse(true, result, null);
        }
        
        public static CommandResponse error(String error) {
            return new CommandResponse(false, null, error);
        }
        
        public boolean isSuccess() { return success; }
        public Object getResult() { return result; }
        public String getError() { return error; }
    }
}
