package net.ofatech.supernaturalbloodlines.core.death;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingUseTotemEvent;

/**
 * A death the player chose (Give up in the dying state): nothing that saves a player from dying (the Elixir, the Resurrection Ring) may take it back. The
 * code that causes such a death runs it through {@link #run}; the savers ask {@link #is}. Shared by the parts, so none of them needs another.
 */
public final class FinalDeath {
    /** The damage type of Vampirism's Give up button (its screen's "give up" ends the dying state with it). */
    public static final ResourceLocation VAMPIRISM_GIVE_UP = ResourceLocation.fromNamespaceAndPath("vampirism", "dbno");
    private static final Set<UUID> ENDING = ConcurrentHashMap.newKeySet();
    /** A chosen death whose damage took the health to zero, with that damage: if it is alive after {@link #run}, something saved it inside the hit. */
    private static final Map<UUID, DamageSource> LETHAL = new ConcurrentHashMap<>();

    private FinalDeath() {
    }

    public static void run(Entity who, Runnable death) {
        boolean outer = ENDING.add(who.getUUID());
        try {
            death.run();
            if (outer) {
                finishIfSaved(who);
            }
        } finally {
            if (outer) {
                ENDING.remove(who.getUUID());
                LETHAL.remove(who.getUUID());
            }
        }
    }

    public static boolean is(Entity who) {
        return ENDING.contains(who.getUUID());
    }

    /**
     * A totem mod that is a mixin in the totem check of {@code hurt} (Charm of Undying, Void Totem) acts after the damage and before any death event, and
     * fires none: it cannot be taken back from an event. It is taken back here: the hit was lethal and the victim is alive, so it dies, the way {@code Downed}
     * kills (health to zero, then die), which no totem check sits in.
     */
    private static void finishIfSaved(Entity who) {
        DamageSource cause = LETHAL.remove(who.getUUID());
        if (cause != null && who instanceof LivingEntity living && living.isAlive()) {
            living.setHealth(0.0F);
            living.die(cause);
        }
    }

    /**
     * Savers from other mods (a revive skill, a death-cancelling passive: Return by Death, Immortality, Phoenix and so on) do not ask {@link #is}. Last of
     * all listeners, a chosen death that one of them cancelled is taken back and the health put back to zero, so the saver may have healed.
     */
    public static void register() {
        // LOW first, and before the parts' own LOW listeners (this runs in the mod constructor, the parts after it): the listeners between NORMAL and LOWEST
        // (marks, sparks, genes, the transition) must see the death as the final one. LOWEST stays for a saver that cancels after that.
        // shortcut: an overridden addon save keeps its own side effects (a charge paid, a teleport, a cooldown); only the cancel is undone, upgrade if one matters
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, true, LivingDeathEvent.class, FinalDeath::takeBackSave);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, LivingDeathEvent.class, FinalDeath::takeBackSave);
        // the totem of the game is used inside the hit, before any death event, and a Neo-aware totem mod fires this event: a chosen death uses none
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (LivingUseTotemEvent e) -> {
            if (is(e.getEntity())) {
                e.setCanceled(true);
            }
        });
        // R742: Give up on Vampirism's own screen is the player's choice too. Its damage (10000, vampirism:dbno) is taken here and dealt again as a chosen death
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, LivingIncomingDamageEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer p && !is(p) && e.getSource().typeHolder().is(VAMPIRISM_GIVE_UP)) {
                e.setCanceled(true);
                run(p, () -> p.hurt(e.getSource(), e.getAmount()));
            }
        });
        // first of the listeners of the damage, so that a saver that heals after it still leaves the record that the hit was lethal
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, true, LivingDamageEvent.Post.class, e -> {
            if (is(e.getEntity()) && e.getEntity().getHealth() <= 0.0F) {
                LETHAL.put(e.getEntity().getUUID(), e.getSource());
            }
        });
    }

    static void takeBackSave(LivingDeathEvent e) {
        if (e.isCanceled() && is(e.getEntity())) {
            e.setCanceled(false);
            e.getEntity().setHealth(0.0F);
        }
    }
}
