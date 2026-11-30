package net.ofatech.supernaturalbloodlines.parts.enchantedtensura.curse;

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

/**
 * Magicule Drain or Skill Seal while the part is off and Enchanted is present. Enchanted drops a saved curse whose type id is not
 * registered, so core registers our ids with this stand-in instead: it keeps the saved fields as they were and does nothing, and
 * the real curse reads them again once the part is back. Links Enchanted only, never Tensura.
 */
public final class DormantCurse implements Curse {
    /** The ids of {@link Curses#MAGICULE_DRAIN} and {@link Curses#SKILL_SEAL} (a GameTest checks they match). */
    public static final List<ResourceLocation> IDS = List.of(id("magicule_drain"), id("skill_seal"));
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

    public static void register() {
        IDS.forEach(id -> CurseManager.get().register(type(id)));
        // a dormant curse ends at death like the real one (Curses.register)
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, false, LivingDeathEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer p) {
                endAtDeath(p);
            }
        });
    }

    /** Removes the stand-in of every one of our curse ids from the player (what a death does). */
    public static void endAtDeath(ServerPlayer p) {
        IDS.forEach(id -> CurseManager.get().removeCurse(CurseManager.get().getType(id), p.getUUID(), p.serverLevel()));
    }

    /** Whether Enchanted holds the stand-in for every one of our curse ids now. */
    public static boolean standsIn() {
        return IDS.stream().allMatch(id -> CurseManager.get().getType(id) instanceof Type<?> t && t.supplier().get() instanceof DormantCurse);
    }

    public CompoundTag fields() {
        return fields.copy();
    }

    @Override
    public Type<?> type() {
        return type;
    }
}
