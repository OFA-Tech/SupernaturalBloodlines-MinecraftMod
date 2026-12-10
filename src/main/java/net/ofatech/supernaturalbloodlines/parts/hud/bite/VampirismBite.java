package net.ofatech.supernaturalbloodlines.parts.hud.bite;

import de.teamlapen.vampirism.api.VampirismAPI;
import de.teamlapen.vampirism.api.entity.factions.IPlayableFaction;
import de.teamlapen.vampirism.api.entity.player.vampire.IVampirePlayer;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.player.Player;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.attachment.MobBloodStorage;
import net.ofatech.supernaturalbloodlines.core.attachment.ModAttachments;
import net.ofatech.supernaturalbloodlines.shared.vampirism.BloodlessPlayers;

/**
 * Everything the Bite action asks of Vampirism. Touched only after {@code ModList.isLoaded("vampirism")}. Vampirism's feeding start
 * ({@code VampirePlayer.biteEntity(int)}) and end ({@code endFeeding(boolean)}) are public, but only in the full jar, and the compile
 * classpath has the API jar: they are called through {@link MethodHandles#publicLookup()} on the runtime class, looked up once.
 */
final class VampirismBite {
 static final ResourceLocation VAMPIRE = ResourceLocation.parse("vampirism:vampire");
 static final ResourceLocation WEREWOLF = ResourceLocation.parse("werewolves:werewolf");
 private static final ResourceLocation BAT = ResourceLocation.parse("vampirism:bat");

 private static boolean lookedUp;
 private static MethodHandle bite;
 private static MethodHandle end;

 private VampirismBite() {
 }

 /** The faction of any creature (a player, a Vampirism or Werewolves mob), or null. */
 static ResourceLocation factionOf(net.minecraft.world.entity.Entity e) {
  var f = VampirismAPI.factionRegistry().getFaction(e);
  return f == null ? null : f.getID();
 }

