package com.matter.server.cluster;

import java.util.function.Consumer;

/**
 * On/Off Cluster (Cluster ID: 0x0006)
 * 
 * 最基本的 Cluster，用于控制设备的开关状态。
 * 
 * Attributes:
 * - 0x0000: OnOff (boolean)
 * - 0x4000: GlobalSceneControl (boolean)
 * - 0x4001: OnTime (uint16)
 * - 0x4002: OffWaitTime (uint16)
 * 
 * Commands:
 * - 0x00: Off
 * - 0x01: On
 * - 0x02: Toggle
 * - 0x40: OffWithEffect
 * - 0x41: OnWithRecallGlobalScene
 * - 0x42: OnWithTimedOff
 */
public class OnOffCluster extends MatterCluster {
    
    // Attribute IDs
    public static final int ATTR_ON_OFF = 0x0000;
    public static final int ATTR_GLOBAL_SCENE_CONTROL = 0x4000;
    public static final int ATTR_ON_TIME = 0x4001;
    public static final int ATTR_OFF_WAIT_TIME = 0x4002;
    
    // Command IDs
    public static final int CMD_OFF = 0x00;
    public static final int CMD_ON = 0x01;
    public static final int CMD_TOGGLE = 0x02;
    public static final int CMD_OFF_WITH_EFFECT = 0x40;
    public static final int CMD_ON_WITH_RECALL_GLOBAL_SCENE = 0x41;
    public static final int CMD_ON_WITH_TIMED_OFF = 0x42;
    
    private boolean onOff;
    private Consumer<Boolean> stateChangeListener;
    
    public OnOffCluster() {
        super(0x0006, "On/Off");
        this.onOff = false;
    }
    
    @Override
    protected void initAttributes() {
        attributes.put(ATTR_ON_OFF, false);
        attributes.put(ATTR_GLOBAL_SCENE_CONTROL, true);
        attributes.put(ATTR_ON_TIME, 0);
        attributes.put(ATTR_OFF_WAIT_TIME, 0);
    }
    
    @Override
    protected void initCommands() {
        commands.put(CMD_OFF, new Command(CMD_OFF, "Off") {
            @Override
            public CommandResponse execute(Object[] params) {
                setOnOff(false);
                return CommandResponse.success(null);
            }
        });
        
        commands.put(CMD_ON, new Command(CMD_ON, "On") {
            @Override
            public CommandResponse execute(Object[] params) {
                setOnOff(true);
                return CommandResponse.success(null);
            }
        });
        
        commands.put(CMD_TOGGLE, new Command(CMD_TOGGLE, "Toggle") {
            @Override
            public CommandResponse execute(Object[] params) {
                setOnOff(!onOff);
                return CommandResponse.success(null);
            }
        });
    }
    
    @Override
    protected void onAttributeWrite(int attributeId, Object value) {
        if (attributeId == ATTR_ON_OFF && value instanceof Boolean) {
            setOnOff((Boolean) value);
        }
    }
    
    /**
     * Set on/off state
     */
    public void setOnOff(boolean on) {
        this.onOff = on;
        attributes.put(ATTR_ON_OFF, on);
        if (stateChangeListener != null) {
            stateChangeListener.accept(on);
        }
    }
    
    /**
     * Get current on/off state
     */
    public boolean isOn() {
        return onOff;
    }
    
    /**
     * Register state change listener
     */
    public void setStateChangeListener(Consumer<Boolean> listener) {
        this.stateChangeListener = listener;
    }
    
    /**
     * Turn on
     */
    public void turnOn() {
        setOnOff(true);
    }
    
    /**
     * Turn off
     */
    public void turnOff() {
        setOnOff(false);
    }
    
    /**
     * Toggle state
     */
    public void toggle() {
        setOnOff(!onOff);
    }
}
