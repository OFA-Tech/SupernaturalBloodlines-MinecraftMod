package net.ofatech.supernaturalbloodlines.core.attachment;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.bloodline.BloodlineState;
import net.ofatech.supernaturalbloodlines.core.hud.Loadout;
import net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalState;

public final class ModAttachments {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, SupernaturalBloodlines.MODID);

    /** Kept on death; the rules decide what a death resets (the DIED event). */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<BloodlineState>> BLOODLINE =
            ATTACHMENTS.register("bloodline", () -> AttachmentType.builder(() -> BloodlineState.NONE)
                    .serialize(BloodlineState.CODEC)
                    .copyOnDeath()
                    .build());

    /** Ladder progress, skill points and skills (plan 12); kept on death, a rung is never lost. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<SupernaturalState>> SUPERNATURAL =
            ATTACHMENTS.register("supernatural", () -> AttachmentType.builder(() -> SupernaturalState.NONE)
                    .serialize(SupernaturalState.CODEC)
                    .copyOnDeath()
                    .build());

    /**
     * A villager's doppelgänger roll (plan 12b, R14a); saved with the entity and rolled once, so a reload never rolls again.
     * {@code copyOnDeath} is also what makes NeoForge copy it when a mob converts (villager to zombie villager and cured back).
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<DoppelgangerRoll>> DOPPELGANGER_VILLAGER =
            ATTACHMENTS.register("doppelganger_villager", () -> AttachmentType.builder(() -> DoppelgangerRoll.NONE)
                    .serialize(DoppelgangerRoll.CODEC)
                    .copyOnDeath()
                    .build());

    /** The six Supernatural-mode slots of the ability HUD (plan 13); kept on death, and never put back to the default once the player changed it. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Loadout>> HUD_LOADOUT =
            ATTACHMENTS.register("hud_loadout", () -> AttachmentType.builder(() -> Loadout.DEFAULT)
                    .serialize(Loadout.CODEC)
                    .copyOnDeath()
                    .build());

    /** The mode the wheel last chose for a power that is in no Tensura slot (a slot keeps its own mode); kept on death. Skill id to mode index. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<java.util.Map<net.minecraft.resources.ResourceLocation, Integer>>> WHEEL_MODES =
            ATTACHMENTS.register("wheel_modes", () -> AttachmentType.<java.util.Map<net.minecraft.resources.ResourceLocation, Integer>>builder(() -> java.util.Map.of())
                    .serialize(com.mojang.serialization.Codec.unboundedMap(net.minecraft.resources.ResourceLocation.CODEC, com.mojang.serialization.Codec.INT))
                    .copyOnDeath()
                    .build());

    /** The shared clock of the wheel's groups (which side of a duplicated power is on, and the cooldown they share): rule C. Game time, so a relog keeps it; kept on death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<net.ofatech.supernaturalbloodlines.core.wheel.overlap.GroupClock>> WHEEL_CLOCK =
            ATTACHMENTS.register("wheel_clock", () -> AttachmentType.builder(net.ofatech.supernaturalbloodlines.core.wheel.overlap.GroupClock::idle)
                    .serialize(net.ofatech.supernaturalbloodlines.core.wheel.overlap.GroupClock.CODEC)
                    .copyOnDeath()
                    .build());

    /** The Tensura race last given its kind (R352): the login pass maps a race once, so a cure after it is never undone at a later login. Empty: none. Kept on death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<String>> RACE_MAP_LAST =
            ATTACHMENTS.register("race_map_last", () -> AttachmentType.<String>builder(() -> "").serialize(com.mojang.serialization.Codec.STRING).copyOnDeath().build());

    /** The Tensura race this mod replaced (a werewolf's Beastfolk line), put back on a cure (plan 13d); kept on death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<RaceMemory>> RACE_MEMORY =
            ATTACHMENTS.register("race_memory", () -> AttachmentType.builder(() -> RaceMemory.NONE)
                    .serialize(RaceMemory.CODEC)
                    .copyOnDeath()
                    .build());

    /**
     * Until which game time the Rite of Cloaking hides this player from the compass and the hunters' sense (R172); not kept on death: a death ends the cloak.
     * Synced to the clients that track the player so a minimap radar can leave a cloaked player out (R640).
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Long>> CLOAK_UNTIL =
            ATTACHMENTS.register("cloak_until", () -> AttachmentType.builder(() -> 0L).serialize(com.mojang.serialization.Codec.LONG)
                    .sync(net.minecraft.network.codec.ByteBufCodecs.VAR_LONG).build());

    /** Blood storage for non-player mobs that Vampirism can drain from (e.g., Tensura mobs). Based on max health. Not kept on death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<MobBloodStorage>> MOB_BLOOD =
            ATTACHMENTS.register("mob_blood", () -> AttachmentType.builder(() -> MobBloodStorage.NONE)
                    .serialize(MobBloodStorage.CODEC)
                    .build());

    /**
     * R563: the Vampirism and Werewolves skills {@code show_accurate_skills} suspended for this player, as {@code <faction id>|<skill id>}; they are given back free when the
     * setting is off. Kept on death (the skills themselves are, so the list must be).
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<java.util.List<String>>> SHOW_SUSPENDED =
            ATTACHMENTS.register("show_suspended", () -> AttachmentType.<java.util.List<String>>builder(() -> java.util.List.of())
                    .serialize(com.mojang.serialization.Codec.STRING.listOf(), l -> !l.isEmpty())
                    .copyOnDeath()
                    .build());

    /**
     * R601: the extra vampire skill points a hybrid type earned by completing Vampirism's vampire tasks (one for each different task). Kept on death, saved, and synced because
     * Vampirism's task manager exists only on the server and the skill screen adds up the pool on the client too.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> VAMPIRE_TASK_POINTS =
            ATTACHMENTS.register("vampire_task_points", () -> AttachmentType.<Integer>builder(() -> 0)
                    .serialize(com.mojang.serialization.Codec.INT, v -> v != 0)
                    .copyOnDeath()
                    .sync(net.minecraft.network.codec.ByteBufCodecs.VAR_INT)
                    .build());

    /**
     * R606: the rituals a hybrid type did at Vampirism's Altar of Inspiration for its vampire side level (one level each). Kept on death, saved, and synced for the hub
     * and the ladder's side-level step; the level itself is worked out from this and {@link #VAMPIRE_TASK_POINTS} (VampireSideRules.level), so the two cannot drift.
     */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Integer>> VAMPIRE_ALTAR_RITUALS =
            ATTACHMENTS.register("vampire_altar_rituals", () -> AttachmentType.<Integer>builder(() -> 0)
                    .serialize(com.mojang.serialization.Codec.INT, v -> v != 0)
                    .copyOnDeath()
                    .sync(net.minecraft.network.codec.ByteBufCodecs.VAR_INT)
                    .build());

    /** The powers a restart sealed (R590): kept on death, synced to the owner. Registered with or without the mods so a sealed list is never dropped. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<net.ofatech.supernaturalbloodlines.core.restart.SealedState>> RESTART_SEALED =
            ATTACHMENTS.register("restart_sealed", () -> AttachmentType.builder(() -> net.ofatech.supernaturalbloodlines.core.restart.SealedState.NONE)
                    .serialize(net.ofatech.supernaturalbloodlines.core.restart.SealedState.CODEC, s -> !s.isEmpty() || s.ep() > 0)
                    .copyOnDeath()
                    .build());

    /** R781, R783: a witch's mana and spell casts (mastery); kept on death, registered with the part on or off so a switched-off part keeps it. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<net.ofatech.supernaturalbloodlines.core.witch.WitchMagic>> WITCH_MAGIC =
            ATTACHMENTS.register("witch_magic", () -> AttachmentType.builder(() -> net.ofatech.supernaturalbloodlines.core.witch.WitchMagic.NONE)
                    .serialize(net.ofatech.supernaturalbloodlines.core.witch.WitchMagic.CODEC, m -> !m.equals(net.ofatech.supernaturalbloodlines.core.witch.WitchMagic.NONE))
                    .copyOnDeath()
                    .build());

    private ModAttachments() {
    }

    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
    }
}
