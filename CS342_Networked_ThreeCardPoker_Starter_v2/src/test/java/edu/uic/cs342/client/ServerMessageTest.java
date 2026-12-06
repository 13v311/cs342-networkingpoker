package edu.uic.cs342.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.testfx.api.FxAssert.verifyThat;
import static org.testfx.matcher.control.LabeledMatchers.hasText;

class ServerMessagesTest extends ClientTestBase {

    @Test
    void serverErrorMessageIsShownToThePlayer() throws Exception {
        enterGame();

        network.serverSends("ERROR|Not enough funds for that bet");
        waitUntil(() -> text("#errorMessage").equals("Not enough funds for that bet"));

        verifyThat("#errorMessage", hasText("Not enough funds for that bet"));
    }

    @Test
    void failedConnectionIsReportedOnTheConnectScreen() throws Exception {
        network.failWith = "Connection refused";

        fillForm("localhost", "5555", "Alex");
        click("Connect");
        waitUntil(() -> text("#statusLabel").startsWith("Connection failed"));

        verifyThat("#statusLabel", hasText("Connection failed: Connection refused"));
        assertFalse(exists("#DealButton"), "should stay on the connect screen");
    }
}