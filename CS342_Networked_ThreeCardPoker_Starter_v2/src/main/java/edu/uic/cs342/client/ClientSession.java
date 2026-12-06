package edu.uic.cs342.client;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Queue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;


public class ClientSession {

    private static ClientSession instance = new ClientSession();

    public static ClientSession get() {
        return instance;
    }

    public static void setInstance(ClientSession session) {
        instance = session;
    }

    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "client-io");
        t.setDaemon(true);
        return t;
    });

    private TcpClient client;
    private String playerName;
    private boolean connected;
    private Consumer<String> messageHandler;
    private Runnable disconnectHandler;
    private final Queue<String> pending = new ArrayDeque<>();

    protected ClientSession() { } //is this needed

    public void connectAsync(String host, int port, String name,
                             Runnable onSuccess, Consumer<IOException> onError) {
        ioExecutor.execute(() -> {
            disconnect();
            resetMessageRouting();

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
                c.send("JOIN|" + name);
            } catch (IOException e) {
                onError.accept(e);
                return;
            }

            markConnected(c, name);

            Thread listener = new Thread(() -> {
                try {
                    c.listen();
                } catch (IOException ignored) {
                    //nothing
                }
            }, "client-listener");
            listener.setDaemon(true);
            listener.start();

            onSuccess.run();
        });
    }

    public synchronized void resetMessageRouting() {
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
                return;
            }
            client = null;
            connected = false;
            handler = disconnectHandler;
        }
        if (handler != null) {
            handler.run();
        }
    }

    protected void fireDisconnected() {
        Runnable handler;
        synchronized (this) {
            handler = disconnectHandler;
        }
        if (handler != null) {
            handler.run();
        }
    }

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

    public synchronized void setMessageHandler(Consumer<String> handler) {
        messageHandler = handler;
        if (handler != null) {
            while (!pending.isEmpty()) {
                handler.accept(pending.poll());
            }
        }
    }

    public synchronized void clearMessageHandler() {
        messageHandler = null;
    }

    public synchronized void setDisconnectHandler(Runnable handler) {
        disconnectHandler = handler;
    }

    public synchronized void dispatch(String message) {
        if (messageHandler != null) {
            messageHandler.accept(message);
        } else {
            pending.add(message);
        }
    }

    public synchronized boolean isConnected() {
        return connected;
    }

    public synchronized String getPlayerName() {
        return playerName;
    }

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
