package net.ofatech.supernaturalbloodlines.parts.supernatural.vampireside;

import de.teamlapen.vampirism.api.VReference;
import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.VampirismRegistries;
import de.teamlapen.vampirism.api.entity.factions.ISkillTree;
import de.teamlapen.vampirism.api.entity.player.IFactionPlayer;
import de.teamlapen.vampirism.api.entity.player.skills.ISkill;
import de.teamlapen.vampirism.api.entity.player.skills.ISkillHandler;
import de.teamlapen.vampirism.api.entity.player.skills.ISkillPointProvider;
import de.teamlapen.vampirism.api.entity.player.skills.SkillPointProviders;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.core.skillmap.ShowLocks;
import net.ofatech.supernaturalbloodlines.core.supernatural.VampireSideRules;
import net.ofatech.supernaturalbloodlines.core.supernatural.VampireTaskRules;
import net.ofatech.supernaturalbloodlines.parts.supernatural.showaccurate.ShowAccurateSkills;
import net.ofatech.supernaturalbloodlines.parts.supernatural.task.TaskTracker;
import net.ofatech.supernaturalbloodlines.shared.supernatural.PlayerRaces;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * R520-R523: the vampire side of a hybrid type. Vampirism keeps one skill handler per faction player ({@code VampirePlayer}, {@code WerewolfPlayer}), saves it with
 * that faction player and ticks every one of them, but only fills the handler of the player's current faction: its trees, its points ({@code getLevel()} is 0
 * outside the current faction) and its unlock clicks (the packet always lands on the current faction player). For a hybrid type in the Werewolves faction this
 * gives the VampirePlayer handler what it lacks: the vampire level tree, a pool of points, and an unlock path (the {@code SkillUnlockMixin} hook calls
 * {@link #unlock}). Nothing else of Vampirism is touched: no faction swap, no second handler. Needs Vampirism: loaded only after {@code isLoaded("vampirism")}.
 */
public final class VampireSide {
    private static final Logger LOG = LoggerFactory.getLogger(VampireSide.class);
    private static final ResourceLocation POINTS_ID = ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "hybrid_vampire_side");
    private static final ResourceLocation ALTAR = ResourceLocation.parse("vampirism:altar_inspiration");
    private static final int CHECK_EVERY_TICKS = 20;
    private static volatile Method syncMethod;

    /** @param reason the lower-case reason of a refusal (it is the last part of the lang key), null when unlocked */
    public record Outcome(String reason) {
        public boolean ok() {
            return reason == null;
        }
    }

    private VampireSide() {
    }

    /** Registers the point pool and the server upkeep. Call once, on the common setup, only with Vampirism loaded. */
    public static void register() {
        SkillPointProviders.register(POINTS_ID, new ISkillPointProvider() {
            @Override
            public int getSkillPoints(IFactionPlayer<?> fp) {
                if (fp.getFaction() != VReference.VAMPIRE_FACTION) {
                    return 0;
                }
                Player p = fp.getRepresentingPlayer();
                return eligible(p) ? VampireTaskRules.pool(VampireSideRules.points(income(p), VampireSideRules.SHARE), p.getData(ModAttachments.VAMPIRE_TASK_POINTS)) : 0;
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent e) -> {
            if (e.getEntity() instanceof ServerPlayer sp) {
                sync(sp);
            }
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> {
            if (e.getEntity() instanceof ServerPlayer sp && sp.tickCount % CHECK_EVERY_TICKS == 0) {
                sync(sp);
            }
        });
        NeoForge.EVENT_BUS.addListener(VampireSide::onAltar);
    }

    /** R606: the vampire side level of a hybrid type, 0 to 14; 0 for anyone else. Worked out from the two saved counts, on either side. */
    public static int level(Player p) {
        return eligible(p) ? VampireSideRules.level(p.getData(ModAttachments.VAMPIRE_ALTAR_RITUALS), p.getData(ModAttachments.VAMPIRE_TASK_POINTS)) : 0;
    }

    /**
     * R607: a hybrid type at Vampirism's Altar of Inspiration. Vampirism's ritual would join the vampire faction, so the click is ours: with a hand that holds no fluid
     * item (a blood bottle still fills the altar, Vampirism's own way) one ritual takes the blood a level asks and raises the side level by one.
     */
    private static void onAltar(PlayerInteractEvent.RightClickBlock e) {
        if (e.getHand() != InteractionHand.MAIN_HAND || !(e.getEntity() instanceof ServerPlayer p) || !eligible(p)
                || !ALTAR.equals(BuiltInRegistries.BLOCK.getKey(e.getLevel().getBlockState(e.getPos()).getBlock()))
                || !p.getMainHandItem().isEmpty() && FluidUtil.getFluidHandler(p.getMainHandItem()).isPresent()) {
            return;
        }
        e.setCanceled(true);
        e.setCancellationResult(InteractionResult.SUCCESS);
        ritual(p, e.getLevel(), e.getPos());
    }

    /** One ritual of the altar for the side level; the reply is an action bar line. Returns whether the level rose. */
    public static boolean ritual(ServerPlayer p, Level level, BlockPos pos) {
        int side = level(p);
        if (!VampireSideRules.altarCanRaise(side)) {
            p.displayClientMessage(Component.translatable("supernaturalbloodlines.supernatural.vampireside.altar.top"), true);
            return false;
        }
        FluidTank tank = tank(level.getBlockEntity(pos));
        int need = VampireSideRules.altarBloodMb(side);
        if (tank == null || tank.getFluidAmount() + 99 < need) { // Vampirism's own rounding: 99 mB short still counts
            p.displayClientMessage(Component.translatable("text.vampirism.not_enough_blood"), true);
            return false;
        }
        int left = Math.max(0, tank.getFluidAmount() - need);
        tank.setFluid(left == 0 ? FluidStack.EMPTY : new FluidStack(tank.getFluid().getFluid(), left));
        level.getBlockEntity(pos).setChanged();
        p.setData(ModAttachments.VAMPIRE_ALTAR_RITUALS, p.getData(ModAttachments.VAMPIRE_ALTAR_RITUALS) + 1);
        level.playSound(null, pos, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 1f, 1f);
        p.displayClientMessage(Component.translatable("supernaturalbloodlines.supernatural.vampireside.altar.raised", level(p)), true);
        TaskTracker.recheck(p);
        return true;
    }

    /** The altar's blood tank: {@code getTank()} of Vampirism's block entity, which is not in the API jar. */
    private static FluidTank tank(BlockEntity be) {
        try {
            return be != null && be.getClass().getMethod("getTank").invoke(be) instanceof FluidTank t ? t : null;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            LOG.warn("Could not read the Altar of Inspiration's blood: {}", ex.toString());
            return null;
        }
    }

    private static boolean inVampireFaction(Player p) {
        return VampirismAPI.factionPlayerHandler(p).getCurrentFaction() == VReference.VAMPIRE_FACTION;
    }

    /** A hybrid type outside the vampire faction (R520). Works on either side. */
    public static boolean eligible(Player p) {
        return VampireSideRules.eligible(PlayerRaces.of(p).get(0), inVampireFaction(p));
    }

    /** What the player's current faction handler earns from Vampirism's own providers (its level), which the vampire pool takes a share of. */
    private static int income(Player p) {
        return VampirismAPI.factionPlayerHandler(p).getCurrentFactionPlayer()
                .map(fp -> SkillPointProviders.MODIFIERS_VIEW.values().stream().mapToInt(prov -> prov.getSkillPoints(fp)).sum()).orElse(0);
    }

    public static ISkillHandler<IVampirePlayer> handler(Player p) {
        return VampirismAPI.vampirePlayer(p).getSkillHandler();
    }

    private static ISkill<?> skill(ResourceLocation id) {
        return VampirismRegistries.SKILL.get().getOptional(id).orElse(null);
    }

    /** Whether the unlock hook takes this click over: a vampire skill from a player whose current faction is not the vampires (R520). */
    public static boolean claims(Player p, ResourceLocation skillId) {
        ISkill<?> skill = skill(skillId);
        return skill != null && VampireSideRules.claims(skill.getFaction().filter(f -> f == VReference.VAMPIRE_FACTION).isPresent(), inVampireFaction(p));
    }

    /** Keeps the vampire handler right: the level tree unlocked for a hybrid type, everything taken back from a player who has no right to it (R523). */
    public static void sync(ServerPlayer p) {
        ISkillHandler<IVampirePlayer> handler = handler(p);
        boolean eligible = eligible(p);
        if (eligible) {
            VampireTasks.recount(p);
            Holder<ISkillTree> tree = tree(p);
            if (tree != null && !handler.unlockedSkillTrees().contains(tree)) {
                handler.updateUnlockedSkillTrees(List.of(tree));
                pushToOwner(p);
            }
        } else if (VampireSideRules.shouldClear(false, inVampireFaction(p), !handler.unlockedSkillTrees().isEmpty())) {
            handler.reset();
            pushToOwner(p);
        }
        if (!eligible && !inVampireFaction(p) && p.getData(ModAttachments.VAMPIRE_ALTAR_RITUALS) != 0) {
            p.setData(ModAttachments.VAMPIRE_ALTAR_RITUALS, 0); // R606: the side level goes with the hybrid kind
        }
    }

    private static Holder<ISkillTree> tree(Player p) {
        ResourceKey<ISkillTree> key = ResourceKey.create(VampirismRegistries.Keys.SKILL_TREE, ResourceLocation.parse(VampireSideRules.TREE));
        return p.level().registryAccess().registryOrThrow(VampirismRegistries.Keys.SKILL_TREE).getHolder(key).orElse(null);
    }

    /** The unlock the hook hands over (R520): Vampirism's own handler decides points, parents and exclusions; only the pool and the action rule are ours. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Outcome unlock(ServerPlayer p, ResourceLocation skillId) {
        ISkill skill = skill(skillId);
        if (skill == null) {
            return refused(p, "modskill", "unknown_skill");
        }
        if (!eligible(p)) {
            return refused(p, "vampireside", "not_hybrid");
        }
        if (ShowLocks.skillLocked(skillId.toString())) { // R561: the hybrid's vampire side obeys the same locks
            return refused(p, "modskill", "show_locked");
        }
        sync(p);
        ISkillHandler handler = handler(p);
        String result = ShowAccurateSkills.adjust(handler, skill, handler.canSkillBeEnabled(skill).name(), () -> ShowAccurateSkills.pathOf(p.level(), handler, skillId.toString()));
        if (!"OK".equals(result)) {
            return refused(p, "modskill", result.toLowerCase(Locale.ROOT));
        }
        handler.enableSkill(skill);
        pushToOwner(p);
        p.sendSystemMessage(Component.translatable("supernaturalbloodlines.supernatural.modskill.unlocked", skill.getName()));
        return new Outcome(null);
    }

    private static Outcome refused(ServerPlayer p, String group, String reason) {
        p.sendSystemMessage(Component.translatable("supernaturalbloodlines.supernatural." + group + ".refuse." + reason));
        return new Outcome(reason);
    }

    /** Vampirism syncs a handler only where it changed it itself; {@code FactionBasePlayer.sync(boolean)} is public but not in the API jar. */
    public static void pushToOwner(ServerPlayer p) {
        try {
            Object vampire = VampirismAPI.vampirePlayer(p);
            Method m = syncMethod;
            if (m == null) {
                m = vampire.getClass().getMethod("sync", boolean.class);
                syncMethod = m;
            }
            m.invoke(vampire, false);
        } catch (ReflectiveOperationException | RuntimeException e) {
            LOG.warn("Could not send the vampire skill handler of {} to its owner: {}", p.getGameProfile().getName(), e.toString());
        }
    }
}
