package edu.uic.cs342.client;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.testfx.api.FxAssert.verifyThat;
import static org.testfx.matcher.base.NodeMatchers.isInvisible;
import static org.testfx.matcher.base.NodeMatchers.isVisible;
import static org.testfx.matcher.control.LabeledMatchers.hasText;

class BettingControlsTest extends ClientTestBase {

    @Test
    void betBelowTheMinimumShowsAnErrorAndSendsNothing() throws Exception {
        enterGame();

        type("#anteField1", "3");
        type("#pairPlusField1", "5");
        click("#DealButton");

        assertTrue(text("#errorMessage").contains("between"),
                "expected a range message but was: " + text("#errorMessage"));
        assertTrue(network.sent.isEmpty(), "an invalid bet must not reach the server");
    }

    @Test
    void validBetIsSentAndPlayAndFoldReplaceDeal() throws Exception {
        enterGame();

        verifyThat("#DealButton", isVisible());
        verifyThat("#PlayButton1", isInvisible());
        verifyThat("#FoldButton1", isInvisible());

        type("#anteField1", "10");
        type("#pairPlusField1", "5");
        click("#DealButton");
        assertEquals(List.of("BET|10|5"), network.sent);

        network.serverSends("CARDS|PLAYER|ACE:SPADES,ACE:HEARTS,FIVE:CLUBS|PAIR");
        network.serverSends("STATE|DECIDING|100|0");
        waitUntil(() -> visible("#PlayButton1"));

        verifyThat("#DealButton", isInvisible());
        verifyThat("#PlayButton1", isVisible());
        verifyThat("#FoldButton1", isVisible());
        verifyThat("#HandLabel1", hasText("Pair"));
    }
}
