package com.pos.ibutton.service;

import com.fazecast.jSerialComm.SerialPort;
import com.fazecast.jSerialComm.SerialPortDataListener;
import com.fazecast.jSerialComm.SerialPortEvent;
import com.pos.ibutton.config.IButtonConfiguration;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
public class SerialPortService {

    private static final Logger logger = LoggerFactory.getLogger(SerialPortService.class);

    private final IButtonConfiguration config;
    private final ApplicationEventPublisher eventPublisher;
    private final ScheduledExecutorService scheduler = Executors.newScheduledThreadPool(2);

    private SerialPort serialPort;
    private final AtomicInteger reconnectAttempts = new AtomicInteger(0);
    private final AtomicBoolean isConnected = new AtomicBoolean(false);
    private final AtomicBoolean isShuttingDown = new AtomicBoolean(false);

    public SerialPortService(IButtonConfiguration config, ApplicationEventPublisher eventPublisher) {
        this.config = config;
        this.eventPublisher = eventPublisher;
    }

    @PostConstruct
    public void initialize() {
        logger.info("🚀 Initializing Serial Port Service");
        logger.info("📋 Configuration - Port: {}, Baud Rate: {}",
                config.getSerialPort(), config.getSerialBaudRate());
        setupSerialPort();
    }

    @PreDestroy
    public void shutdown() {
        logger.info("🛑 Shutting down Serial Port Service");
        isShuttingDown.set(true);

        if (serialPort != null && serialPort.isOpen()) {
            serialPort.closePort();
        }

        scheduler.shutdown();
        try {
            if (!scheduler.awaitTermination(5, TimeUnit.SECONDS)) {
                scheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            scheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }

    private void setupSerialPort() {
        logger.debug("🔌 Setting up serial port connection to {}", config.getSerialPort());

        // Find the serial port
        SerialPort[] ports = SerialPort.getCommPorts();
        serialPort = null;

        for (SerialPort port : ports) {
            if (port.getSystemPortName().equals(config.getSerialPort())) {
                serialPort = port;
                break;
            }
        }

        if (serialPort == null) {
            logger.error("❌ Serial port {} not found", config.getSerialPort());
            scheduleReconnect();
            return;
        }

        // Configure port parameters
        serialPort.setBaudRate(config.getSerialBaudRate());
        serialPort.setNumDataBits(8);
        serialPort.setNumStopBits(1);
        serialPort.setParity(SerialPort.NO_PARITY);

        // Set timeouts
        serialPort.setComPortTimeouts(SerialPort.TIMEOUT_READ_SEMI_BLOCKING, 1000, 0);

        // Add data listener
        serialPort.addDataListener(new SerialPortDataListener() {
            @Override
            public int getListeningEvents() {
                return SerialPort.LISTENING_EVENT_DATA_AVAILABLE;
            }

            @Override
            public void serialEvent(SerialPortEvent event) {
                if (event.getEventType() != SerialPort.LISTENING_EVENT_DATA_AVAILABLE) {
                    return;
                }

                byte[] buffer = new byte[1024];
                int numRead = serialPort.readBytes(buffer, buffer.length);

                if (numRead > 0) {
                    byte[] data = new byte[numRead];
                    System.arraycopy(buffer, 0, data, 0, numRead);
                    handleSerialData(data);
                }
            }
        });

        // Attempt to open the port
        connectSerial();
    }

    private void connectSerial() {
        if (isShuttingDown.get()) {
            return;
        }

        try {
            if (serialPort.openPort()) {
                logger.info("✅ Serial port {} opened at {} baud",
                        config.getSerialPort(), config.getSerialBaudRate());
                isConnected.set(true);
                reconnectAttempts.set(0);

                // Publish connection event
                eventPublisher.publishEvent(new SerialConnectionEvent(this, true));

            } else {
                logger.error("❌ Failed to open serial port {}", config.getSerialPort());
                isConnected.set(false);
                scheduleReconnect();
            }
        } catch (Exception e) {
            logger.error("❌ Error opening serial port: {}", e.getMessage());
            isConnected.set(false);
            scheduleReconnect();
        }
    }

    private void scheduleReconnect() {
        if (isShuttingDown.get()) {
            return;
        }

        int currentAttempts = reconnectAttempts.incrementAndGet();

        if (currentAttempts >= config.getMaxReconnectAttempts()) {
            logger.error("❌ Max reconnection attempts ({}) reached. Giving up.",
                    config.getMaxReconnectAttempts());
            return;
        }

        logger.info("🔄 Scheduling reconnection attempt {}/{} in {}ms",
                currentAttempts, config.getMaxReconnectAttempts(), config.getReconnectInterval());

        scheduler.schedule(() -> {
            if (!isConnected.get() && !isShuttingDown.get()) {
                logger.info("🔄 Reconnection attempt {}...", currentAttempts);
                setupSerialPort();
            }
        }, config.getReconnectInterval(), TimeUnit.MILLISECONDS);
    }

    private void handleSerialData(byte[] data) {
        try {
            String hex = bytesToHex(data).toLowerCase();
            String ascii = new String(data).trim();

            logger.debug("📥 Received data - HEX: {}, ASCII: {}", hex, ascii);

            // Check for remove code
            if (hex.contains(config.getRemoveCodeHex().toLowerCase())) {
                handleRemoveEvent();
                return;
            }

            // Process potential iButton insertion
            handlePotentialInsert(ascii, hex);

        } catch (Exception e) {
            logger.error("❌ Error processing serial data", e);
        }
    }

    private void handleRemoveEvent() {
        logger.info("❌ iButton removed");
        eventPublisher.publishEvent(new IButtonRemovedEvent(this));
    }

    private void handlePotentialInsert(String ascii, String hex) {
        String keyId = extractKeyId(ascii, hex);

        if (keyId == null || keyId.isEmpty()) {
            logger.debug("⚠️ Invalid or incomplete iButton data received");
            return;
        }

        logger.info("🔑 iButton inserted: {}", keyId);
        eventPublisher.publishEvent(new IButtonInsertedEvent(this, keyId));
    }

    private String extractKeyId(String ascii, String hex) {
        // Try ASCII first - remove non-alphanumeric characters and validate
        String keyId = ascii.replaceAll("[^0-9A-Fa-f]", "").toUpperCase();

        // If ASCII doesn't yield a valid key, try extracting from hex
        if (!isValidKeyId(keyId)) {
            // Extract meaningful hex data (skip common prefixes/suffixes)
            keyId = hex.replaceAll("^(0d0a|0a0d|0a|0d)*", "") // Remove line endings
                    .replaceAll("(0d0a|0a0d|0a|0d)*$", "")
                    .replaceAll("[^0-9a-f]", "")
                    .toUpperCase();
        }

        return isValidKeyId(keyId) ? keyId : null;
    }

    private boolean isValidKeyId(String keyId) {
        if (keyId == null || keyId.isEmpty()) {
            return false;
        }

        // Check length constraints
        if (keyId.length() < config.getMinKeyLength() || keyId.length() > config.getMaxKeyLength()) {
            return false;
        }

        // Check if it's valid hexadecimal
        if (!keyId.matches("^[0-9A-F]+$")) {
            return false;
        }

        // Check if it's not all zeros or all F's (likely invalid)
        if (keyId.matches("^0+$") || keyId.matches("^F+$")) {
            return false;
        }

        return true;
    }

    private String bytesToHex(byte[] bytes) {
        StringBuilder result = new StringBuilder();
        for (byte b : bytes) {
            result.append(String.format("%02x", b));
        }
        return result.toString();
    }

    // Public methods for external control
    public boolean isConnected() {
        return isConnected.get() && serialPort != null && serialPort.isOpen();
    }

    public void disconnect() {
        if (serialPort != null && serialPort.isOpen()) {
            serialPort.closePort();
            isConnected.set(false);
            eventPublisher.publishEvent(new SerialConnectionEvent(this, false));
        }
    }

    public void reconnect() {
        disconnect();
        scheduler.schedule(() -> {
            reconnectAttempts.set(0);
            setupSerialPort();
        }, 1, TimeUnit.SECONDS);
    }

    public String getPortName() {
        return config.getSerialPort();
    }

    public int getBaudRate() {
        return config.getSerialBaudRate();
    }

    public int getReconnectAttempts() {
        return reconnectAttempts.get();
    }

    // Event classes
    public static class SerialConnectionEvent {
        private final Object source;
        private final boolean connected;

        public SerialConnectionEvent(Object source, boolean connected) {
            this.source = source;
            this.connected = connected;
        }

        public Object getSource() {
            return source;
        }

        public boolean isConnected() {
            return connected;
        }
    }

    public static class IButtonInsertedEvent {
        private final Object source;
        private final String keyId;

        public IButtonInsertedEvent(Object source, String keyId) {
            this.source = source;
            this.keyId = keyId;
        }

        public Object getSource() {
            return source;
        }

        public String getKeyId() {
            return keyId;
        }
    }

    public static class IButtonRemovedEvent {
        private final Object source;

        public IButtonRemovedEvent(Object source) {
            this.source = source;
        }

        public Object getSource() {
            return source;
        }
    }

}