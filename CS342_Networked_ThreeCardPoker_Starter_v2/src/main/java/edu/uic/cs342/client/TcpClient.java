package edu.uic.cs342.client;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicBoolean;


public class TcpClient {

    public interface MessageListener {
        void onMessageReceived(String message);
        void onDisconnected();
    }

    private static final int CONNECT_TIMEOUT_MS = 5000;

    private volatile MessageListener listener;
    private volatile Socket socket;
    private volatile BufferedReader in;
    private volatile PrintWriter out;
    private volatile boolean closed = false;
    private final AtomicBoolean disconnectNotified = new AtomicBoolean(false);

    public void setListener(MessageListener listener) {
        this.listener = listener;
    }


    public synchronized void connect(String host, int port) throws IOException {
        if (socket != null && !socket.isClosed()) {
            throw new IOException("Already connected");
        }

        Socket s = new Socket();
        try {
            s.connect(new InetSocketAddress(host, port), CONNECT_TIMEOUT_MS);
            in = new BufferedReader(new InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8));
            out = new PrintWriter(s.getOutputStream(), true, StandardCharsets.UTF_8);
        } catch (IOException e) {
            try {
                s.close();
            } catch (IOException ignored) {
                // already failed; report the original error
            }
            throw e;
        }

        socket = s;
        closed = false;
        disconnectNotified.set(false);
    }

    public void send(String message) throws IOException {
        PrintWriter writer = out;
        if (writer == null || closed) {
            throw new IOException("Not connected");
        }
        writer.println(message); // PrintWriter is internally synchronized
        if (writer.checkError()) {
            throw new IOException("Failed to send message");
        }
    }

    public void listen() throws IOException {
        BufferedReader reader = in;
        if (reader == null) {
            throw new IOException("Not connected");
        }

        try {
            String line;
            while (!closed && (line = reader.readLine()) != null) {
                MessageListener l = listener;
                if (l != null) {
                    l.onMessageReceived(line);
                }
            }
        } catch (IOException e) {
            if (!closed) {
                throw e;
            }
        } finally {
            closeQuietly();
            notifyDisconnected();
        }
    }

    public void close() throws IOException {
        // TODO: Close streams and socket.
        closed = true;
        Socket s = socket;
        if (s != null) {
            s.close();
        }
    }

    public boolean isConnected() {
        Socket s = socket;
        return s != null && s.isConnected() && !s.isClosed() && !closed;
    }

    private void closeQuietly() {
        try {
            close();
        } catch (IOException ignored) {
            // nothing useful to do
        }
    }

    private void notifyDisconnected() {
        if (disconnectNotified.compareAndSet(false, true)) {
            MessageListener l = listener;
            if (l != null) {
                l.onDisconnected();
            }
        }
    }
}
