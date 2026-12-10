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

 static ResourceLocation factionId(net.minecraft.world.entity.player.Player p) {
 IPlayableFaction<?> f = VampirismAPI.factionPlayerHandler(p).getCurrentFaction();
 return f == null ? null : f.getID();
 }

 /**
 * The blood a bite can take, by Vampirism's own values: a mob's {@code ExtendedCreature} blood (from the {@code entity_blood} data map); a
 * Vampirism vampire player's blood stats; for a player who is not a vampire (vampire level 0), their <b>food level</b>, which is what Vampirism's
 * own {@code VampirePlayer.onBite} takes from such a victim (its blood stats are not used below level 1). A bloodless race has none. A vampire
 * mob and a converted creature have none. For other LivingEntities (e.g., Tensura mobs), uses the attached {@link MobBloodStorage}.
 */
 static int blood(LivingEntity target) {
 if (target instanceof Player player) {
 if (BloodlessPlayers.test(player)) {
 return 0;
 }
 IVampirePlayer vampire = VampirismAPI.vampirePlayer(player);
 return vampire.getLevel() > 0 ? vampire.getBloodStats().getBloodLevel() : player.getFoodData().getFoodLevel();
 }
 if (target instanceof PathfinderMob mob) {
 var ext = VampirismAPI.getExtendedCreatureVampirism(mob);
 if (ext.isPresent()) {
 return ext.get().getBlood();
 }
 }
 // Fallback for other mobs (Tensura, etc.) using our attachment
 MobBloodStorage storage = target.getData(ModAttachments.MOB_BLOOD.get());
 return storage != null ? storage.blood() : 0;
 }

 /** How full the victim is, 0 to 1, as the client sees it (Vampirism syncs a mob's blood; a player's food is not synced, so a player counts as full). */
 static float relative(LivingEntity target) {
  if (target instanceof Player player) {
   return BloodlessPlayers.test(player) ? 0f : 1f;
  }
  if (target instanceof PathfinderMob mob) {
   var ext = VampirismAPI.getExtendedCreatureVampirism(mob);
   if (ext.isPresent()) {
    return ext.get().getBlood() <= 0 ? 0f : ext.get().getBloodLevelRelative();
   }
  }
  MobBloodStorage store = target.getData(ModAttachments.MOB_BLOOD.get());
  return store.maxBlood() > 0 ? store.blood() / (float) store.maxBlood() : 1f;
 }

 /** Takes up to {@code amount} blood from the victim, from the same place {@link #blood} reads. */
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
 } else if (target instanceof PathfinderMob mob && VampirismAPI.getExtendedCreatureVampirism(mob).isPresent()) {
 var c = VampirismAPI.getExtendedCreatureVampirism(mob).get();
 c.setBlood(c.getBlood() - take);
 linked(mob, c);
 } else {
 // a creature Vampirism keeps no blood for: our store is its only pool, kept the same way (synced, bled dry it dies of blood loss)
 MobBloodStorage storage = target.getData(ModAttachments.MOB_BLOOD.get());
 target.setData(ModAttachments.MOB_BLOOD.get(), storage.drain(take));
 net.ofatech.supernaturalbloodlines.parts.hud.net.MobBloodPayload.send(target);
 if (storage.blood() - take <= 0) {
  bloodLoss(target);
 }
 }
  return take;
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
 if (!(target instanceof PathfinderMob mob)) {
  return -1;
 }
 var ext = VampirismAPI.getExtendedCreatureVampirism(mob);
 if (ext.isEmpty() || ext.get().getBlood() <= 0) {
  return -1;
 }
 return ext.get().onBite(VampirismAPI.vampirePlayer(p));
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
     return target instanceof PathfinderMob mob && VampirismAPI.getExtendedCreatureVampirism(mob).map(c -> c.hasPoisonousBlood()).orElse(false);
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