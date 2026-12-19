package net.ofatech.supernaturalbloodlines.mixin.raceforms;

import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;

/** Lets the race forms plugin guard Werewolves' already-merged first-person hook. */
@Mixin(value = PlayerRenderer.class, priority = 900)
public abstract class WerewolfHandMixin {
}