 /**
  * How far a hunter has risen, for what their blood carries: 3 for an advanced hunter, 2 for a basic hunter at half its levels or more, 1 for the rest
  * (a new hunter, a trainer, a task master).
  */
 static int hunterRank(LivingEntity hunter) {
  if (hunter.getType().is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ENTITY_TYPE, ResourceLocation.parse("vampirism:advanced_hunter")))) {
   return 3;
  }
  if (hunter instanceof de.teamlapen.vampirism.api.difficulty.IAdjustableLevel l && l.getMaxEntityLevel() > 0 && l.getEntityLevel() * 2 >= l.getMaxEntityLevel()) {
   return 2;
  }
  return 1;
 }

 /** A Vampirism vampire player who can take more blood. */
 static boolean wantsBlood(ServerPlayer p) {
  return VampirismAPI.vampirePlayer(p).wantsBlood();
 }

 static ResourceLocation factionId(net.minecraft.world.entity.player.Player p) {
 IPlayableFaction<?> f = VampirismAPI.factionPlayerHandler(p).getCurrentFaction();
 return f == null ? null : f.getID();
 }

  /** Vampirism's blood of this creature, when Vampirism keeps a pool for it (its entity_blood data map gave it some); empty for a vampire or werewolf mob. */
  private static java.util.Optional<de.teamlapen.vampirism.api.entity.IExtendedCreatureVampirism> pool(LivingEntity target) {
      return target instanceof PathfinderMob mob ? VampirismAPI.getExtendedCreatureVampirism(mob).filter(c -> c.getMaxBlood() > 0) : java.util.Optional.empty();
  }

  /**
   * The blood a bite can take, by Vampirism's own values: a mob's {@code ExtendedCreature} blood (from the {@code entity_blood} data map); a
   * Vampirism vampire player's blood stats; for a player who is not a vampire (vampire level 0), their <b>food level</b>, which is what Vampirism's
   * own {@code VampirePlayer.onBite} takes from such a victim (its blood stats are not used below level 1). A bloodless race has none. A creature
   * Vampirism keeps no blood for (a vampire or werewolf mob) uses the attached {@link MobBloodStorage}.
   */
  static int blood(LivingEntity target) {
      if (target instanceof Player player) {
          if (BloodlessPlayers.test(player)) {
              return 0;
          }
          IVampirePlayer vampire = VampirismAPI.vampirePlayer(player);
          return vampire.getLevel() > 0 ? vampire.getBloodStats().getBloodLevel() : player.getFoodData().getFoodLevel();
      }
      var c = pool(target);
      return c.isPresent() ? Math.max(0, c.get().getBlood()) : target.getData(ModAttachments.MOB_BLOOD.get()).blood();
  }

  /** How full the victim is, 0 to 1, as the client sees it (Vampirism syncs a mob's blood, we sync our store; a player's food is not synced, so a player counts as full). */
  static float relative(LivingEntity target) {
      if (target instanceof Player player) {
          return BloodlessPlayers.test(player) ? 0f : 1f;
      }
      var c = pool(target);
      if (c.isPresent()) {
          return c.get().getBlood() <= 0 ? 0f : c.get().getBloodLevelRelative();
      }
      MobBloodStorage store = target.getData(ModAttachments.MOB_BLOOD.get());
      return store.maxBlood() > 0 ? store.blood() / (float) store.maxBlood() : 1f;
  }

  /** Takes up to {@code amount} blood from the victim, from the same place {@link #blood} reads. The blood taken. */
  static int drain(LivingEntity target, int amount) {
      int take = Math.min(amount, blood(target));
      if (take <= 0) {
          return 0;
      }
      if (target instanceof Player player) {
          IVampirePlayer vampire = VampirismAPI.vampirePlayer(player);
          if (vampire.getLevel() > 0) {
              vampire.useBlood(take, true);
          } else {
              player.getFoodData().setFoodLevel(player.getFoodData().getFoodLevel() - take);
          }
          return take;
      }
      var c = pool(target);
      if (c.isPresent()) {
          c.get().setBlood(c.get().getBlood() - take);
          linked((PathfinderMob) target, c.get());
          return take;
      }
      // a creature Vampirism keeps no blood for: our store is its only pool, kept the same way (synced, bled dry it dies of blood loss)
      MobBloodStorage storage = target.getData(ModAttachments.MOB_BLOOD.get());
      target.setData(ModAttachments.MOB_BLOOD.get(), storage.drain(take));
      net.ofatech.supernaturalbloodlines.parts.hud.net.MobBloodPayload.send(target);
      if (storage.blood() - take <= 0) {
          bloodLoss(target);
      }
      return take;
  }

  /** The victim's blood is in our store (a vampire or werewolf mob), not Vampirism's. */
  static boolean ourStore(LivingEntity target) {
      return !(target instanceof Player) && pool(target).isEmpty() && target.getData(ModAttachments.MOB_BLOOD.get()).maxBlood() > 0;
  }

  /**
   * What Vampirism's own ExtendedCreature.onBite does after it lowers the blood, so a drink of ours reads the same everywhere: the new level is synced to
   * clients (its setBlood does not sync, so the fang crosshair would stay full), and a creature bled dry dies of Vampirism's blood_loss.
   */
  private static void linked(PathfinderMob mob, de.teamlapen.vampirism.api.entity.IExtendedCreatureVampirism c) {
      try {
          c.getClass().getMethod("sync").invoke(c);
      } catch (ReflectiveOperationException | RuntimeException e) {
          SupernaturalBloodlines.LOGGER.debug("Vampirism creature blood sync failed", e);
      }
      if (c.getBlood() == 0) {
          bloodLoss(mob);
      }
  }

  /**
   * One sip from a creature Vampirism keeps blood for, by Vampirism's own {@code onBite}: it takes what a vampire's sip takes, syncs the level (the fang
   * crosshair), marks the drinker as the attacker and kills a creature drunk dry with blood loss. The blood taken, or -1 when Vampirism keeps none for it.
   */
  static int sip(ServerPlayer p, LivingEntity target) {
      var c = pool(target);
      if (c.isEmpty() || c.get().getBlood() <= 0) {
          return -1;
      }
      return c.get().onBite(VampirismAPI.vampirePlayer(p));
  }

  /** A bite that hurts without pushing the victim away (a hit's knockback would carry it out of reach). */
  static boolean hurtInPlace(LivingEntity target, net.minecraft.world.damagesource.DamageSource source, float amount) {
      var motion = target.getDeltaMovement();
      boolean hit = target.hurt(source, amount);
      target.setDeltaMovement(motion);
      target.hurtMarked = true;
      return hit;
  }

  /** Vampirism's own flying-blood particles from the victim into the drinker, as its feeding shows; dust when that class is not found. */
  static void flyingBlood(ServerPlayer p, LivingEntity target) {
      net.minecraft.core.particles.ParticleOptions blood;
      try {
          blood = (net.minecraft.core.particles.ParticleOptions) Class.forName("de.teamlapen.vampirism.particle.FlyingBloodEntityParticleOptions")
                  .getConstructor(int.class, boolean.class).newInstance(p.getId(), true);
      } catch (ReflectiveOperationException | LinkageError | ClassCastException e) {
          blood = new net.minecraft.core.particles.DustParticleOptions(new org.joml.Vector3f(0.6f, 0f, 0f), 1f);
      }
      p.serverLevel().sendParticles(blood, target.getX(), target.getY() + target.getEyeHeight() / 2, target.getZ(), 10, 0.1, 0.1, 0.1, 0);
  }

  /** Vampirism's death of a creature drunk dry. */
  static void bloodLoss(LivingEntity mob) {
      mob.level().registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
              .getHolder(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, ResourceLocation.parse("vampirism:blood_loss")))
              .ifPresent(type -> mob.hurt(new net.minecraft.world.damagesource.DamageSource(type), 1000f));
  }

  /** Vampirism marks the victim's blood poisonous (a witch, a poisoned creature): a drinker of it is poisoned as a vampire would be. */
  static boolean poisonous(LivingEntity target) {
      return pool(target).map(c -> c.hasPoisonousBlood()).orElse(false);
  }

  /**
   * A Vampirism vampire player drinks {@code amount} from a creature of our store, through Vampirism's own drink (its event, so the Augustine diet and
   * every other drink rule apply) at {@code saturation}.
   */
  static void drinkInto(ServerPlayer p, LivingEntity source, int amount, float saturation) {
      VampirismAPI.vampirePlayer(p).drinkBlood(amount, saturation, new de.teamlapen.vampirism.api.entity.player.vampire.IDrinkBloodContext() {
          @Override
          public java.util.Optional<LivingEntity> getEntity() {
              return java.util.Optional.of(source);
          }

          @Override
          public java.util.Optional<net.minecraft.world.item.ItemStack> getStack() {
              return java.util.Optional.empty();
          }

          @Override
          public java.util.Optional<net.minecraft.world.level.block.state.BlockState> getBlockState() {
              return java.util.Optional.empty();
          }

          @Override
          public java.util.Optional<net.minecraft.core.BlockPos> getBlockPos() {
              return java.util.Optional.empty();
          }
      });
  }

 /** Starts Vampirism's own feeding. Null when it started, else the refusal's lang key. */
 static String start(ServerPlayer p, LivingEntity target) {
 IVampirePlayer vampire = VampirismAPI.vampirePlayer(p);
 if (vampire.getLevel() == 0 || vampire.determineBiteType(target) == IVampirePlayer.BITE_TYPE.NONE) {
 return BiteService.KEY + "cannot_bite_target";
 }
 // biteEntity ignores these without a word, and Vampirism has no public feeding state to read afterwards, so refuse them here
 if (vampire.isDBNO() || vampire.getActionHandler().isActionActive(BAT)) {
 return BiteService.KEY + "cannot_bite";
 }
 lookup(vampire);
 if (bite == null) {
 return BiteService.KEY + "unavailable";
 }
 try {
 bite.invoke(vampire, target.getId());
 } catch (Throwable t) {
 SupernaturalBloodlines.LOGGER.warn("Bite: Vampirism's biteEntity failed", t);
 return BiteService.KEY + "unavailable";
 }
 return null;
 }

 static void end(ServerPlayer p) {
 IVampirePlayer vampire = VampirismAPI.vampirePlayer(p);
 lookup(vampire);
 if (end == null) {
 return;
 }
 try {
 end.invoke(vampire, true);
 } catch (Throwable t) {
 SupernaturalBloodlines.LOGGER.warn("Bite: Vampirism's endFeeding failed", t);
 }
 }

 private static synchronized void lookup(IVampirePlayer vampire) {
 if (lookedUp) {
 return;
 }
 lookedUp = true;
 try {
 MethodHandles.Lookup l = MethodHandles.publicLookup();
 bite = l.findVirtual(vampire.getClass(), "biteEntity", MethodType.methodType(void.class, int.class));
 end = l.findVirtual(vampire.getClass(), "endFeeding", MethodType.methodType(void.class, boolean.class));
 } catch (ReflectiveOperationException e) {
 bite = null;
 end = null;
 SupernaturalBloodlines.LOGGER.warn("Bite: Vampirism's feeding methods are not there ({}); the Bite action cannot drink", e.toString());
 }
 }
}