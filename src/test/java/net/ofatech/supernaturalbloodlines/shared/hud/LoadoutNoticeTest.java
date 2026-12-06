package net.ofatech.supernaturalbloodlines.shared.hud;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** The Loadout tab and page say "Your wheel is Infinity's" exactly while the provider says the wheel key opens his wheel; no provider (no HUD part) says nothing. */
class LoadoutNoticeTest {
    private static Provider provider(boolean infinitys) {
        return new Provider(infinitys);
    }

    private record Provider(boolean infinitys) implements LoadoutAccess.Provider {
        @Override
        public List<Optional<ResourceLocation>> slots() {
            return List.of();
        }

        @Override
        public List<LoadoutAccess.Entry> assignable() {
            return List.of();
        }

        @Override
        public void set(int slot, @Nullable ResourceLocation id) {
        }

        @Override
        public String keyLabel(int slot) {
            return "";
        }

        @Override
        public boolean wheelIsInfinitys() {
            return infinitys;
        }
    }

    @AfterEach
    void removeTheProvider() {
        LoadoutAccess.install(null);
    }

    @Test
    void theNoticeShowsOnlyWhileTheWheelKeyOpensInfinitys() {
        assertFalse(LoadoutAccess.wheelIsInfinitys(), "no HUD part, no provider");
        LoadoutAccess.install(provider(false));
        assertFalse(LoadoutAccess.wheelIsInfinitys());
        LoadoutAccess.install(provider(true));
        assertTrue(LoadoutAccess.wheelIsInfinitys());
    }

    @Test
    void theNoticeTextIsInTheLangFile() throws Exception {
        try (InputStream in = LoadoutNoticeTest.class.getResourceAsStream("/assets/supernaturalbloodlines/lang/en_us.json")) {
            var lang = com.google.gson.JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            org.junit.jupiter.api.Assertions.assertEquals("Your wheel is Infinity's: fill your slots here.",
                    lang.get("supernaturalbloodlines.hub.skills.loadout.infinity_wheel").getAsString());
        }
    }
}
