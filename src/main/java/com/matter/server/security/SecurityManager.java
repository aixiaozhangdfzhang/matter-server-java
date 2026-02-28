package com.matter.server.security;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Matter Security Manager
 * 
 * 负责 Matter 协议的安全功能：
 * - CASE (Cryptographic Authenticated Session Establishment) 会话建立
 * - 消息加密和解密
 * - 密钥派生和管理
 * - 消息完整性校验 (MIC)
 * 
 * Matter 使用 SPKE+ (Password-Authenticated Key Exchange) 进行配对，
 * 然后使用 AES-CCM 进行消息加密。
 */
public class SecurityManager {
    
    private static final Logger logger = LoggerFactory.getLogger(SecurityManager.class);
    
    // Active sessions
    private Map<String, SecuritySession> sessions;
    
    // Device keys
    private byte[] devicePrivateKey;
    private byte[] devicePublicKey;
    private byte[] deviceCert;
    
    // Random generator
    private SecureRandom random;
    
    public SecurityManager() {
        this.sessions = new ConcurrentHashMap<>();
        this.random = new SecureRandom();
        generateDeviceKeys();
    }
    
    /**
     * Generate device key pair (simplified for demo)
     * In production, use proper EC key generation (P256 curve)
     */
    private void generateDeviceKeys() {
        devicePrivateKey = new byte[32];
        devicePublicKey = new byte[65];
        deviceCert = new byte[128];
        
        random.nextBytes(devicePrivateKey);
        random.nextBytes(devicePublicKey);
        random.nextBytes(deviceCert);
        
        logger.info("Generated device key pair");
    }
    
    /**
     * Start CASE session initiation
     * 
     * CASE v1 Sigma1 message structure:
     * - Protocol ID
     * - Message Type (0x30 - Sigma1)
     * - Initiator Random (8 bytes)
     * - Initiator Session ID (2 bytes)
     * - Destination Node ID (8 bytes)
     * - Initiator Ephemeral Public Key (65 bytes)
     * - Initiator Identity Key Information (optional)
     */
    public byte[] createSigma1Message(long destinationNodeId) {
        byte[] initiatorRandom = new byte[8];
        random.nextBytes(initiatorRandom);
        
        byte[] initiatorSessionId = new byte[2];
        random.nextBytes(initiatorSessionId);
        
        // Build Sigma1 message (simplified)
        byte[] sigma1 = new byte[8 + 2 + 8 + 65];
        System.arraycopy(initiatorRandom, 0, sigma1, 0, 8);
        System.arraycopy(initiatorSessionId, 0, sigma1, 8, 2);
        
        // Destination Node ID
        for (int i = 0; i < 8; i++) {
            sigma1[10 + i] = (byte) ((destinationNodeId >> (i * 8)) & 0xFF);
        }
        
        // Ephemeral public key (placeholder)
        System.arraycopy(devicePublicKey, 0, sigma1, 18, 65);
        
        String sessionId = bytesToHex(initiatorSessionId);
        sessions.put(sessionId, new SecuritySession(sessionId, destinationNodeId));
        
        logger.debug("Created Sigma1 message for node {}", destinationNodeId);
        return sigma1;
    }
    
    /**
     * Process Sigma2 message (response from responder)
     */
    public SecuritySession processSigma2Message(byte[] sigma2Data, String sessionId) {
        SecuritySession session = sessions.get(sessionId);
        if (session == null) {
            logger.warn("Session not found: {}", sessionId);
            return null;
        }
        
        // Parse Sigma2 and derive shared secret
        // In production: perform ECDH key exchange
        
        session.setState(SecuritySession.State.SIGMA2_RECEIVED);
        logger.debug("Processed Sigma2 message for session {}", sessionId);
        
        return session;
    }
    
    /**
     * Complete CASE handshake with Sigma3
     */
    public byte[] createSigma3Message(String sessionId) {
        SecuritySession session = sessions.get(sessionId);
        if (session == null) {
            return null;
        }
        
        // Generate Sigma3 (final handshake message)
        byte[] sigma3 = new byte[32]; // Simplified
        random.nextBytes(sigma3);
        
        session.setState(SecuritySession.State.ACTIVE);
        session.setEstablished(true);
        
        logger.info("CASE session established: {}", sessionId);
        return sigma3;
    }
    
