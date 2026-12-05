package net.ofatech.supernaturalbloodlines.parts.enchantedtensura.spirit;

import io.github.manasmods.tensura.entity.monster.SylphideEntity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.Level;

/** The Greater Light Spirit: Sylphide's body, brain and stats (the same model, recoloured), a creature of its own for the Rite of Elemental Communion. */
public final class LightSpiritEntity extends SylphideEntity {
    public LightSpiritEntity(EntityType<? extends SylphideEntity> type, Level level) {
        super(type, level);
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        return SpiritEntities.sizeOf("tensura:sylphide", super.getDefaultDimensions(pose), getScale());
    }
}
