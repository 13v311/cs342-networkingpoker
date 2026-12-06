package edu.uic.cs342.client;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.testfx.api.FxAssert.verifyThat;
import static org.testfx.matcher.control.LabeledMatchers.hasText;

class ConnectionScreenTest extends ClientTestBase {

    @Test
    void connectPassesTheEnteredHostPortAndNameToTheNetwork() {
        fillForm("localhost", "6000", "Alex");
        click("Connect");

        assertEquals(List.of("localhost 6000 Alex"), network.connects);
    }

    @Test
    void emptyPlayerNameShowsAMessageAndDoesNotConnect() {
        fillForm("localhost", "5555", "");
        click("Connect");

        verifyThat("#statusLabel", hasText("Enter a player name."));
        assertTrue(network.connects.isEmpty());
    }
}
