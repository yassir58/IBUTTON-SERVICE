package com.pos.ibutton;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableConfigurationProperties
@EnableAsync
public class IButtonApplication {

	public static void main(String[] args) {
		// Set system properties for better Windows compatibility
		System.setProperty("java.awt.headless", "false");

		// Print startup banner
		printStartupBanner();

		try {
			SpringApplication app = new SpringApplication(IButtonApplication.class);

			// Configure application properties
			app.setAdditionalProfiles("windows");

			// Start the application
			app.run(args);

		} catch (Exception e) {
			System.err.println("❌ Failed to start iButton Authentication Service: " + e.getMessage());
			e.printStackTrace();
			System.exit(1);
		}
	}

	private static void printStartupBanner() {
		System.out.println();
		System.out.println("╔══════════════════════════════════════════════════════╗");
		System.out.println("║              iButton Authentication Agent            ║");
		System.out.println("║                  for POS Cloud Application           ║");
		System.out.println("║                                                      ║");
		System.out.println("║  🔑 Serial Communication  📡 WebSocket Support      ║");
		System.out.println("║  ⌨️ Key Simulation        🔄 Auto-Reconnection       ║");
		System.out.println("║  📊 Real-time Monitoring  🛠️ REST API               ║");
		System.out.println("║                                                      ║");
		System.out.println("║  Version: 1.0.0           Java Spring Boot         ║");
		System.out.println("╚══════════════════════════════════════════════════════╝");
		System.out.println();
	}
}