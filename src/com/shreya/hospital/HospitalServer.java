package com.shreya.hospital;

import com.shreya.hospital.handler.AdminHandler;
import com.shreya.hospital.handler.ApiHandler;
import com.shreya.hospital.handler.StaticFileHandler;
import com.shreya.hospital.model.HospitalData;
import com.sun.net.httpserver.HttpServer;

import java.io.File;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.Executors;

/**
 * HospitalServer - Main HTTP Server for Shreya Hospital Web Platform.
 * Built using standard Java SE HTTP Server (Zero external dependencies required).
 * Easily runnable with:
 *   javac -encoding UTF-8 -d bin src/com/shreya/hospital/util/*.java src/com/shreya/hospital/model/*.java src/com/shreya/hospital/handler/*.java src/com/shreya/hospital/*.java
 *   java -cp bin com.shreya.hospital.HospitalServer 8080 web
 */
public class HospitalServer {

    public static final int DEFAULT_PORT = 8080;
    public static final String DEFAULT_WEB_DIR = "web";

    public static void main(String[] args) {
        int port = DEFAULT_PORT;
        if (args.length > 0) {
            try {
                port = Integer.parseInt(args[0]);
            } catch (NumberFormatException e) {
                System.out.println("Invalid port specified. Using default: " + DEFAULT_PORT);
            }
        } else {
            String envPort = System.getenv("PORT");
            if (envPort != null && !envPort.isEmpty()) {
                try {
                    port = Integer.parseInt(envPort);
                } catch (NumberFormatException ignored) {}
            }
        }

        String webDir = DEFAULT_WEB_DIR;
        if (args.length > 1) {
            webDir = args[1];
        }

        File webRoot = new File(webDir);
        if (!webRoot.exists()) {
            if (new File("../web").exists()) {
                webDir = "../web";
            }
        }

        String privateDir = null;
        if (args.length > 2) {
            privateDir = args[2];
        } else {
            String envPriv = System.getenv("PRIVATE_DIR");
            if (envPriv != null && !envPriv.isEmpty()) {
                privateDir = envPriv;
            }
        }

        // Configure HospitalData paths BEFORE initializing handlers
        HospitalData data = HospitalData.getInstance();
        data.configure(webDir, privateDir);

        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);

            // Public REST API Handlers
            ApiHandler apiHandler = new ApiHandler();
            server.createContext("/api/hospital", apiHandler);
            server.createContext("/api/doctors", apiHandler);
            server.createContext("/api/specialties", apiHandler);
            server.createContext("/api/facilities", apiHandler);
            server.createContext("/api/panels", apiHandler);
            server.createContext("/api/appointments", apiHandler);
            server.createContext("/api/contact", apiHandler);
            server.createContext("/api/stats", apiHandler);

            // Private Staff Admin Portal API (password & token protected)
            AdminHandler adminHandler = new AdminHandler();
            server.createContext("/admin/api", adminHandler);

            // Static Web Assets & Admin HTML/CSS/JS Handler
            StaticFileHandler staticHandler = new StaticFileHandler(webDir);
            server.createContext("/", staticHandler);

            // Thread pool executor for concurrent requests
            server.setExecutor(Executors.newFixedThreadPool(30));
            server.start();

            printBanner(port, data);

            final HttpServer s = server;
            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                System.out.println("\nStopping Shreya Hospital Server...");
                s.stop(1);
                System.out.println("Server stopped.");
            }));

        } catch (IOException e) {
            System.err.println("Fatal: Could not start hospital server on port " + port);
            e.printStackTrace();
        }
    }

    private static void printBanner(int port, HospitalData data) {
        System.out.println("==================================================================");
        System.out.println("   SHREYA HOSPITAL - MODERN HEALTHCARE WEB PLATFORM (JAVA)       ");
        System.out.println("   NABH Accredited | CGHS Empanelled Multi-Speciality Hospital    ");
        System.out.println("   Address: Plot No. 837, Shalimar Garden Ext-I, Ghaziabad, UP    ");
        System.out.println("==================================================================");
        System.out.println(" Server successfully running at: http://localhost:" + port + "/");
        System.out.println(" Serving web resources from:    " + data.getWebDir());
        System.out.println(" Reading JSON data from:        " + data.getDataDir());
        System.out.println(" Storing private logs in:       " + data.getPrivateDir());
        System.out.println(" Staff Admin Portal:            http://localhost:" + port + "/admin/login.html");
        System.out.println(" Staff Admin Dashboard:         http://localhost:" + port + "/admin/dashboard.html");
        System.out.println(" API Endpoints available at:    http://localhost:" + port + "/api/doctors");
        System.out.println(" Press Ctrl+C in terminal to stop the server.");
        System.out.println("==================================================================");
    }
}
