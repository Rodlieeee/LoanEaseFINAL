package com.loanease.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class DemoApplication {
    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
        System.out.println("\n" + "=".repeat(50));
        System.out.println("   🚀 LOANEASE APPLICATION STARTED");
        System.out.println("=".repeat(50));
        System.out.println("🌐 Local:     http://localhost:8080");
        System.out.println("🔑 Login:     http://localhost:8080/login");
        System.out.println("📝 Register:  http://localhost:8080/register");
        System.out.println("📊 Dashboard: http://localhost:8080/dashboard");
        System.out.println("👑 Admin:     http://localhost:8080/admin");
        System.out.println("=".repeat(50));
        System.out.println("Default Users:");
        System.out.println("  👨‍💼 Admin: username='admin', password='password123'");
        System.out.println("  👤 User:  username='john_doe', password='password123'");
        System.out.println("=".repeat(50) + "\n");
    }
}