package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class HubClientConfigGuideTest {
    @Test
    void safeWhenTheConfigIsNotLoaded() {
        assertEquals("", HubClientConfig.guideLastEntry());
        assertEquals(List.of(), HubClientConfig.guideBookmarks());
        HubClientConfig.setGuideLastEntry("hub");
        HubClientConfig.setGuideBookmarks(List.of("hub"));
        assertEquals("", HubClientConfig.guideLastEntry(), "not loaded: nothing is kept");
    }
}
