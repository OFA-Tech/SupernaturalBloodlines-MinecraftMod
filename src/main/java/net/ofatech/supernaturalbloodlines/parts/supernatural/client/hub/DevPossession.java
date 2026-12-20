package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub;

import io.github.manasmods.tensura.ability.skill.intrinsic.PossessionSkill;
import io.github.manasmods.tensura.registry.skill.IntrinsicSkills;
import io.github.manasmods.tensura.storage.TensuraStorages;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.ofatech.supernaturalbloodlines.core.raceform.PossessedBody;
import net.ofatech.supernaturalbloodlines.parts.raceforms.routes.PossessionBodies;
import net.ofatech.supernaturalbloodlines.shared.raceform.RaceFormSaved;

/** Development only: DevScene's {@code possess_} and {@code release} flags, through Tensura's real Possession (server thread). */
final class DevPossession {
    private DevPossession() {
    }

    static void apply(ServerPlayer p, String type, boolean release) {
        var existence = TensuraStorages.getExistenceFrom(p);
        var skill = IntrinsicSkills.POSSESSION.get().createDefaultInstance();
        if (release) {
            PossessionSkill.turnSpiritual(skill, p, existence, 100);
        } else if (type != null) {
            var made = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(type)).create(p.serverLevel());
            if (!(made instanceof LivingEntity target)) {
                return;
            }
            target.moveTo(p.getX(), p.getY(), p.getZ() + 2, 0, 0);
            if (target instanceof net.minecraft.world.entity.Mob mob) {
                mob.finalizeSpawn(p.serverLevel(), p.serverLevel().getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.COMMAND, null);
                mob.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                if (type.equals("minecraft:zombie")) {
                    mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.GOLDEN_HELMET));
                }
            }
            p.serverLevel().addFreshEntity(target);
            existence.setSpiritualForm(true);
            PossessionSkill.possess(skill, p, existence, target, 1.0, 1.0);
        } else {
            p.setData(RaceFormSaved.POSSESSED, PossessedBody.NONE);
            p.refreshDimensions();
        }
        PossessionBodies.settle(p);
    }
}
