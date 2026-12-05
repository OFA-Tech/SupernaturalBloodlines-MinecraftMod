package net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit;

import io.github.manasmods.tensura.entity.monster.UndineEntity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;

/** The Greater Darkness Spirit: Undine's body, brain and stats (the same model, recoloured), a creature of its own for the Rite of Elemental Communion. */
public final class DarknessSpiritEntity extends UndineEntity {
    public DarknessSpiritEntity(EntityType<? extends UndineEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return SpiritEntities.sizeOf("tensura:undine", super.getDefaultDimensions(pose), getScale());
    }
}
