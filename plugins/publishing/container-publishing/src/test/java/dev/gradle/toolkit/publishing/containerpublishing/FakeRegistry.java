package dev.gradle.toolkit.publishing.containerpublishing;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Accepts every push to the parts of the registry protocol that Jib uses.
 *
 * <p>Jib tries HTTPS first and falls back to HTTP only if the handshake is refused. The server of the JDK does not refuse
 * it in every Java version, but waits for the rest of the request, so this one reads the connection itself.</p>
 */
final class FakeRegistry implements AutoCloseable {
    private static final int TLS_HANDSHAKE = 0x16;

    private final ServerSocket server;
    private final List<String> requests = new CopyOnWriteArrayList<>();

    FakeRegistry() throws IOException {
        server = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
        Thread.ofVirtual().start(() -> {
            while (!server.isClosed()) {
                try {
                    Socket socket = server.accept();
                    Thread.ofVirtual().start(() -> serve(socket));
                } catch (IOException e) {
                    return;
                }
            }
        });
    }

    private void serve(Socket socket) {
        try (socket; InputStream in = new BufferedInputStream(socket.getInputStream())) {
            in.mark(1);
            if (in.read() == TLS_HANDSHAKE) {
                return;
            }
            in.reset();
            String[] request = line(in).split(" ");
            int length = 0;
            boolean chunked = false;
            for (String header = line(in); !header.isEmpty(); header = line(in)) {
                String lower = header.toLowerCase(Locale.ROOT);
                if (lower.startsWith("content-length:")) {
                    length = Integer.parseInt(lower.substring("content-length:".length()).strip());
                }
                chunked |= lower.startsWith("transfer-encoding:") && lower.contains("chunked");
            }
            if (chunked) {
                for (int size = Integer.parseInt(line(in), 16); size > 0; size = Integer.parseInt(line(in), 16)) {
                    in.readNBytes(size);
                    line(in);
                }
                line(in);
            } else {
                in.readNBytes(length);
            }
            String path = request[1].replaceFirst("\\?.*", "");
            requests.add(request[0] + " " + path);
            socket.getOutputStream().write(("HTTP/1.1 " + status(request[0], path) + " x\r\nLocation: "
                    + (path.endsWith("/uploads/") ? path + "1" : path)
                    + "\r\nContent-Length: 0\r\nConnection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        } catch (IOException ignored) {
            // The client went away. The test checks which requests arrived.
        }
    }

    private static int status(String method, String path) {
        return switch (method) {
            case "GET" -> path.equals("/v2/") ? 200 : 404;
            case "HEAD" -> 404;
            case "POST", "PATCH" -> 202;
            default -> 201;
        };
    }

    private static String line(InputStream in) throws IOException {
        StringBuilder text = new StringBuilder();
        for (int c = in.read(); c != '\n'; c = in.read()) {
            if (c < 0) {
                throw new IOException("Connection closed in the middle of a request");
            }
            if (c != '\r') {
                text.append((char) c);
            }
        }
        return text.toString();
    }

    String address() {
        return "localhost:" + server.getLocalPort();
    }

    List<String> requests() {
        return requests;
    }

    @Override
    public void close() throws IOException {
        server.close();
    }
}
