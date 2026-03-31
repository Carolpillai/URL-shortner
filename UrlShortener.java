import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class UrlShortener {

    // Using ConcurrentHashMap for thread safety since HttpServer handles requests concurrently
    private static final Map<String, String> urlMap = new ConcurrentHashMap<>();
    private static int port;

    public static void main(String[] args) throws IOException {
        // Read Port from Environment Variable (Render/Railway standard) or default to 8080
        String envPort = System.getenv("PORT");
        port = (envPort != null) ? Integer.parseInt(envPort) : 8080;

        // Start server
        HttpServer server = HttpServer.create(new InetSocketAddress(port), 0);
        
        server.createContext("/", new ShortenerHandler());
        server.setExecutor(null); 
        server.start();
        
        System.out.println("URL Shortener Server started successfully on port " + port);
    }

    static class ShortenerHandler implements HttpHandler {
        private static final Pattern URL_JSON_PATTERN = Pattern.compile("\"url\"\\s*:\\s*\"([^\"]+)\"");

        private static final String HTML_PAGE = 
            "<!DOCTYPE html>" +
            "<html>" +
            "<head>" +
            "    <title>Java URL Shortener</title>" +
            "    <style>" +
            "        body { font-family: 'Segoe UI', system-ui, sans-serif; display: flex; justify-content: center; align-items: center; height: 100vh; " +
            "               background: url('/background.jpg') no-repeat center center fixed; background-size: cover; margin: 0; }" +
            "        .card { background: rgba(255, 255, 255, 0.9); backdrop-filter: blur(5px); padding: 2rem; border-radius: 12px; " +
            "               box-shadow: 0 10px 25px rgba(0,0,0,0.2); width: 100%; max-width: 400px; text-align: center; }" +
            "        h1 { margin-top: 0; color: #1a73e8; font-size: 1.8rem; }" +
            "        input { width: 100%; padding: 12px; border: 1px solid #ccc; border-radius: 6px; box-sizing: border-box; margin-bottom: 1rem; font-size: 1rem; }" +
            "        button { width: 100%; padding: 12px; background: #1a73e8; color: white; border: none; border-radius: 6px; cursor: pointer; font-weight: bold; font-size: 1rem; border: none; transition: background 0.2s; }" +
            "        button:hover { background: #1557b0; }" +
            "        #result { margin-top: 1.5rem; padding: 1rem; border-radius: 6px; background: #e8f0fe; display: none; word-break: break-all; box-shadow: inset 0 0 5px rgba(0,0,0,0.1); }" +
            "        a { color: #1a73e8; font-weight: bold; text-decoration: none; }" +
            "        a:hover { text-decoration: underline; }" +
            "    </style>" +
            "</head>" +
            "<body>" +
            "    <div class='card'>" +
            "        <h1>URL Shortener</h1>" +
            "        <input type='text' id='urlInput' placeholder='Paste your long URL here...'>" +
            "        <button onclick='shorten()'>Shorten URL</button>" +
            "        <div id='result'>Short URL: <a id='shortLink' href='' target='_blank'></a></div>" +
            "    </div>" +
            "    <script>" +
            "        async function shorten() {" +
            "            const url = document.getElementById('urlInput').value.trim();" +
            "            if (!url) return;" +
            "            try {" +
            "                const response = await fetch('/shorten', {" +
            "                    method: 'POST'," +
            "                    headers: { 'Content-Type': 'application/json' }," +
            "                    body: JSON.stringify({ url: url })" +
            "                });" +
            "                const data = await response.json();" +
            "                document.getElementById('result').style.display = 'block';" +
            "                document.getElementById('shortLink').href = data.shortUrl;" +
            "                document.getElementById('shortLink').innerText = data.shortUrl;" +
            "            } catch (err) { alert('Error shortening URL'); }" +
            "        }" +
            "    </script>" +
            "</body>" +
            "</html>";

        @Override
        public void handle(HttpExchange exchange) throws IOException {
            String method = exchange.getRequestMethod();
            String path = exchange.getRequestURI().getPath();

            try {
                if ("GET".equalsIgnoreCase(method) && "/".equals(path)) {
                    exchange.getResponseHeaders().set("Content-Type", "text/html");
                    sendResponse(exchange, 200, HTML_PAGE);
                } else if ("GET".equalsIgnoreCase(method) && "/background.jpg".equals(path)) {
                    handleFileRequest(exchange, "background.jpg", "image/jpeg");
                } else if ("POST".equalsIgnoreCase(method) && "/shorten".equals(path)) {
                    handleShorten(exchange);
                } else if ("GET".equalsIgnoreCase(method) && path.length() > 1) {
                    String shortCode = path.substring(1);
                    handleRedirect(exchange, shortCode);
                } else {
                    sendResponse(exchange, 404, "Not Found");
                }
            } catch (Exception e) {
                e.printStackTrace();
                sendResponse(exchange, 500, "Internal Server Error");
            }
        }

        private void handleFileRequest(HttpExchange exchange, String fileName, String contentType) throws IOException {
            java.io.File file = new java.io.File(fileName);
            if (file.exists()) {
                exchange.getResponseHeaders().set("Content-Type", contentType);
                exchange.sendResponseHeaders(200, file.length());
                try (OutputStream os = exchange.getResponseBody();
                     java.io.FileInputStream fs = new java.io.FileInputStream(file)) {
                    fs.transferTo(os);
                }
            } else {
                sendResponse(exchange, 404, "File Not Found");
            }
        }

        private static final String ALPHANUMERIC_CHARS = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789";
        private static final int CODE_LENGTH = 6;

        private void handleShorten(HttpExchange exchange) throws IOException {
            InputStream is = exchange.getRequestBody();
            String body = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            
            Matcher matcher = URL_JSON_PATTERN.matcher(body);
            if (matcher.find()) {
                String originalUrl = matcher.group(1);
                String shortCode = generateShortCode();
                
                // Store the mapping
                urlMap.put(shortCode, originalUrl);
                
                // Get the host from the request headers to build the return URL
                String host = exchange.getRequestHeaders().getFirst("Host");
                String shortUrl = "http://" + host + "/" + shortCode;
                
                String responseJson = String.format("{\"shortUrl\": \"%s\"}", shortUrl);
                
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                sendResponse(exchange, 200, responseJson);
            } else {
                exchange.getResponseHeaders().set("Content-Type", "text/plain");
                sendResponse(exchange, 400, "Bad Request: JSON body must contain a 'url' field");
            }
        }

        private void handleRedirect(HttpExchange exchange, String shortCode) throws IOException {
            String originalUrl = urlMap.get(shortCode);
            
            if (originalUrl != null) {
                // 301 Redirect
                exchange.getResponseHeaders().set("Location", originalUrl);
                exchange.sendResponseHeaders(301, -1); // -1 means no response body
                exchange.close();
            } else {
                sendResponse(exchange, 404, "Short URL not found");
            }
        }

        private void sendResponse(HttpExchange exchange, int statusCode, String response) throws IOException {
            byte[] responseBytes = response.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(statusCode, responseBytes.length);
            
            OutputStream os = exchange.getResponseBody();
            os.write(responseBytes);
            os.close();
        }

        private String generateShortCode() {
            StringBuilder sb = new StringBuilder(CODE_LENGTH);
            for (int i = 0; i < CODE_LENGTH; i++) {
                int randomIndex = ThreadLocalRandom.current().nextInt(ALPHANUMERIC_CHARS.length());
                sb.append(ALPHANUMERIC_CHARS.charAt(randomIndex));
            }
            return sb.toString();
        }
    }
}
