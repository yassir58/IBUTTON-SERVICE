# IBUTTON-SERVICE

# iButton Authentication Service

A Java Spring Boot service that provides iButton authentication capabilities for POS Cloud applications on Windows machines. This service replaces the Node.js implementation with a robust, enterprise-ready Spring Boot application.

## Features

🔑 **Serial Communication**: Connects to iButton readers via serial port
📡 **WebSocket Support**: Real-time communication with web clients
⌨️ **Key Simulation**: Simulates keyboard input for authentication
🔄 **Auto-Reconnection**: Automatic recovery from connection failures
📊 **Real-time Monitoring**: Live status and statistics tracking
🛠️ **REST API**: Complete HTTP API for service management
🪟 **Windows Optimized**: Designed specifically for Windows environments

## Prerequisites

- **Java 17** or higher
- **Maven 3.6+** for building
- **Windows 10/11** (tested platforms)
- **Serial Port** access (COM port)
- **iButton reader** device

## Quick Start

### 1. Build the Application

```bash
# Clone the repository (or extract files)
cd ibutton-auth-service

# Build with Maven
mvn clean package

# This creates: target/ibutton-auth-service-1.0.0.jar
```

### 2. Configure the Service

Edit `src/main/resources/application.properties`:

```properties
# Serial Port Configuration
ibutton.serial.port=COM2
ibutton.serial.baud-rate=4800

# WebSocket Configuration  
ibutton.websocket.port=8085

# iButton Settings
ibutton.remove.code.hex=4A4A4AFA
ibutton.min.key.length=8
ibutton.max.key.length=32
ibutton.debounce.time=500

# Reconnection Settings
ibutton.reconnect.interval=5000
ibutton.max.reconnect.attempts=10
```

### 3. Run the Service

**Option A: Use the batch script (Recommended)**
```batch
# Double-click or run from command line
start-ibutton-service.bat
```

**Option B: Run with Java directly**
```bash
java -jar target/ibutton-auth-service-1.0.0.jar
```

**Option C: Run with Maven**
```bash
mvn spring-boot:run
```

## Service Architecture

### Core Components

- **`IButtonService`**: Main orchestrator service
- **`SerialPortService`**: Handles serial communication
- **`KeySimulatorService`**: Manages keyboard simulation
- **`IButtonWebSocketHandler`**: WebSocket communication
- **`IButtonController`**: REST API endpoints

### Communication Flow

1. **iButton Insertion** → Serial Data → Key Extraction → Key Simulation + WebSocket Broadcast
2. **iButton Removal** → Remove Code Detection → "remove" Command + WebSocket Notification
3. **Connection Issues** → Auto-reconnection with exponential backoff

## API Reference

### REST Endpoints

**Base URL**: `http://localhost:8080/api/ibutton`

| Endpoint | Method | Description |
|----------|---------|-------------|
| `/status` | GET | Get service status and statistics |
| `/config` | GET | Get current configuration |
| `/health` | GET | Health check endpoint |
| `/last-key` | GET | Get last inserted key ID |
| `/disconnect` | POST | Manually disconnect serial port |
| `/reconnect` | POST | Manually reconnect serial port |
| `/reset-stats` | POST | Reset service statistics |

### WebSocket Connection

**URL**: `ws://localhost:8085/ibutton`

**Event Types**:
```json
{
  "event": "insert",
  "key": "12345678",
  "status": "success",
  "key_length": 8,
  "timestamp": "2025-01-15T10:30:00",
  "agent_version": "1.0.0"
}

{
  "event": "remove", 
  "status": "success",
  "timestamp": "2025-01-15T10:31:00",
  "agent_version": "1.0.0"
}

{
  "event": "status",
  "connected": true,
  "timestamp": "2025-01-15T10:32:00"
}
```

## Configuration Options

### Environment Variables

You can override configuration using environment variables:

```batch
set IBUTTON_SERIAL_PORT=COM3
set IBUTTON_SERIAL_BAUD_RATE=9600
set IBUTTON_WEBSOCKET_PORT=8086
java -jar target/ibutton-auth-service-1.0.0.jar
```

### Application Properties

All settings can be configured in `application.properties`:

```properties
# Server Configuration
server.port=8080

# iButton Configuration  
ibutton.serial.port=COM2
ibutton.serial.baud-rate=4800
ibutton.remove.code.hex=4A4A4AFA
ibutton.websocket.port=8085
ibutton.reconnect.interval=5000
ibutton.max.reconnect.attempts=10
ibutton.debounce.time=500
ibutton.min.key.length=8  
ibutton.max.key.length=32

# Logging
logging.level.com.pos=INFO
```

