import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpExchange;
import java.io.*;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.*;
import java.util.HashMap;
import java.util.Map;

public class LoginServer {

    private static final String DB_URL = "jdbc:sqlite:users.db";

    public static void main(String[] args) throws Exception {
        // Load SQLite JDBC driver
        Class.forName("org.sqlite.JDBC");
        
        // Initialize database
        initializeDatabase();

        // Create HTTP server on port 8080
        HttpServer server = HttpServer.create(new InetSocketAddress(8080), 0);
        server.createContext("/login", new LoginHandler());
        server.setExecutor(null);
        
        System.out.println("===========================================");
        System.out.println("  SQL Injection Test Server");
        System.out.println("  Running on http://localhost:8080");
        System.out.println("===========================================");
        System.out.println("\nTest users in database:");
        System.out.println("  - admin / admin123");
        System.out.println("  - user / password");
        System.out.println("\nSQL Injection examples to try:");
        System.out.println("  - Username: ' OR '1'='1");
        System.out.println("  - Username: admin'--");
        System.out.println("  - Username: ' OR 1=1--");
        System.out.println("\nServer started! Open index.html in browser.\n");
        
        server.start();
    }

    private static void initializeDatabase() throws SQLException {
        try (Connection conn = DriverManager.getConnection(DB_URL);
             Statement stmt = conn.createStatement()) {
            
            // Create users table
            stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                        "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                        "username TEXT NOT NULL," +
                        "password TEXT NOT NULL)");
            
            // Clear and insert test users
            stmt.execute("DELETE FROM users");
            stmt.execute("INSERT INTO users (username, password) VALUES ('admin', 'admin123')");
            stmt.execute("INSERT INTO users (username, password) VALUES ('user', 'password')");
            
            System.out.println("Database initialized with test users.");
        }
    }

    static class LoginHandler implements HttpHandler {
        @Override
        public void handle(HttpExchange exchange) throws IOException {
            // Add CORS headers
            exchange.getResponseHeaders().add("Access-Control-Allow-Origin", "*");
            exchange.getResponseHeaders().add("Access-Control-Allow-Methods", "POST, OPTIONS");
            exchange.getResponseHeaders().add("Access-Control-Allow-Headers", "Content-Type");

            if ("OPTIONS".equals(exchange.getRequestMethod())) {
                exchange.sendResponseHeaders(200, -1);
                return;
            }

            if ("POST".equals(exchange.getRequestMethod())) {
                // Read request body
                InputStreamReader isr = new InputStreamReader(exchange.getRequestBody(), StandardCharsets.UTF_8);
                BufferedReader br = new BufferedReader(isr);
                String body = br.readLine();
                
                // Parse form data
                Map<String, String> params = parseFormData(body);
                String username = params.getOrDefault("username", "");
                String password = params.getOrDefault("password", "");

                System.out.println("\n--- Login Attempt ---");
                System.out.println("Username: " + username);
                System.out.println("Password: " + password);

                // VULNERABLE SQL QUERY - DO NOT USE IN PRODUCTION!
                // This intentionally uses string concatenation instead of prepared statements
                String sql = "SELECT * FROM users WHERE username = '" + username + 
                            "' AND password = '" + password + "'";
                
                System.out.println("SQL Query: " + sql);

                String response;
                int statusCode;

                try (Connection conn = DriverManager.getConnection(DB_URL);
                     Statement stmt = conn.createStatement();
                     ResultSet rs = stmt.executeQuery(sql)) {
                    
                    if (rs.next()) {
                        response = "✅ Login successful! Welcome, " + rs.getString("username") + "!";
                        statusCode = 200;
                        System.out.println("Result: LOGIN SUCCESS");
                    } else {
                        response = "❌ Invalid username or password";
                        statusCode = 401;
                        System.out.println("Result: LOGIN FAILED");
                    }
                } catch (SQLException e) {
                    response = "⚠️ Database error: " + e.getMessage();
                    statusCode = 500;
                    System.out.println("Result: SQL ERROR - " + e.getMessage());
                }

                // Send response
                exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=UTF-8");
                byte[] responseBytes = response.getBytes(StandardCharsets.UTF_8);
                exchange.sendResponseHeaders(statusCode, responseBytes.length);
                OutputStream os = exchange.getResponseBody();
                os.write(responseBytes);
                os.close();
            }
        }

        private Map<String, String> parseFormData(String body) {
            Map<String, String> params = new HashMap<>();
            if (body == null || body.isEmpty()) return params;
            
            String[] pairs = body.split("&");
            for (String pair : pairs) {
                String[] keyValue = pair.split("=", 2);
                if (keyValue.length == 2) {
                    try {
                        String key = URLDecoder.decode(keyValue[0], StandardCharsets.UTF_8.name());
                        String value = URLDecoder.decode(keyValue[1], StandardCharsets.UTF_8.name());
                        params.put(key, value);
                    } catch (UnsupportedEncodingException e) {
                        e.printStackTrace();
                    }
                }
            }
            return params;
        }
    }
}
