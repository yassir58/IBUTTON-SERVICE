package com.pos.ibutton.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.validation.annotation.Validated;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Configuration
@ConfigurationProperties(prefix = "ibutton")
@Validated
public class IButtonConfiguration {

    @NotBlank
    private String serialPort = "COM2";

    @Min(1200)
    @Max(115200)
    private int serialBaudRate = 4800;

    @NotBlank
    private String removeCodeHex = "4A4A4AFA";

    @Min(1024)
    @Max(65535)
    private int websocketPort = 8085;

    @Min(1000)
    private int reconnectInterval = 5000;

    @Min(1)
    @Max(50)
    private int maxReconnectAttempts = 10;

    @Min(100)
    private int debounceTime = 500;

    @Min(4)
    private int minKeyLength = 8;

    @Min(8)
    @Max(64)
    private int maxKeyLength = 32;

    // Getters and Setters
    public String getSerialPort() {
        return serialPort;
    }

    public void setSerialPort(String serialPort) {
        this.serialPort = serialPort;
    }

    public int getSerialBaudRate() {
        return serialBaudRate;
    }

    public void setSerialBaudRate(int serialBaudRate) {
        this.serialBaudRate = serialBaudRate;
    }

    public String getRemoveCodeHex() {
        return removeCodeHex;
    }

    public void setRemoveCodeHex(String removeCodeHex) {
        this.removeCodeHex = removeCodeHex;
    }

    public int getWebsocketPort() {
        return websocketPort;
    }

    public void setWebsocketPort(int websocketPort) {
        this.websocketPort = websocketPort;
    }

    public int getReconnectInterval() {
        return reconnectInterval;
    }

    public void setReconnectInterval(int reconnectInterval) {
        this.reconnectInterval = reconnectInterval;
    }

    public int getMaxReconnectAttempts() {
        return maxReconnectAttempts;
    }

    public void setMaxReconnectAttempts(int maxReconnectAttempts) {
        this.maxReconnectAttempts = maxReconnectAttempts;
    }

    public int getDebounceTime() {
        return debounceTime;
    }

    public void setDebounceTime(int debounceTime) {
        this.debounceTime = debounceTime;
    }

    public int getMinKeyLength() {
        return minKeyLength;
    }

    public void setMinKeyLength(int minKeyLength) {
        this.minKeyLength = minKeyLength;
    }

    public int getMaxKeyLength() {
        return maxKeyLength;
    }

    public void setMaxKeyLength(int maxKeyLength) {
        this.maxKeyLength = maxKeyLength;
    }

    // Nested configuration classes
    @ConfigurationProperties(prefix = "ibutton.serial")
    public static class Serial {
        private String port;
        private int baudRate;

        public String getPort() { return port; }
        public void setPort(String port) { this.port = port; }
        public int getBaudRate() { return baudRate; }
        public void setBaudRate(int baudRate) { this.baudRate = baudRate; }
    }

    @ConfigurationProperties(prefix = "ibutton.remove.code")
    public static class RemoveCode {
        private String hex;

        public String getHex() { return hex; }
        public void setHex(String hex) { this.hex = hex; }
    }

    @ConfigurationProperties(prefix = "ibutton.websocket")
    public static class Websocket {
        private int port;

        public int getPort() { return port; }
        public void setPort(int port) { this.port = port; }
    }
}