## Key Processing Logic

### iButton ID Extraction
1. **ASCII Processing**: Remove non-hexadecimal characters
2. **Hex Fallback**: Extract from raw hex data if ASCII fails
3. **Validation**: Check length, format, and content validity
4. **Debouncing**: Prevent duplicate reads within debounce period

### Key Simulation
- Extracts first 8 characters of key ID
- Converts to lowercase
- Appends period character (matching Node.js behavior)
- Simulates typing using Java Robot API

## Troubleshooting

### Common Issues

**Serial Port Not Found**
```
❌ Serial port COM2 not found
```
- Check if device is connected
- Verify correct COM port in configuration
- Ensure no other applications are using the port

**Permission Denied**
```
❌ Failed to open serial port: Access denied
```
- Run as Administrator
- Check Windows Device Manager
- Install correct drivers for iButton reader

**Key Simulation Not Working**
- Ensure Java has permission to control input
- Check if application has focus
- Verify `java.awt.headless=false` system property

### Debug Mode

Enable debug logging:
```properties
logging.level.com.pos.ibutton=DEBUG
logging.level.com.fazecast.jSerialComm=DEBUG
```

### Health Checks

Monitor service health:
```bash
# Check if service is running
curl http://localhost:8080/api/ibutton/health

# Get detailed status  
curl http://localhost:8080/api/ibutton/status
```

## Development

### Project Structure
```
src/main/java/com/pos/ibutton/
├── IButtonApplication.java          # Main application
├── config/
│   ├── IButtonConfiguration.java    # Configuration properties
│   └── WebSocketConfig.java         # WebSocket configuration
├── controller/
│   └── IButtonController.java       # REST API
├── service/
│   ├── IButtonService.java          # Main orchestrator
│   ├── SerialPortService.java       # Serial communication
│   └── KeySimulatorService.java     # Key simulation
└── websocket/
    └── IButtonWebSocketHandler.java # WebSocket handler
```

### Building from Source

```bash
# Full build with tests
mvn clean package

# Skip tests
mvn clean package -DskipTests

# Generate documentation
mvn javadoc:javadoc
```

### Adding Dependencies

Update `pom.xml` to add new dependencies:
```xml
<dependency>
    <groupId>com.example</groupId>
    <artifactId>example-lib</artifactId>
    <version>1.0.0</version>
</dependency>
```

## Migration from Node.js

### Key Differences

| Aspect | Node.js | Java Spring Boot |
|--------|---------|------------------|
| **Runtime** | Node.js + npm | Java 17 + Maven |
| **Serial Library** | serialport | jSerialComm |
| **Key Simulation** | node-key-sender | Java Robot API |
| **WebSocket** | ws | Spring WebSocket |
| **Configuration** | Environment variables | application.properties |
| **Deployment** | PM2/Windows Service | JAR file + Batch script |

### Behavioral Compatibility
- ✅ Same serial communication protocol
- ✅ Same WebSocket message format  
- ✅ Same key processing logic
- ✅ Same debouncing behavior
- ✅ Same reconnection strategy

## Production Deployment

### Windows Service Installation

Use tools like **NSSM** or **WinSW** to install as Windows service:

```batch
# Using NSSM (Non-Sucking Service Manager)
nssm install "iButton Auth Service" "C:\Program Files\Java\jdk-17\bin\java.exe"
nssm set "iButton Auth Service" Arguments "-jar C:\path\to\ibutton-auth-service-1.0.0.jar"
nssm set "iButton Auth Service" Start SERVICE_AUTO_START
nssm start "iButton Auth Service"
```

### Monitoring

- **Health Check**: `GET /api/ibutton/health`
- **Metrics**: `GET /api/ibutton/status`
- **Logs**: Check application logs for errors and events

### Performance Considerations

- **Memory**: Default 256MB-512MB heap size
- **CPU**: Minimal usage (<5% on modern systems)
- **Network**: WebSocket connections are lightweight
- **Serial**: Async processing prevents blocking

## Security Considerations

### Best Practices

1. **Network Security**
   - Configure WebSocket CORS properly
   - Use SSL/TLS for production WebSocket connections
   - Restrict REST API access with Spring Security

2. **Serial Port Access**
   - Run with minimum required privileges
   - Validate all serial input data
   - Implement timeout mechanisms

