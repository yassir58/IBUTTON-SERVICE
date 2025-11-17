package com.pos.ibutton.controller;

import com.pos.ibutton.service.IButtonService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/ibutton")
@CrossOrigin(origins = "*") // Configure as needed for security
public class IButtonController {

    private final IButtonService iButtonService;

    public IButtonController(IButtonService iButtonService) {
        this.iButtonService = iButtonService;
    }

    /**
     * Get current status of the iButton service
     */
    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getStatus() {
        return ResponseEntity.ok(iButtonService.getStatus());
    }

    /**
     * Get service configuration
     */
    @GetMapping("/config")
    public ResponseEntity<Map<String, Object>> getConfiguration() {
        return ResponseEntity.ok(iButtonService.getConfiguration());
    }

    /**
     * Manually disconnect from serial port
     */
    @PostMapping("/disconnect")
    public ResponseEntity<Map<String, Object>> disconnect() {
        iButtonService.disconnect();
        return ResponseEntity.ok(Map.of(
                "message", "Disconnect command sent",
                "status", "success"
        ));
    }

    /**
     * Manually reconnect to serial port
     */
    @PostMapping("/reconnect")
    public ResponseEntity<Map<String, Object>> reconnect() {
        iButtonService.reconnect();
        return ResponseEntity.ok(Map.of(
                "message", "Reconnect command sent",
                "status", "success"
        ));
    }

    /**
     * Reset service statistics
     */
    @PostMapping("/reset-stats")
    public ResponseEntity<Map<String, Object>> resetStatistics() {
        iButtonService.resetStatistics();
        return ResponseEntity.ok(Map.of(
                "message", "Statistics reset successfully",
                "status", "success"
        ));
    }

    /**
     * Get last inserted key ID
     */
    @GetMapping("/last-key")
    public ResponseEntity<Map<String, Object>> getLastKey() {
        return ResponseEntity.ok(Map.of(
                "lastKeyId", iButtonService.getLastKeyId(),
                "connected", iButtonService.isConnected()
        ));
    }

    /**
     * Health check endpoint
     */
    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> healthCheck() {
        boolean healthy = iButtonService.isConnected();
        return ResponseEntity.ok(Map.of(
                "status", healthy ? "UP" : "DOWN",
                "healthy", healthy,
                "service", "iButton Authentication Agent",
                "version", "1.0.0"
        ));
    }
}