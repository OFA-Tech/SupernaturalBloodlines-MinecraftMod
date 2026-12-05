package net.ofatech.supernaturalbloodlines.parts.hud.client.wheel;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.hud.ContextActions;
import net.ofatech.supernaturalbloodlines.core.hud.ContextActions.Ctx;
import net.ofatech.supernaturalbloodlines.core.hud.ContextActions.Id;
import net.ofatech.supernaturalbloodlines.core.wheel.PowerGroup;
import net.ofatech.supernaturalbloodlines.core.wheel.PowerKind;
import net.ofatech.supernaturalbloodlines.core.wheel.PowerRef;
import net.ofatech.supernaturalbloodlines.core.wheel.PowerSource;
import net.ofatech.supernaturalbloodlines.core.wheel.PowerState;
import net.ofatech.supernaturalbloodlines.parts.hud.client.KeyPress;
import net.ofatech.supernaturalbloodlines.parts.hud.net.WheelEntry;

/**
 * The wheel's Context group: the actions of other mods' keys that we hide ({@link ContextActions}), each pressing the key it replaces, shown only where the key
 * did anything (a crossbow in a hand) and only when the key exists. Client only; nothing here is a loadout slot or a server power.
 */
public final class ContextProvider {
    private static final String CROSSBOW = "de.teamlapen.vampirism.api.items.IVampirismCrossbow";

    private ContextProvider() {
    }

    private static ResourceLocation id(Id i) {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "context/" + i.path());
    }

    private static String icon(Id i) {
        return switch (i) {
            case ARROW_TYPE -> "spark";
            case NAMING -> "guide";
            case DODGE -> "bolt";
            case SAGE_VOICE -> "info";
            case SAGE_PANIC -> "eye";
        };
    }

    private static boolean implementsNamed(Class<?> c, String name) {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            for (Class<?> i : k.getInterfaces()) {
                if (i.getName().equals(name) || implementsNamed(i, name)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean crossbowIn(ItemStack s) {
        return !s.isEmpty() && implementsNamed(s.getItem().getClass(), CROSSBOW);
    }

    static Ctx ctx(LocalPlayer p) {
        boolean crossbow = crossbowIn(p.getItemInHand(InteractionHand.MAIN_HAND)) || crossbowIn(p.getItemInHand(InteractionHand.OFF_HAND));
        ModList mods = ModList.get();
        return new Ctx(net.ofatech.supernaturalbloodlines.parts.hud.client.HudClientConfig.contextualWheelActions(), mods.isLoaded("vampirism"), crossbow, mods.isLoaded("tensura"), mods.isLoaded("greatsage"));
    }

    private static boolean keyThere(Id i) {
        return KeyPress.usable() && KeyPress.find(i.keyId()).isPresent();
    }

    /** The entries for the player now: the context says which, the key's presence says whether it can be pressed. */
    public static List<WheelEntry> entries(LocalPlayer p) {
        List<WheelEntry> out = new ArrayList<>();
        for (Id i : ContextActions.entries(ctx(p))) {
            if (keyThere(i)) {
                out.add(new WheelEntry(new PowerRef(PowerSource.CONTEXT, id(i)), PowerGroup.MAIN, PowerKind.INSTANT,
                        Component.translatable("supernaturalbloodlines.wheel.context." + i.path()), Component.empty(), List.of(),
                        ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "textures/gui/sprites/icons/32/" + icon(i) + ".png"),
                        PowerState.READY, false, -1f));
            }
        }
        return out;
    }

    /** Presses the key of the entry {@code ref}. False when it is none of ours or the key is gone. */
    public static boolean run(ResourceLocation ref) {
        for (Id i : Id.values()) {
            if (id(i).equals(ref)) {
                return KeyPress.press(i.keyId());
            }
        }
        return false;
    }

    /** The keys whose entry can show: their mod is there and the key exists. A key in this set is covered, so it must be one an entry really replaces. */
    public static Set<String> replacedKeys() {
        Set<String> out = new HashSet<>();
        if (!net.ofatech.supernaturalbloodlines.parts.hud.client.HudClientConfig.contextualWheelActions()) {
            return out;
        }
        ModList mods = ModList.get();
        for (Id i : Id.values()) {
            boolean mod = switch (i) {
                case ARROW_TYPE -> mods.isLoaded("vampirism");
                case NAMING, DODGE -> mods.isLoaded("tensura");
                case SAGE_VOICE, SAGE_PANIC -> mods.isLoaded("greatsage");
            };
            if (mod && keyThere(i)) {
                out.add(i.keyId());
            }
        }
        return out;
    }
}
