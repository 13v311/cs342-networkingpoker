package edu.uic.cs342.client;

import edu.uic.cs342.SceneSwitcher;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import org.testfx.framework.junit5.ApplicationTest;
import org.testfx.util.WaitForAsyncUtils;

import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BooleanSupplier;

abstract class ClientTestBase extends ApplicationTest {

    protected FakeClientSession network;

    @Override
    public void start(Stage stage) throws Exception {
        network = new FakeClientSession();
        ClientSession.setInstance(network);
        SceneSwitcher.reset(); // the game screen is cached, so start each test clean

        Parent root = FXMLLoader.load(getClass().getResource(SceneSwitcher.CONNECTION_FXML));
        stage.setScene(new Scene(root, 760, 540));
        stage.show();
    }

    protected void type(String id, String value) {
        TextField field = lookup(id).query();
        interact(field::clear);
        clickOn(field).write(value);
    }

    protected void fillForm(String host, String port, String name) {
        type("#hostField", host);
        type("#portField", port);
        type("#playerNameField", name);
    }

    protected void click(String query) {
        clickOn(query);
        WaitForAsyncUtils.waitForFxEvents();
    }

    protected void enterGame() throws TimeoutException {
        fillForm("localhost", "5555", "Alex");
        click("Connect");
        // Deal only becomes active once the fake server's STATE|WAGERING has been handled
        waitUntil(() -> exists("#DealButton") && isActive("#DealButton"));
    }

    protected void waitUntil(BooleanSupplier condition) throws TimeoutException {
        WaitForAsyncUtils.waitFor(10, TimeUnit.SECONDS, condition::getAsBoolean);
    }

    protected boolean exists(String query) {
        return lookup(query).tryQuery().isPresent();
    }

    protected String text(String query) {
        return lookup(query).queryLabeled().getText();
    }

    protected boolean visible(String id) {
        Node node = lookup(id).query();
        return node.isVisible();
    }

    protected boolean isActive(String id) {
        Node node = lookup(id).query();
        return node.getStyleClass().contains("active");
    }
}
