package com.matter.server.protocol;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

/**
 * Matter Protocol Message Structure
 * 
 * Matter 协议消息格式：
 * - Frame Header: 消息帧头
 * - Security Header: 安全头（可选）
 * - Payload: 负载数据
 * - MIC: 消息完整性校验（可选）
 */
public class MatterMessage {
    
    // Frame Control Flags
    public static final int FLAG_SERVER_MESSAGE = 0x01;
    public static final int FLAG_SECURED_MESSAGE = 0x02;
    public static final int FLAG_EXTENDED_HEADER = 0x04;
    
    // Message Types
    public static final int MSG_TYPE_STATUS_REPORT = 0x01;
    public static final int MSG_TYPE_READ_REQUEST = 0x02;
    public static final int MSG_TYPE_READ_RESPONSE = 0x03;
    public static final int MSG_TYPE_WRITE_REQUEST = 0x04;
    public static final int MSG_TYPE_WRITE_RESPONSE = 0x05;
    public static final int MSG_TYPE_INVOKE_REQUEST = 0x06;
    public static final int MSG_TYPE_INVOKE_RESPONSE = 0x07;
    
    private int frameControl;
    private int messageType;
    private int exchangeId;
    private int protocolId;
    private byte[] payload;
    private byte[] securityHeader;
    private byte[] mic;
    
    public MatterMessage() {
        this.frameControl = 0;
        this.messageType = 0;
        this.exchangeId = 0;
        this.protocolId = 0;
    }
    
    /**
     * Encode message to bytes
     */
    public byte[] encode() {
        // Calculate total size
        int headerSize = 4; // Frame control (2) + message type (1) + exchange ID (1)
        int totalSize = headerSize + (securityHeader != null ? securityHeader.length : 0) 
                      + (payload != null ? payload.length : 0)
                      + (mic != null ? mic.length : 0);
        
        ByteBuffer buffer = ByteBuffer.allocate(totalSize).order(ByteOrder.LITTLE_ENDIAN);
        
        // Frame Control (2 bytes)
        buffer.putShort((short) frameControl);
        
        // Message Type (1 byte)
        buffer.put((byte) messageType);
        
        // Exchange ID (1 byte)
        buffer.put((byte) exchangeId);
        
        // Security Header (if present)
        if (securityHeader != null) {
            buffer.put(securityHeader);
        }
        
        // Payload
        if (payload != null) {
            buffer.put(payload);
        }
        
        // MIC (if present)
        if (mic != null) {
            buffer.put(mic);
        }
        
        return buffer.array();
    }
    
    /**
     * Decode message from bytes
     */
    public static MatterMessage decode(byte[] data) {
        if (data == null || data.length < 4) {
            throw new IllegalArgumentException("Invalid message data");
        }
        
        ByteBuffer buffer = ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
        
        MatterMessage msg = new MatterMessage();
        msg.frameControl = Short.toUnsignedInt(buffer.getShort());
        msg.messageType = Byte.toUnsignedInt(buffer.get());
        msg.exchangeId = Byte.toUnsignedInt(buffer.get());
        
        // Parse security header if secured message
        if ((msg.frameControl & FLAG_SECURED_MESSAGE) != 0) {
            // TODO: Parse security header based on spec
            msg.securityHeader = new byte[8]; // Simplified
            buffer.get(msg.securityHeader);
        }
        
        // Remaining is payload
        int remaining = buffer.remaining();
        if (remaining > 0) {
            msg.payload = new byte[remaining];
            buffer.get(msg.payload);
        }
        
        return msg;
    }
    
    // Getters and Setters
    public int getFrameControl() { return frameControl; }
    public void setFrameControl(int frameControl) { this.frameControl = frameControl; }
    
    public int getMessageType() { return messageType; }
    public void setMessageType(int messageType) { this.messageType = messageType; }
    
    public int getExchangeId() { return exchangeId; }
    public void setExchangeId(int exchangeId) { this.exchangeId = exchangeId; }
    
    public int getProtocolId() { return protocolId; }
    public void setProtocolId(int protocolId) { this.protocolId = protocolId; }
    
    public byte[] getPayload() { return payload; }
    public void setPayload(byte[] payload) { this.payload = payload; }
    
    public byte[] getSecurityHeader() { return securityHeader; }
    public void setSecurityHeader(byte[] securityHeader) { this.securityHeader = securityHeader; }
    
    public byte[] getMic() { return mic; }
    public void setMic(byte[] mic) { this.mic = mic; }
    
    public boolean isSecured() {
        return (frameControl & FLAG_SECURED_MESSAGE) != 0;
    }
    
    public boolean isServerMessage() {
        return (frameControl & FLAG_SERVER_MESSAGE) != 0;
    }
    
    @Override
    public String toString() {
        return String.format("MatterMessage[type=0x%02X, exchangeId=%d, secured=%b, payloadSize=%d]",
                messageType, exchangeId, isSecured(), payload != null ? payload.length : 0);
    }
}
