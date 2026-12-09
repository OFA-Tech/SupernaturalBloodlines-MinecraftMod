package net.ofatech.supernaturalbloodlines.parts.hud.client;

import com.mojang.blaze3d.platform.InputConstants;
import java.util.List;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.settings.KeyModifier;
import net.neoforged.neoforge.common.NeoForge;
import net.ofatech.supernaturalbloodlines.core.hud.CoverPolicy;
import net.ofatech.supernaturalbloodlines.core.hud.CoveredKeyIds;
import net.ofatech.supernaturalbloodlines.core.wheel.WheelBuild;
import net.ofatech.supernaturalbloodlines.parts.hud.client.wheel.infinity.InfinityCompat;
import net.ofatech.supernaturalbloodlines.parts.hud.client.wheel.infinity.InfinityWheel;

/** Unbinds only the selected keys in memory. Minecraft persists them on its normal options saves. */
public final class KeyCover {
    private static List<String> applied;
    private static boolean covering;

    private KeyCover() {
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> tick());
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Closing e) -> {
            if (e.getScreen() instanceof KeyBindsScreen) {
                applied = null;
            }
        });
    }

    public static boolean isCovered(String name) {
        return covering && applied != null && applied.contains(name);
    }

    public static boolean covering() {
        return covering;
    }

    private static void tick() {
        covering = CoverPolicy.cover(HudClientConfig.hudEnabled(), HudClientConfig.hideCoveredKeys());
        if (!covering) {
            applied = null;
            return;
        }
        var options = Minecraft.getInstance().options;
        if (options == null) {
            return;
        }
        List<String> list = CoveredKeyIds.forHud(HudClientConfig.sprintLeap(), WheelBuild.screenPresent(),
                HudClientConfig.wheelChoice(), InfinityWheel.chosen(), InfinityCompat.buttonWorks(), KeyReplacements.replaced());
        if (!list.equals(applied)) {
            unbind(options.keyMappings, list);
            applied = list;
        }
    }

    static void unbind(KeyMapping[] mappings, List<String> covered) {
        boolean changed = false;
        for (KeyMapping mapping : mappings) {
            if (covered.contains(mapping.getName()) && (!mapping.isUnbound() || mapping.getKeyModifier() != KeyModifier.NONE)) {
                mapping.setKeyModifierAndCode(KeyModifier.NONE, InputConstants.UNKNOWN);
                changed = true;
            }
        }
        if (changed) {
            KeyMapping.resetMapping();
        }
    }
}
