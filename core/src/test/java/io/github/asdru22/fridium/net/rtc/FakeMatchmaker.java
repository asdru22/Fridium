package io.github.asdru22.fridium.net.rtc;

import com.badlogic.gdx.utils.JsonReader;
import com.badlogic.gdx.utils.JsonValue;
import com.badlogic.gdx.utils.JsonWriter;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.Base64;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Stands in for the matchmaker ({@code matchmaker/}) on this computer, with a single room: speaks the same messages, as
 * far as the game sees them, over the little of WebSocket they need. Lists no STUN server, so tests need no internet.
 */
final class FakeMatchmaker implements AutoCloseable {
    static final String CODE = "K7M4QX";
    /**
     * Joining with one of these is refused with that HTTP status, as the real one does for other reasons.
     */
    static final Map<String, Integer> REFUSED = Map.of("AAAAAA", 429, "CCCCCC", 503, "DDDDDD", 500);

    private static final int TEXT = 1, CLOSE = 8, PING = 9, PONG = 10;

    private final ServerSocket server = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
    private final Map<String, Client> guests = new ConcurrentHashMap<>();
    private final AtomicInteger arrivals = new AtomicInteger();
    private volatile Client host;
    /**
     * Headers of the last host that came.
     */
    volatile String hostKey, hostCode;

    FakeMatchmaker() throws IOException {
        start(() -> {
            while (true) {
                var socket = server.accept();
                start(() -> serve(socket));
            }
        });
    }

    private interface Task {
        void run() throws IOException;
    }

    private static void start(Task task) {
        Thread.ofVirtual().start(() -> {
            try {
                task.run();
            } catch (IOException e) {
                // Closed.
            }
        });
    }

    Matchmaker address() {
        return new Matchmaker("http://localhost:" + server.getLocalPort() + "/");
    }

    /**
     * Cuts the host off without a word.
     */
    void loseHost() throws IOException {
        host.socket.close();
    }

    @Override
    public void close() throws IOException {
        server.close();
        if (host != null) host.socket.close();
        for (var guest : guests.values()) guest.socket.close();
    }

    private void serve(Socket socket) throws IOException {
        try (socket) {
            var in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            var path = line(in).split(" ")[1];
            var headers = new TreeMap<String, String>(String.CASE_INSENSITIVE_ORDER);
            for (String line; !(line = line(in)).isEmpty(); ) {
                var parts = line.split(":", 2);
                headers.put(parts[0], parts[1].strip());
            }
            var client = new Client(socket);
            if (path.equals("/host")) {
                hostKey = headers.get("X-Room-Key");
                hostCode = headers.get("X-Room-Code");
                client.accept(headers);
                host = client;
                client.send("{\"type\":\"room\",\"code\":\"" + CODE + "\"}");
                client.listen(in, message -> guests.get(message.getString("guest")).send(signal("", message)));
                return;
            }
            var code = path.substring("/join/".length());
            if (host == null || !code.equals(CODE)) {
                client.refuse(REFUSED.getOrDefault(code, 404));
                return;
            }
            var id = "guest-" + arrivals.incrementAndGet();
            guests.put(id, client);
            client.accept(headers);
            host.send("{\"type\":\"guest\",\"guest\":\"" + id + "\",\"iceServers\":[]}");
            client.send("{\"type\":\"welcome\",\"iceServers\":[]}");
            client.listen(in, message -> host.send(signal("\"guest\":\"" + id + "\",", message)));
            host.send("{\"type\":\"left\",\"guest\":\"" + id + "\"}");
        }
    }

    private static String signal(String from, JsonValue message) {
        return "{\"type\":\"signal\"," + from + "\"signal\":" + message.get("signal").toJson(JsonWriter.OutputType.json)
            + "}";
    }

    private static String line(DataInputStream in) throws IOException {
        var line = new StringBuilder();
        for (int c; (c = in.readUnsignedByte()) != '\n'; ) if (c != '\r') line.append((char) c);
        return line.toString();
    }

    private interface Listener {
        void message(JsonValue message);
    }

    private static final class Client {
        final Socket socket;

        Client(Socket socket) {
            this.socket = socket;
        }

        private synchronized void write(byte[]... pieces) {
            try {
                for (var piece : pieces) socket.getOutputStream().write(piece);
            } catch (IOException e) {
                // It left meanwhile.
            }
        }

        void refuse(int status) {
            write(("HTTP/1.1 " + status + " No\r\nContent-Length: 0\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        }

        void accept(Map<String, String> headers) {
            try {
                var key = headers.get("Sec-WebSocket-Key") + "258EAFA5-E914-47DA-95CA-C5AB0DC85B11";
                var answer = MessageDigest.getInstance("SHA-1").digest(key.getBytes(StandardCharsets.US_ASCII));
                write(("HTTP/1.1 101 Yes\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Accept: "
                    + Base64.getEncoder().encodeToString(answer) + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
            } catch (GeneralSecurityException e) {
                throw new IllegalStateException(e);
            }
        }

        void send(String text) {
            frame(TEXT, text.getBytes(StandardCharsets.UTF_8));
        }

        private void frame(int kind, byte[] body) {
            // The length always in two bytes, which all messages here fit in.
            var head = body.length < 126 ? new byte[]{(byte) (0x80 | kind), (byte) body.length}
                : new byte[]{(byte) (0x80 | kind), 126, (byte) (body.length >> 8), (byte) body.length};
            write(head, body);
        }

        /**
         * Hands on every message until the other end leaves.
         */
        void listen(DataInputStream in, Listener listener) throws IOException {
            var text = new StringBuilder();
            while (true) {
                int first, length;
                try {
                    first = in.readUnsignedByte();
                    length = in.readUnsignedByte() & 0x7F;
                } catch (IOException e) {
                    return;
                }
                if (length == 126) length = in.readUnsignedShort();
                var mask = in.readNBytes(4);
                var body = in.readNBytes(length);
                for (int i = 0; i < length; i++) body[i] ^= mask[i % 4];
                int kind = first & 0xF;
                if (kind == CLOSE) {
                    frame(CLOSE, body);
                    return;
                }
                if (kind == PING) frame(PONG, body);
                if (kind > TEXT) continue;
                text.append(new String(body, StandardCharsets.UTF_8));
                if ((first & 0x80) == 0) continue;
                listener.message(new JsonReader().parse(text.toString()));
                text.setLength(0);
            }
        }
    }
}
