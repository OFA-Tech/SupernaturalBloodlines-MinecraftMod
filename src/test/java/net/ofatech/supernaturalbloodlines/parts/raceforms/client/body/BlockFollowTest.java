package net.ofatech.supernaturalbloodlines.parts.raceforms.client.body;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;

/** The block-pose detection is pure: a player is blocking when isUsingItem and the use animation is BLOCK. Without a client there is no player to test against,
 *  so this pins that the helper exists and compiles. The real check is in-game. */
class BlockFollowTest {
 @Test
 void nullPlayerIsNotBlocking() {
 assertFalse(BlockFollow.blocking(null), "a null player cannot be blocking");
 }
}