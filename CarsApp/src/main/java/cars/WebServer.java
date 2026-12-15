package cars;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.math.RoundingMode;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

/**
 * Small web server (built into the JDK, no extra libraries) that
 *   1. serves the web frontend (files from src/main/resources/web), and
 *   2. exposes a REST API on top of CarDao:
 *
 *        GET    /api/cars?q=text   -> list (optionally filtered)       SELECT
 *        POST   /api/cars          -> add a car                        INSERT
 *        PUT    /api/cars/{id}     -> change a car                     UPDATE
 *        DELETE /api/cars/{id}     -> delete a car                     DELETE
 *
 * Requests with a body use the "application/x-www-form-urlencoded" format; answers are JSON.
 * The server listens on the loopback interface only (localhost), so it is not reachable from the network.
 */
public class WebServer {

    private static final String API_PATH = "/api/cars";
    private static final String CSRF_HEADER = "X-Requested-With";
    private static final String CSRF_VALUE = "cars-ui";
    private static final int MAX_BODY_BYTES = 16 * 1024;

    private final CarDao dao = new CarDao();
    private final HttpServer server;
    private final int port;

    public WebServer(int port) throws IOException {
        this.port = port;
        // loopback only: 127.0.0.1
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), port), 0);
        server.createContext(API_PATH, this::handleApi);
        server.createContext("/", this::handleStatic);
        server.setExecutor(Executors.newFixedThreadPool(4));
    }

    public void start() {
        server.start();
    }

    public void stop() {
        server.stop(0);
    }

    // ------------------------------------------------------------------ REST API

    private void handleApi(HttpExchange ex) throws IOException {
        try {
            if (!hostAllowed(ex)) {
                sendJson(ex, 403, error("Forbidden host."));
                return;
            }

            String method = ex.getRequestMethod();
            boolean modifying = !method.equals("GET");
            if (modifying && !CSRF_VALUE.equals(ex.getRequestHeaders().getFirst(CSRF_HEADER))) {
                sendJson(ex, 403, error("Missing " + CSRF_HEADER + " header."));
                return;
            }

            // part of the path after /api/cars  ->  "" or "/12"
            String rest = ex.getRequestURI().getPath().substring(API_PATH.length());

            switch (method) {
                case "GET":
                    if (!rest.isEmpty()) {
                        sendJson(ex, 404, error("Not found."));
                        return;
                    }
                    list(ex);
                    break;
                case "POST":
                    if (!rest.isEmpty()) {
                        sendJson(ex, 404, error("Not found."));
                        return;
                    }
                    create(ex);
                    break;
                case "PUT":
                    update(ex, parseId(rest));
                    break;
                case "DELETE":
                    delete(ex, parseId(rest));
                    break;
                default:
                    ex.getResponseHeaders().set("Allow", "GET, POST, PUT, DELETE");
                    sendJson(ex, 405, error("Method not allowed."));
            }
        } catch (IllegalArgumentException e) {
            sendJson(ex, 400, error(e.getMessage()));          // invalid input
        } catch (SQLException e) {
            System.err.println("Database error: " + e.getMessage());
            sendJson(ex, 500, error("Database error: " + e.getMessage()));
        } catch (Exception e) {
            e.printStackTrace();
            sendJson(ex, 500, error("Unexpected server error."));
        } finally {
            ex.close();
        }
    }

    private void list(HttpExchange ex) throws SQLException, IOException {
        Map<String, String> query = parseForm(ex.getRequestURI().getRawQuery());
        List<Car> cars = dao.findAll(query.get("q"));

        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < cars.size(); i++) {
            if (i > 0) {
                sb.append(',');
            }
            sb.append(toJson(cars.get(i)));
        }
        sb.append(']');
        sendJson(ex, 200, sb.toString());
    }

    private void create(HttpExchange ex) throws SQLException, IOException {
        Car car = carFromForm(0, parseForm(readBody(ex)));
        dao.insert(car);
        sendJson(ex, 201, "{\"ok\":true}");
    }

    private void update(HttpExchange ex, int id) throws SQLException, IOException {
        Car car = carFromForm(id, parseForm(readBody(ex)));
        if (dao.update(car) == 0) {
            sendJson(ex, 404, error("Car #" + id + " no longer exists."));
            return;
        }
        sendJson(ex, 200, "{\"ok\":true}");
    }

    private void delete(HttpExchange ex, int id) throws SQLException, IOException {
        if (dao.delete(id) == 0) {
            sendJson(ex, 404, error("Car #" + id + " no longer exists."));
            return;
        }
        sendJson(ex, 200, "{\"ok\":true}");
    }

    private static Car carFromForm(int id, Map<String, String> f) {
        return CarValidator.parse(id, f.get("brand"), f.get("model"), f.get("year"), f.get("color"),
                f.get("fuel"), f.get("mileage"), f.get("price"));
    }

    private static int parseId(String rest) {
        if (rest.startsWith("/")) {
            try {
                return Integer.parseInt(rest.substring(1));
            } catch (NumberFormatException ignored) {
                // falls through
            }
        }
        throw new IllegalArgumentException("Invalid car id.");
    }

    // ------------------------------------------------------------------ static files

    private void handleStatic(HttpExchange ex) throws IOException {
        try {
            if (!hostAllowed(ex)) {
                sendText(ex, 403, "text/plain", "Forbidden host.".getBytes(StandardCharsets.UTF_8));
                return;
            }
            if (!ex.getRequestMethod().equals("GET")) {
                ex.getResponseHeaders().set("Allow", "GET");
                sendText(ex, 405, "text/plain", "Method not allowed.".getBytes(StandardCharsets.UTF_8));
                return;
            }

            // Only these files are served (a fixed whitelist also rules out path traversal)
            String path = ex.getRequestURI().getPath();
            String file;
            String type;
            switch (path) {
                case "/":
                case "/index.html":
                    file = "index.html";
                    type = "text/html";
                    break;
                case "/app.js":
                    file = "app.js";
                    type = "text/javascript";
                    break;
                case "/style.css":
                    file = "style.css";
                    type = "text/css";
                    break;
                default:
                    sendText(ex, 404, "text/plain", "Not found.".getBytes(StandardCharsets.UTF_8));
                    return;
            }

            try (InputStream in = WebServer.class.getResourceAsStream("/web/" + file)) {
                if (in == null) {
                    sendText(ex, 404, "text/plain", ("Missing resource: web/" + file).getBytes(StandardCharsets.UTF_8));
                    return;
                }
                ex.getResponseHeaders().set("Cache-Control", "no-cache");
                sendText(ex, 200, type, readAll(in));
            }
        } finally {
            ex.close();
        }
    }

    // ------------------------------------------------------------------ helpers

    /** Protects against DNS-rebinding: the Host header must be localhost / 127.0.0.1 on our port. */
    private boolean hostAllowed(HttpExchange ex) {
        String host = ex.getRequestHeaders().getFirst("Host");
        if (host == null) {
            return false;
        }
        return host.equalsIgnoreCase("localhost:" + port)
                || host.equals("127.0.0.1:" + port)
                || (port == 80 && (host.equalsIgnoreCase("localhost") || host.equals("127.0.0.1")));
    }

    private static String readBody(HttpExchange ex) throws IOException {
        try (InputStream in = ex.getRequestBody()) {
            byte[] data = readAll(in, MAX_BODY_BYTES + 1);
            if (data.length > MAX_BODY_BYTES) {
                throw new IllegalArgumentException("Request is too large.");
            }
            return new String(data, StandardCharsets.UTF_8);
        }
    }

    private static byte[] readAll(InputStream in) throws IOException {
        return readAll(in, Integer.MAX_VALUE);
    }

    private static byte[] readAll(InputStream in, int limit) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[4096];
        int n;
        while (out.size() < limit && (n = in.read(buf, 0, Math.min(buf.length, limit - out.size()))) > 0) {
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    /** Parses "a=1&b=two%20words" into a map (UTF-8). */
    private static Map<String, String> parseForm(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.isEmpty()) {
            return map;
        }
        for (String pair : raw.split("&")) {
            int eq = pair.indexOf('=');
            String key = eq < 0 ? pair : pair.substring(0, eq);
            String value = eq < 0 ? "" : pair.substring(eq + 1);
            map.put(decode(key), decode(value));
        }
        return map;
    }

    private static String decode(String s) {
        try {
            return URLDecoder.decode(s, "UTF-8");
        } catch (Exception e) {
            throw new IllegalArgumentException("Malformed request data.");
        }
    }

    // ---- JSON output (written by hand to avoid extra libraries) ----

    private static String toJson(Car c) {
        return "{\"id\":" + c.getId()
                + ",\"brand\":" + quote(c.getBrand())
                + ",\"model\":" + quote(c.getModel())
                + ",\"year\":" + c.getProductionYear()
                + ",\"color\":" + (c.getColor() == null ? "null" : quote(c.getColor()))
                + ",\"fuel\":" + quote(c.getFuelType())
                + ",\"mileage\":" + c.getMileageKm()
                + ",\"price\":" + c.getPrice().setScale(2, RoundingMode.HALF_UP).toPlainString()
                + "}";
    }

    private static String error(String message) {
        return "{\"error\":" + quote(message) + "}";
    }

    private static String quote(String s) {
        StringBuilder sb = new StringBuilder("\"");
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            switch (ch) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (ch < 0x20) {
                        sb.append(String.format("\\u%04x", (int) ch));
                    } else {
                        sb.append(ch);
                    }
            }
        }
        return sb.append('"').toString();
    }

    private static void sendJson(HttpExchange ex, int status, String json) throws IOException {
        sendText(ex, status, "application/json", json.getBytes(StandardCharsets.UTF_8));
    }

    private static void sendText(HttpExchange ex, int status, String contentType, byte[] body) throws IOException {
        ex.getResponseHeaders().set("Content-Type", contentType + "; charset=utf-8");
        ex.getResponseHeaders().set("X-Content-Type-Options", "nosniff");
        ex.sendResponseHeaders(status, body.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(body);
        }
    }
}
