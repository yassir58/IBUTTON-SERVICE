package com.pos.ibutton.service;

import com.pos.ibutton.config.IButtonConfiguration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Service
public class IButtonService {

    private static final Logger logger = LoggerFactory.getLogger(IButtonService.class);

    private final IButtonConfiguration config;
    private final SerialPortService serialPortService;
    private final KeySimulatorService keySimulatorService;

    private String lastKeyId = null;
    private long lastKeyTime = 0;
    private final AtomicLong startTime = new AtomicLong();
    private final Map<String, Object> statistics = new ConcurrentHashMap<>();

    public IButtonService(IButtonConfiguration config,
                          SerialPortService serialPortService,
                          KeySimulatorService keySimulatorService) {
        this.config = config;
        this.serialPortService = serialPortService;
        this.keySimulatorService = keySimulatorService;

    }

    @PostConstruct
    public void initialize() {
        startTime.set(System.currentTimeMillis());
        logger.info("🚀 Starting iButton Authentication Agent for POS Cloud Application...");
        logger.info("📋 Configuration Summary:");
        logger.info("   Serial Port: {}", config.getSerialPort());
        logger.info("   Baud Rate: {}", config.getSerialBaudRate());
        logger.info("   WebSocket Port: {}", config.getWebsocketPort());
        logger.info("   Remove Code: {}", config.getRemoveCodeHex());
        logger.info("   Debounce Time: {}ms", config.getDebounceTime());

        initializeStatistics();
    }

    @PreDestroy
    public void shutdown() {
        logger.info("🛑 Shutting down iButton Authentication Agent...");

    }

    private void initializeStatistics() {
        statistics.put("insertions", 0);
        statistics.put("removals", 0);
        statistics.put("duplicates_filtered", 0);
        statistics.put("invalid_keys", 0);
        statistics.put("start_time", LocalDateTime.now());
    }

    @EventListener
    public void handleSerialConnection(SerialPortService.SerialConnectionEvent event) {
        boolean connected = event.isConnected();
        logger.info("📡 Serial connection status changed: {}", connected ? "CONNECTED" : "DISCONNECTED");

        if (connected) {
            statistics.put("last_connected", LocalDateTime.now());
        } else {
            statistics.put("last_disconnected", LocalDateTime.now());
        }
    }

    @EventListener
    public void handleIButtonInserted(SerialPortService.IButtonInsertedEvent event) {
        String keyId = event.getKeyId();

        // Debounce duplicate reads
        long currentTime = System.currentTimeMillis();
        if (keyId.equals(lastKeyId) && (currentTime - lastKeyTime) < config.getDebounceTime()) {
            logger.debug("🔄 Duplicate iButton read ignored (debounced)");
            statistics.put("duplicates_filtered", (Integer) statistics.get("duplicates_filtered") + 1);
            return;
        }

        lastKeyId = keyId;
        lastKeyTime = currentTime;

        logger.info("🔑 Processing iButton insertion: {}", keyId);

        // Update statistics
        statistics.put("insertions", (Integer) statistics.get("insertions") + 1);
        statistics.put("last_key_id", keyId);
        statistics.put("last_insertion_time", LocalDateTime.now());

        // Send key simulation (first 8 characters, lowercase)
        String simulatedKey = keyId.substring(0, Math.min(8, keyId.length())).toLowerCase();

        try {
            keySimulatorService.sendCharsInOrder(simulatedKey);
            logger.debug("⌨️ Key simulation sent: {}", simulatedKey);
        } catch (Exception e) {
            logger.error("❌ Failed to simulate key input", e);
        }

        // Broadcast to WebSocket clients
    }

    @EventListener
    public void handleIButtonRemoved(SerialPortService.IButtonRemovedEvent event) {
        logger.info("🔓 Processing iButton removal");

        lastKeyId = null;

        // Update statistics
        statistics.put("removals", (Integer) statistics.get("removals") + 1);
        statistics.put("last_removal_time", LocalDateTime.now());

        // Send remove command
        try {
            keySimulatorService.sendCharsInOrder("remove");
            logger.debug("⌨️ Remove command sent");
        } catch (Exception e) {
            logger.error("❌ Failed to send remove command", e);
        }

        // Broadcast to WebSocket clients
    }

    // Public API methods
    public Map<String, Object> getStatus() {
        Map<String, Object> status = new HashMap<>();

        status.put("connected", serialPortService.isConnected());
        status.put("port", serialPortService.getPortName());
        status.put("baudRate", serialPortService.getBaudRate());
        status.put("lastKeyId", lastKeyId);
        status.put("uptime", (System.currentTimeMillis() - startTime.get()) / 1000);
        status.put("reconnectAttempts", serialPortService.getReconnectAttempts());
        status.put("keySimulationAvailable", keySimulatorService.isAvailable());
        status.put("statistics", new HashMap<>(statistics));
        status.put("timestamp", LocalDateTime.now());

        return status;
    }

    public void disconnect() {
        logger.info("🔌 Manual disconnect requested");
        serialPortService.disconnect();
    }

    public void reconnect() {
        logger.info("🔄 Manual reconnect requested");
        serialPortService.reconnect();
    }

    public Map<String, Object> getConfiguration() {
        Map<String, Object> configMap = new HashMap<>();
        configMap.put("serialPort", config.getSerialPort());
        configMap.put("serialBaudRate", config.getSerialBaudRate());
        configMap.put("removeCodeHex", config.getRemoveCodeHex());
        configMap.put("websocketPort", config.getWebsocketPort());
        configMap.put("reconnectInterval", config.getReconnectInterval());
        configMap.put("maxReconnectAttempts", config.getMaxReconnectAttempts());
        configMap.put("debounceTime", config.getDebounceTime());
        configMap.put("minKeyLength", config.getMinKeyLength());
        configMap.put("maxKeyLength", config.getMaxKeyLength());
        return configMap;
    }

    public void resetStatistics() {
        logger.info("📊 Resetting statistics");
        initializeStatistics();
    }

    public String getLastKeyId() {
        return lastKeyId;
    }

    public boolean isConnected() {
        return serialPortService.isConnected();
    }
}