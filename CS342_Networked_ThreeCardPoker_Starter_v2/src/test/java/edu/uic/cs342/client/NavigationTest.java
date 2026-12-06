package edu.uic.cs342.client;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class NavigationTest extends ClientTestBase {

    @Test
    void successfulConnectOpensTheGameScreen() throws Exception {
        enterGame();

        assertTrue(exists("#DealButton"));
        assertFalse(exists("#playerNameField"), "the connect screen should be gone");
    }

    @Test
    void helpButtonOpensTheRulesScreen() throws Exception {
        enterGame();

        click("Help");
        waitUntil(() -> !exists("#DealButton"));

        assertFalse(exists("#DealButton"), "the game screen should be replaced");
        assertFalse(exists("#playerNameField"), "this should be the rules screen, not the connect screen");
    }
}


