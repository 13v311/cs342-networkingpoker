package edu.uic.cs342.server;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.SocketException;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * TODO: Implement the server using ServerSocket.
 * Keep networking independent of JavaFX controller code.
 */
public class PokerServer {

    public interface ServerListener {
        void onServerStarted(int port);
        void onServerStopped();
        void onClientConnected(String clientId);
        void onClientDisconnected(String clientId);
        void onMessageReceived(String clientId, String message);
        void onError(String message, Throwable cause);
    }

    private final int port;
    private final Map<String, ClientHandler> clients = new ConcurrentHashMap<>();
    private final AtomicInteger idCounter = new AtomicInteger(1);

    private volatile ServerListener listener;
    private volatile ServerSocket serverSocket;
    private volatile boolean running = false;

    private ExecutorService workerPool;
    private Thread acceptThread;

    private final ClientHandler.Callback handlerCallback = new ClientHandler.Callback() {
        @Override
        public void onMessage(ClientHandler handler, String message) {
            ServerListener l = listener;
            if (l != null) {
                l.onMessageReceived(handler.getId(), message);
            }
        }

        @Override
        public void onDisconnect(ClientHandler handler) {
            // remove(key, value) guarantees the disconnect event fires only once
            if (clients.remove(handler.getId(), handler)) {
                ServerListener l = listener;
                if (l != null) {
                    l.onClientDisconnected(handler.getId());
                }
            }
        }

        @Override
        public void onError(ClientHandler handler, String message, Throwable cause) {
            if (running) {
                notifyError(message, cause);
            }
        }
    };

    public PokerServer(int port) {
        this.port = port;
    }

    public void setListener(ServerListener listener) {this.listener = listener;}


    public void start() {
        if (running) {
            return;
        }
        try {
            serverSocket = new ServerSocket(port);
        } catch (IOException e) {
            notifyError("Could not start server on port " + port, e);
            return;
        }

        running = true;
        workerPool = Executors.newCachedThreadPool(r -> {
            Thread t = new Thread(r, "poker-client-worker");
            t.setDaemon(true);
            return t;
        });

        acceptThread = new Thread(this::acceptLoop, "poker-accept-thread");
        acceptThread.setDaemon(true);
        acceptThread.start();

        ServerListener l = listener;
        if (l != null) {
            l.onServerStarted(port);
        }
        // TODO: Create ServerSocket and accept multiple clients.
        // TODO: Handle each accepted Socket on its own worker thread.
        // TODO: Track connected clients in a shared, thread-safe data structure.
        // TODO: Notify the controller when clients connect/disconnect.
    }

    private void acceptLoop() {
        while (running) {
            try {
                Socket socket = serverSocket.accept();
                String id = "Player-" + idCounter.getAndIncrement();
                ClientHandler handler = new ClientHandler(id, socket, handlerCallback);
                clients.put(id, handler);
                workerPool.execute(handler);

                ServerListener l = listener;
                if (l != null) {
                    l.onClientConnected(id);
                }
            } catch (SocketException e) {
                // Thrown when stop() closes the ServerSocket; expected on shutdown.
                if (running) {
                    notifyError("Accept failed", e);
                }
                break;
            } catch (IOException e) {
                if (running) {
                    notifyError("Accept failed", e); //don't know if throw type is right, will come back to
                }
            }
        }
    }





    public void stop() {
        // TODO: Close the listening socket and active client sockets.
        if (!running) {
            return;
        }
        running = false;

        try {
            if (serverSocket != null) {
                serverSocket.close();
            }
        } catch (IOException ignored) {
            // nothing useful to do
        }

        for (ClientHandler handler : clients.values()) {
            handler.close();
        }
        clients.clear();

        if (workerPool != null) {
            workerPool.shutdownNow();
        }

        ServerListener l = listener;
        if (l != null) {
            l.onServerStopped();
        }
    }

    public void broadcast(String message) {
        for (ClientHandler handler : clients.values()) {
            handler.send(message);
        }
    }

    /** Sends a line of text to one client. Returns false if the client is unknown. */
    public boolean sendTo(String clientId, String message) {
        ClientHandler handler = clients.get(clientId);
        if (handler == null) {
            return false;
        }
        handler.send(message);
        return true;
    }

    public int getClientCount() {
        return clients.size();
    }

    public boolean isRunning() {
        return running;
    }

    public int getPort() {
        return port;
    }

    private void notifyError(String message, Throwable cause) {
        ServerListener l = listener;
        if (l != null) {
            l.onError(message, cause);
        }
    }


}
