package edu.uic.cs342.client;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;


public class ClientSession {

    private static final ClientSession INSTANCE = new ClientSession();

    public static ClientSession get() {
        return INSTANCE;
    }

    /** One thread for connect/send keeps outgoing messages in order and off the FX thread. */
    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "client-io");
        t.setDaemon(true);
        return t;
    });

    // Everything below is guarded by "this"
    private TcpClient client;
    private String playerName;
    private boolean connected;
    private Consumer<String> messageHandler;
    private Runnable disconnectHandler;
    /** Messages that arrive while no screen is registered (e.g. mid-transition). */
    private final Queue<String> pending = new ArrayDeque<>();

    private ClientSession() { } //is this needed

    public void connectAsync(String host, int port, String name,
                             Runnable onSuccess, Consumer<IOException> onError) {
        ioExecutor.execute(() -> {
            disconnect();
            resetMessageRouting();// drop any previous connection first

            TcpClient c = new TcpClient();
            c.setListener(new TcpClient.MessageListener() {
                @Override
                public void onMessageReceived(String message) {
                    dispatch(message);
                }

                @Override
                public void onDisconnected() {
                    handleDisconnect(c);
                }
            });

            try {
                c.connect(host, port);
                c.send("JOIN|" + name); // tentative protocol; the server doesn't parse this yet
            } catch (IOException e) {
                onError.accept(e);
                return;
            }

            markConnected(c, name);

            Thread listener = new Thread(() -> {
                try {
                    c.listen(); // blocks until the connection ends
                } catch (IOException ignored) {
                    // onDisconnected still fires, which is where we react
                }
            }, "client-listener");
            listener.setDaemon(true);
            listener.start();

            onSuccess.run();
        });
    }

    private synchronized void resetMessageRouting() {
        messageHandler = null;
        pending.clear();
    }

    private synchronized void markConnected(TcpClient c, String name) {
        client = c;
        playerName = name;
        connected = true;
    }

    private void handleDisconnect(TcpClient c) {
        Runnable handler;
        synchronized (this) {
            if (c != client) {
                return; // an old connection finishing; ignore
            }
            client = null;
            connected = false;
            handler = disconnectHandler;
        }
        if (handler != null) {
            handler.run();
        }
    }

    // ---- sending ----

    /** Sends on the worker thread. onError runs on that thread (also if not connected). */
    public void sendAsync(String message, Consumer<IOException> onError) {
        ioExecutor.execute(() -> {
            TcpClient c;
            synchronized (this) {
                c = client;
            }
            if (c == null) {
                onError.accept(new IOException("Not connected"));
                return;
            }
            try {
                c.send(message);
            } catch (IOException e) {
                onError.accept(e);
            }
        });
    }

    // ---- receiving: the screen currently showing registers itself ----

    /** Replaces the current receiver and delivers anything that arrived in between. */
    public synchronized void setMessageHandler(Consumer<String> handler) {
        messageHandler = handler;
        if (handler != null) {
            while (!pending.isEmpty()) {
                handler.accept(pending.poll());
            }
        }
    }

    /** Call before loading a new screen so messages get buffered until it registers. */
    public synchronized void clearMessageHandler() {
        messageHandler = null;
    }

    public synchronized void setDisconnectHandler(Runnable handler) {
        disconnectHandler = handler;
    }

    /** Handlers must be quick (hand off with Platform.runLater); they run under a lock. */
    private synchronized void dispatch(String message) {
        if (messageHandler != null) {
            messageHandler.accept(message);
        } else {
            pending.add(message);
        }
    }

    // ---- state ----

    public synchronized boolean isConnected() {
        return connected;
    }

    public synchronized String getPlayerName() {
        return playerName;
    }

    /** Closes the connection. Call from Application.stop() as well. */
    public void disconnect() {
        TcpClient c;
        synchronized (this) {
            c = client;
        }
        if (c != null) {
            try {
                c.close();
            } catch (IOException ignored) {
                // nothing useful to do
            }
        }
    }
}
