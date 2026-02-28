package com.matter.server;

import com.matter.server.cluster.OnOffCluster;
import com.matter.server.cluster.IdentifyCluster;
import com.matter.server.protocol.MatterMessage;
import com.matter.server.security.SecurityManager;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Matter Server Unit Tests
 */
public class MatterServerTest {
    
    private MatterServer server;
    
    @BeforeEach
    public void setUp() {
        server = new MatterServer(5540);
    }
    
    @AfterEach
    public void tearDown() {
        if (server != null && server.isRunning()) {
            server.stop();
        }
    }
    
    @Test
    public void testServerCreation() {
        assertNotNull(server);
        assertEquals(5540, server.getPort());
        assertFalse(server.isRunning());
    }
    
    @Test
    public void testServerStartStop() throws Exception {
        server.start();
        assertTrue(server.isRunning());
        
        server.stop();
        assertFalse(server.isRunning());
    }
    
    @Test
    public void testNodeIdConfiguration() {
        long testNodeId = 0x123456789ABCDEF0L;
        server.setNodeId(testNodeId);
        assertEquals(testNodeId, server.getNodeId());
    }
    
    @Test
    public void testFabricIdConfiguration() {
        String testFabricId = "TEST-FABRIC-001";
        server.setFabricId(testFabricId);
        assertEquals(testFabricId, server.getFabricId());
    }
    
    @Test
    public void testOnOffCluster() {
        OnOffCluster onOff = server.getCluster(0, 0x0006);
        assertNotNull(onOff);
        assertEquals(0x0006, onOff.getClusterId());
        assertEquals("On/Off", onOff.getClusterName());
        
        assertFalse(onOff.isOn());
        
        onOff.turnOn();
        assertTrue(onOff.isOn());
        
        onOff.turnOff();
        assertFalse(onOff.isOn());
        
        onOff.toggle();
        assertTrue(onOff.isOn());
    }
    
    @Test
    public void testIdentifyCluster() throws InterruptedException {
        IdentifyCluster identify = server.getCluster(0, 0x0003);
        assertNotNull(identify);
        assertEquals(0x0003, identify.getClusterId());
        
        assertFalse(identify.isIdentifying());
        assertEquals(0, identify.getRemainingIdentifyTime());
        
        identify.startIdentify(3);
        assertTrue(identify.isIdentifying());
        assertEquals(3, identify.getRemainingIdentifyTime());
        
        Thread.sleep(2500);
        
        int remaining = identify.getRemainingIdentifyTime();
        assertTrue(remaining <= 1, "Expected remaining time <= 1, got " + remaining);
    }
    
    @Test
    public void testMatterMessageEncodeDecode() {
        MatterMessage original = new MatterMessage();
        original.setMessageType(MatterMessage.MSG_TYPE_READ_REQUEST);
        original.setExchangeId(42);
        original.setFrameControl(MatterMessage.FLAG_SERVER_MESSAGE);
        original.setPayload(new byte[]{0x01, 0x02, 0x03});
        
        byte[] encoded = original.encode();
        assertNotNull(encoded);
        assertTrue(encoded.length > 0);
        
        MatterMessage decoded = MatterMessage.decode(encoded);
        assertEquals(original.getMessageType(), decoded.getMessageType());
        assertEquals(original.getExchangeId(), decoded.getExchangeId());
        assertEquals(original.isServerMessage(), decoded.isServerMessage());
    }
    
    @Test
    public void testSecurityManager() {
        SecurityManager securityManager = server.getSecurityManager();
        assertNotNull(securityManager);
        
        byte[] publicKey = securityManager.getDevicePublicKey();
        assertNotNull(publicKey);
        assertEquals(65, publicKey.length);
        
        byte[] cert = securityManager.getDeviceCertificate();
        assertNotNull(cert);
        assertEquals(128, cert.length);
    }
    
    @Test
    public void testSecuritySessionCreation() {
        SecurityManager securityManager = server.getSecurityManager();
        long testNodeId = 0xABCDEF1234567890L;
        
        byte[] sigma1 = securityManager.createSigma1Message(testNodeId);
        assertNotNull(sigma1);
        assertTrue(sigma1.length > 0);
    }
    
    @Test
    public void testClusterAttributeReadWrite() {
        OnOffCluster onOff = server.getCluster(0, 0x0006);
        
        // Read attribute
        Object value = onOff.readAttribute(OnOffCluster.ATTR_ON_OFF);
        assertNotNull(value);
        assertEquals(Boolean.class, value.getClass());
        
        // Write attribute
        boolean result = onOff.writeAttribute(OnOffCluster.ATTR_ON_OFF, true);
        assertTrue(result);
        assertTrue(onOff.isOn());
        
        // Write invalid attribute
        result = onOff.writeAttribute(0xFFFF, true);
        assertFalse(result);
    }
    
    @Test
    public void testClusterCommandExecution() {
        OnOffCluster onOff = server.getCluster(0, 0x0006);
        
        // Execute Off command
        OnOffCluster.CommandResponse response = onOff.executeCommand(OnOffCluster.CMD_OFF, null);
        assertNotNull(response);
        assertTrue(response.isSuccess());
        assertFalse(onOff.isOn());
        
        // Execute On command
        response = onOff.executeCommand(OnOffCluster.CMD_ON, null);
        assertTrue(response.isSuccess());
        assertTrue(onOff.isOn());
        
        // Execute Toggle command
        response = onOff.executeCommand(OnOffCluster.CMD_TOGGLE, null);
        assertTrue(response.isSuccess());
        assertFalse(onOff.isOn());
    }
}