    /**
     * Encrypt message payload
     * 
     * Uses AES-CCM mode with:
     * - 128-bit key
     * - 13-byte nonce
     * - 4-byte MIC
     */
    public byte[] encrypt(byte[] plaintext, SecuritySession session) {
        if (!session.isEstablished()) {
            logger.warn("Cannot encrypt: session not established");
            return plaintext; // Return unencrypted for demo
        }
        
        // In production: implement AES-CCM encryption
        // For demo: return plaintext with placeholder MIC
        byte[] encrypted = Arrays.copyOf(plaintext, plaintext.length + 4);
        // Add placeholder MIC
        encrypted[encrypted.length - 4] = (byte) 0xDE;
        encrypted[encrypted.length - 3] = (byte) 0xAD;
        encrypted[encrypted.length - 2] = (byte) 0xBE;
        encrypted[encrypted.length - 1] = (byte) 0xEF;
        
        return encrypted;
    }
    
    /**
     * Decrypt message payload
     */
    public byte[] decrypt(byte[] ciphertext, SecuritySession session) {
        if (!session.isEstablished()) {
            logger.warn("Cannot decrypt: session not established");
            return ciphertext; // Return as-is for demo
        }
        
        // In production: implement AES-CCM decryption with MIC verification
        // For demo: return ciphertext without last 4 bytes (MIC)
        if (ciphertext.length > 4) {
            return Arrays.copyOf(ciphertext, ciphertext.length - 4);
        }
        return ciphertext;
    }
    
    /**
     * Get or create session
     */
    public SecuritySession getSession(String sessionId) {
        return sessions.get(sessionId);
    }
    
    /**
     * Remove session
     */
    public void removeSession(String sessionId) {
        sessions.remove(sessionId);
        logger.debug("Removed session: {}", sessionId);
    }
    
    /**
     * Get device public key
     */
    public byte[] getDevicePublicKey() {
        return Arrays.copyOf(devicePublicKey, devicePublicKey.length);
    }
    
    /**
     * Get device certificate
     */
    public byte[] getDeviceCertificate() {
        return Arrays.copyOf(deviceCert, deviceCert.length);
    }
    
    /**
     * Convert bytes to hex string
     */
    private String bytesToHex(byte[] bytes) {
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }
    
    /**
     * Security Session class
     */
    public static class SecuritySession {
        public enum State {
            INITIATED,
            SIGMA1_SENT,
            SIGMA2_RECEIVED,
            SIGMA3_SENT,
            ACTIVE,
            CLOSED
        }
        
        private String sessionId;
        private long peerNodeId;
        private State state;
        private boolean established;
        private byte[] sharedSecret;
        private long createTime;
        private long lastActivityTime;
        
        public SecuritySession(String sessionId, long peerNodeId) {
            this.sessionId = sessionId;
            this.peerNodeId = peerNodeId;
            this.state = State.INITIATED;
            this.established = false;
            this.createTime = System.currentTimeMillis();
            this.lastActivityTime = this.createTime;
        }
        
        public String getSessionId() { return sessionId; }
        public long getPeerNodeId() { return peerNodeId; }
        public State getState() { return state; }
        public void setState(State state) { this.state = state; }
        public boolean isEstablished() { return established; }
        public void setEstablished(boolean established) { this.established = established; }
        public byte[] getSharedSecret() { return sharedSecret; }
        public void setSharedSecret(byte[] sharedSecret) { this.sharedSecret = sharedSecret; }
        
        public long getCreateTime() { return createTime; }
        public long getLastActivityTime() { return lastActivityTime; }
        public void updateActivity() { this.lastActivityTime = System.currentTimeMillis(); }
        
        public boolean isExpired(long timeoutMs) {
            return System.currentTimeMillis() - lastActivityTime > timeoutMs;
        }
    }
}
