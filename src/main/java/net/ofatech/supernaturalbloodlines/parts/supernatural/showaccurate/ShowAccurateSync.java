package net.ofatech.supernaturalbloodlines.parts.supernatural.showaccurate;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import de.teamlapen.vampirism.api.entity.player.actions.IAction;
import de.teamlapen.vampirism.api.entity.player.actions.IActionHandler;
import de.teamlapen.vampirism.api.entity.player.actions.ILastingAction;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.skills.ISkillHandler;
import de.teamlapen.vampirism.api.event.ActionEvent;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.skillmap.ShowLocks;
import net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside.VampireSide;

/**
 * R561, R563: {@code show_accurate_skills} on a player who already owns what is locked. With the setting on, every locked skill the player owns is disabled through its
 * mod's own handler ({@code disableSkill}; Vampirism computes the spent points from the enabled skills, so the points come back at once), remembered in the player's saved
 * list ({@link ModAttachments#SHOW_SUSPENDED}, {@code <faction id>|<skill id>}), and every running locked action ends. With the setting off the remembered skills are enabled
 * again, free. Checked at login and once a second, on the player's current faction handler and on a hybrid type's vampire handler (R520). Also cancels the activation of a
 * locked action, which covers Vampirism's own action key and packet (our wheel and slots stop earlier, in {@code FactionActions}). Linked to Vampirism.
 */
public final class ShowAccurateSync {
    private static final int EVERY_TICKS = 20;
    private static boolean registered;

    private ShowAccurateSync() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                sync(sp);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer sp && sp.tickCount % EVERY_TICKS == 0) {
                sync(sp);
            }
        });
        // Vampirism's key and toggle packet end here: a locked action never starts, whoever asks
        NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, (ActionEvent.ActionActivatedEvent e) -> {
            ResourceLocation id = VampirismRegistries.ACTION.get().getKey(e.getAction());
            if (id != null && ShowLocks.actionLocked(id.toString())) {
                e.setCanceled(true);
            }
        });
    }

    /** The faction players whose skills this player has: the current faction's, and a hybrid type's vampire side. */
    private static List<IFactionPlayer<?>> handlers(ServerPlayer p) {
        List<IFactionPlayer<?>> out = new ArrayList<>();
        VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer().ifPresent(out::add);
        if (VampireSide.eligible(p)) {
            out.add(VampirismAPI.vampirePlayer(p));
        }
        return out;
    }

    private static String key(IFactionPlayer<?> fp, String skillId) {
        return fp.getFaction().getID() + "|" + skillId;
    }

    /** Brings the player's skills and actions in line with the setting. Cheap when there is nothing to do. */
    public static void sync(ServerPlayer p) {
        boolean on = ShowLocks.on();
        List<String> held = p.getData(ModAttachments.SHOW_SUSPENDED);
        if (!on && held.isEmpty()) {
            return;
        }
        List<IFactionPlayer<?>> fps = handlers(p);
        if (on) {
            suspend(p, fps, held);
        } else {
            restore(p, fps, held);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void suspend(ServerPlayer p, List<IFactionPlayer<?>> fps, List<String> held) {
        List<String> next = new ArrayList<>(held);
        boolean hybridChanged = false;
        for (IFactionPlayer<?> fp : fps) {
            ISkillHandler handler = fp.getSkillHandler();
            boolean changed = false;
            for (String id : ShowLocks.current().skills()) {
                ISkill skill = VampirismRegistries.SKILL.get().getOptional(ResourceLocation.parse(id)).orElse(null);
                if (skill != null && handler.isSkillEnabled(skill)) {
                    handler.disableSkill(skill);
                    String key = key(fp, id);
                    if (!next.contains(key)) {
                        next.add(key);
                    }
                    changed = true;
                }
            }
            IActionHandler actions = (IActionHandler) fp.getActionHandler();
            for (String id : ShowLocks.current().actions()) {
                ResourceLocation rl = ResourceLocation.parse(id);
                IAction action = VampirismRegistries.ACTION.get().get(rl);
                if (action instanceof ILastingAction lasting && actions.isActionActive(rl)) {
                    actions.deactivateAction(lasting);
                    changed = true;
                }
            }
            hybridChanged |= changed && fp.getFaction() == VReference.VAMPIRE_FACTION && !isCurrent(p, fp);
        }
        if (!next.equals(held)) {
            p.setData(ModAttachments.SHOW_SUSPENDED, List.copyOf(next));
        }
        if (hybridChanged) {
            VampireSide.pushToOwner(p);
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void restore(ServerPlayer p, List<IFactionPlayer<?>> fps, List<String> held) {
        boolean hybridChanged = false;
        for (String entry : held) {
            int bar = entry.indexOf('|');
            if (bar < 0) {
                continue;
            }
            String faction = entry.substring(0, bar);
            String id = entry.substring(bar + 1);
            IFactionPlayer<?> fp = fps.stream().filter(f -> f.getFaction().getID().toString().equals(faction)).findFirst().orElse(null);
            ISkill skill = VampirismRegistries.SKILL.get().getOptional(ResourceLocation.parse(id)).orElse(null);
            if (fp == null || skill == null) {
                continue; // no longer in that faction, so Vampirism already reset its skills: nothing to give back
            }
            ISkillHandler handler = fp.getSkillHandler();
            if (!handler.isSkillEnabled(skill) && !ShowAccurateSkills.pathOf(p.level(), handler, id).isEmpty()) {
                handler.enableSkill(skill, true); // free: they were paid for
                hybridChanged |= fp.getFaction() == VReference.VAMPIRE_FACTION && !isCurrent(p, fp);
            }
        }
        p.setData(ModAttachments.SHOW_SUSPENDED, List.of());
        if (hybridChanged) {
            VampireSide.pushToOwner(p);
        }
    }

    private static boolean isCurrent(ServerPlayer p, IFactionPlayer<?> fp) {
        return VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == fp.getFaction();
    }
}
