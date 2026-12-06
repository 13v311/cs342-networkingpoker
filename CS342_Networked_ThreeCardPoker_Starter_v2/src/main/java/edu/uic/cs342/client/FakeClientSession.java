package edu.uic.cs342.client;

import java.io.IOException;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class FakeClientSession extends ClientSession {

    public final List<String> connects = new CopyOnWriteArrayList<>();
    public final List<String> sent = new CopyOnWriteArrayList<>();
    public volatile String failWith;

    @Override
    public void connectAsync(String host, int port, String name,
                             Runnable onSuccess, Consumer<IOException> onError) {
        connects.add(host + " " + port + " " + name);
        resetMessageRouting();
        if (failWith != null) {
            onError.accept(new IOException(failWith));
            return;
        }
        onSuccess.run();

        dispatch("WELCOME|101");
        dispatch("STATE|WAGERING|100|0");
    }

    @Override
    public void sendAsync(String message, Consumer<IOException> onError) {
        sent.add(message);
    }

    public void serverSends(String line) {
        dispatch(line);
    }
}