3. **Key Data**
   - Keys are never persisted to disk
   - In-memory storage only
   - Proper logging levels to avoid exposing sensitive data

### Secure Configuration

```properties
# Restrict WebSocket origins
spring.websocket.allowed-origins=https://yourdomain.com

# Enable HTTPS
server.ssl.enabled=true
server.ssl.key-store=classpath:keystore.p12
server.ssl.key-store-password=your-password
```

## Testing

### Manual Testing

```bash
# Test REST API
curl http://localhost:8080/api/ibutton/status

# Test WebSocket (using wscat)
npm install -g wscat
wscat -c ws://localhost:8085/ibutton

# Test health endpoint
curl http://localhost:8080/api/ibutton/health
```

### Unit Tests

```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=IButtonServiceTest

# Generate test coverage report
mvn jacoco:report
```

## Logging

### Log Levels

- **INFO**: Normal operation events (connections, insertions, removals)
- **DEBUG**: Detailed processing information
- **WARN**: Non-critical issues
- **ERROR**: Critical failures

### Log Configuration

```properties
# Console logging pattern
logging.pattern.console=%d{HH:mm:ss.SSS} [%thread] %-5level %logger{36} - %msg%n

# File logging (optional)
logging.file.name=logs/ibutton-service.log
logging.file.max-size=10MB
logging.file.max-history=30

# Component-specific levels
logging.level.com.pos.ibutton=INFO
logging.level.com.pos.ibutton.service=DEBUG
logging.level.com.fazecast.jSerialComm=WARN
```

## FAQ

**Q: Can I use a different COM port?**
A: Yes, change `ibutton.serial.port=COM3` in `application.properties`

**Q: How do I change the baud rate?**
A: Modify `ibutton.serial.baud-rate=9600` in configuration

**Q: Can multiple clients connect via WebSocket?**
A: Yes, the service supports multiple concurrent WebSocket connections

**Q: What happens if the serial connection is lost?**
A: The service automatically attempts to reconnect with exponential backoff

**Q: How do I run this as a Windows service?**
A: Use NSSM or WinSW as described in the Production Deployment section

**Q: Is this compatible with the original Node.js version?**
A: Yes, it maintains full protocol compatibility including message formats

**Q: Can I disable key simulation?**
A: Currently no, but you can modify `KeySimulatorService` to add a configuration flag

**Q: How do I update the remove code?**
A: Change `ibutton.remove.code.hex=4A4A4AFA` in `application.properties`

## Support & Contribution

### Getting Help

- Check logs for error messages
- Review this README thoroughly
- Test with debug logging enabled
- Verify hardware connections

### Contributing

Contributions are welcome! Areas for improvement:

- Additional authentication methods
- Enhanced error handling
- Performance optimizations
- Additional REST API endpoints
- Integration tests
- Docker support
- Linux/Mac compatibility

## License

This project is provided as-is for use in POS Cloud applications.

## Version History

### Version 1.0.0 (Current)
- Initial Java Spring Boot implementation
- Serial port communication
- WebSocket support
- Key simulation
- REST API
- Auto-reconnection
- Windows optimization

## Comparison with Node.js Version

### Advantages of Java Version

✅ **Better Type Safety**: Compile-time type checking
✅ **Enterprise Ready**: Spring Boot ecosystem
✅ **Better Resource Management**: JVM memory management
✅ **More Robust**: Better error handling and recovery
✅ **Monitoring**: Built-in health checks and metrics
✅ **Easier Deployment**: Single JAR file
✅ **Better Threading**: Advanced concurrency support

### Migration Checklist

- [ ] Build the Java application
- [ ] Copy configuration values from Node.js `.env`
- [ ] Update `application.properties`
- [ ] Test serial port connectivity
- [ ] Verify WebSocket communication
- [ ] Test key simulation
- [ ] Monitor logs during operation
- [ ] Set up as Windows service (optional)
- [ ] Update client applications (WebSocket URL remains same)

## Additional Resources

- [Spring Boot Documentation](https://spring.io/projects/spring-boot)
- [jSerialComm Library](https://github.com/Fazecast/jSerialComm)
- [Java Robot API](https://docs.oracle.com/javase/8/docs/api/java/awt/Robot.html)
- [Spring WebSocket Guide](https://spring.io/guides/gs/messaging-stomp-websocket/)

---

**Note**: This service is designed specifically for Windows environments. For Linux/Mac support, modifications to the key simulation component may be required.
