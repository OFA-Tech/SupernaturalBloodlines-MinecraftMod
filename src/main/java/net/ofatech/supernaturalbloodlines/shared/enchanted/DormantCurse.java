package net.ofatech.supernaturalbloodlines.shared.enchanted;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.favouriteless.enchanted.api.curses.Curse;
import net.favouriteless.enchanted.api.curses.CurseManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.RawFields;
import net.ofatech.supernaturalbloodlines.parts.enchantedtensura.curse.Curses;
import net.ofatech.supernaturalbloodlines.parts.vampirismenchanted.curse.PlagueCurses;

/**
 * One of our curses while its part is off and Enchanted is present: Magicule Drain and Skill Seal ({@code enchantedTensura}), Insanity and
 * Susceptibility ({@code vampirismEnchanted}). Enchanted drops a saved curse whose type id is not registered, so core registers the ids of each
 * part that is off with this stand-in instead: it keeps the saved fields as they were and does nothing, and the real curse reads them again once
 * the part is back. Links Enchanted only, never Tensura or Vampirism.
 */
public final class DormantCurse implements Curse {
    // the parts' id constants are compile-time strings: reading them loads no curse class of a part that is off
    /** The ids of {@code Curses.MAGICULE_DRAIN} and {@code Curses.SKILL_SEAL} (enchantedTensura). */
    public static final List<ResourceLocation> IDS = List.of(id(Curses.MAGICULE_DRAIN_ID), id(Curses.SKILL_SEAL_ID));
    /** The ids of {@code PlagueCurses.INSANITY} and {@code PlagueCurses.SUSCEPTIBILITY} (vampirismEnchanted). */
    public static final List<ResourceLocation> PLAGUE_IDS = List.of(id(PlagueCurses.INSANITY_ID), id(PlagueCurses.SUSCEPTIBILITY_ID));
    private static boolean deathHooked;
    // "type" is the key Enchanted's curse codec dispatches on
    private static final MapCodec<CompoundTag> FIELDS = RawFields.allBut("type");

    private final Type<DormantCurse> type;
    private final CompoundTag fields;

    private DormantCurse(Type<DormantCurse> type, CompoundTag fields) {
        this.type = type;
        this.fields = fields;
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, path);
    }

    public static Type<DormantCurse> type(ResourceLocation id) {
        AtomicReference<Type<DormantCurse>> self = new AtomicReference<>();
        self.set(new Type<>(id, () -> new DormantCurse(self.get(), new CompoundTag()),
                FIELDS.xmap(f -> new DormantCurse(self.get(), f), c -> c.fields)));
        return self.get();
    }

    /** Registers the stand-in under {@code ids} ({@link #IDS} or {@link #PLAGUE_IDS}). */
    public static void register(List<ResourceLocation> ids) {
        ids.forEach(id -> CurseManager.get().register(type(id)));
        if (!deathHooked) {
            deathHooked = true;
            // a dormant curse ends at death like the real one (Curses.register, PlagueCurses.register)
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDeathEvent.class, e -> {
                if (e.getEntity() instanceof ServerPlayer p) {
                    endAtDeath(p);
                }
            });
        }
    }

    /** Removes every stand-in curse from the player (what a death does); a real curse under one of our ids is left to its own part. */
    public static void endAtDeath(ServerPlayer p) {
        for (ResourceLocation id : java.util.stream.Stream.concat(IDS.stream(), PLAGUE_IDS.stream()).toList()) {
            if (CurseManager.get().getType(id) instanceof Type<?> t && t.supplier().get() instanceof DormantCurse) {
                CurseManager.get().removeCurse(t, p.getUUID(), p.serverLevel());
            }
        }
    }

    /** Whether Enchanted holds the stand-in for every one of {@code ids} now. */
    public static boolean standsIn(List<ResourceLocation> ids) {
        return ids.stream().allMatch(id -> CurseManager.get().getType(id) instanceof Type<?> t && t.supplier().get() instanceof DormantCurse);
    }

    @Override
    public Type<?> type() {
        return type;
    }
}
