package com.matter.server.transport;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.SocketException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * UDP Transport for Matter Protocol
 * 
 * Matter 协议默认使用 UDP 端口 5540 进行通信。
 * 支持 IPv4 和 IPv6。
 * 
 * 功能：
 * - 接收 Matter 消息
 * - 发送 Matter 消息
 * - 多播支持（用于设备发现）
 */
public class UdpTransport {
    
    private static final Logger logger = LoggerFactory.getLogger(UdpTransport.class);
    
    // Matter multicast address (IPv6)
    public static final String MATTER_MULTICAST_IPV6 = "FF0X::FB";
    // Matter multicast address (IPv4)
    public static final String MATTER_MULTICAST_IPV4 = "224.251.251.250";
    
    private int port;
    private DatagramSocket socket;
    private ExecutorService executor;
    private AtomicBoolean running;
    private TransportCallback callback;
    
    public interface TransportCallback {
        void onMessageReceived(byte[] data, InetSocketAddress sender);
        void onError(Exception e);
    }
    
    public UdpTransport(int port, TransportCallback callback) {
        this.port = port;
        this.callback = callback;
        this.running = new AtomicBoolean(false);
    }
    
    /**
     * Start the UDP transport
     */
    public void start() throws SocketException {
        if (running.get()) {
            logger.warn("Transport is already running");
            return;
        }
        
        logger.info("Starting UDP transport on port {}", port);
        
        // Create socket
        socket = new DatagramSocket(null);
        socket.setReuseAddress(true);
        socket.bind(new InetSocketAddress(port));
        
        // Set socket options
        socket.setReceiveBufferSize(65535);
        socket.setSendBufferSize(65535);
        
        // Start receive thread
        running.set(true);
        executor = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "Matter-Udp-Receiver");
            t.setDaemon(true);
            return t;
        });
        executor.submit(this::receiveLoop);
        
        logger.info("UDP transport started");
    }
    
    /**
     * Stop the UDP transport
     */
    public void stop() {
        if (!running.get()) {
            return;
        }
        
        logger.info("Stopping UDP transport");
        
        running.set(false);
        
        if (socket != null && !socket.isClosed()) {
            socket.close();
        }
        
        if (executor != null) {
            executor.shutdownNow();
        }
        
        logger.info("UDP transport stopped");
    }
    
    /**
     * Receive loop
     */
    private void receiveLoop() {
        byte[] buffer = new byte[65535];
        
        while (running.get()) {
            try {
                DatagramPacket packet = new DatagramPacket(buffer, buffer.length);
                socket.receive(packet);
                
                if (!running.get()) {
                    break;
                }
                
                byte[] data = new byte[packet.getLength()];
                System.arraycopy(buffer, 0, data, 0, packet.getLength());
                
                InetSocketAddress sender = new InetSocketAddress(
                    packet.getAddress(),
                    packet.getPort()
                );
                
                logger.debug("Received {} bytes from {}", data.length, sender);
                
                if (callback != null) {
                    callback.onMessageReceived(data, sender);
                }
                
            } catch (IOException e) {
                if (running.get()) {
                    logger.error("Error receiving packet", e);
                    if (callback != null) {
                        callback.onError(e);
                    }
                }
            }
        }
    }
    
    /**
     * Send message to recipient
     */
    public void send(byte[] data, InetSocketAddress recipient) {
        if (!running.get() || socket == null || socket.isClosed()) {
            logger.warn("Cannot send: transport not running");
            return;
        }
        
        try {
            DatagramPacket packet = new DatagramPacket(data, data.length, recipient);
            socket.send(packet);
            logger.debug("Sent {} bytes to {}", data.length, recipient);
        } catch (IOException e) {
            logger.error("Error sending packet to {}", recipient, e);
            if (callback != null) {
                callback.onError(e);
            }
        }
    }
    
    /**
     * Send message to multicast address
     */
    public void sendMulticast(byte[] data) {
        if (!running.get() || socket == null || socket.isClosed()) {
            logger.warn("Cannot send multicast: transport not running");
            return;
        }
        
        try {
            // Send to IPv4 multicast
            InetSocketAddress multicastAddr = new InetSocketAddress(
                MATTER_MULTICAST_IPV4,
                port
            );
            DatagramPacket packet = new DatagramPacket(data, data.length, multicastAddr);
            socket.send(packet);
            logger.debug("Sent multicast message");
        } catch (IOException e) {
            logger.error("Error sending multicast packet", e);
        }
    }
    
    /**
     * Check if transport is running
     */
    public boolean isRunning() {
        return running.get();
    }
    
    /**
     * Get local port
     */
    public int getPort() {
        return port;
    }
    
    /**
     * Get socket (for advanced operations)
     */
    public DatagramSocket getSocket() {
        return socket;
    }
}
