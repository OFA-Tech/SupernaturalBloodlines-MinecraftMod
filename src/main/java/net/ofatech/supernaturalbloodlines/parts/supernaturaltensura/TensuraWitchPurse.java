package net.ofatech.supernaturalbloodlines.parts.supernaturaltensura;

import io.github.manasmods.tensura.registry.attribute.TensuraAttributes;
import io.github.manasmods.tensura.storage.TensuraStorages;
import io.github.manasmods.tensura.storage.ep.IExistence;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.ofatech.supernaturalbloodlines.core.witch.SpellCatalogue;
import net.ofatech.supernaturalbloodlines.shared.spell.WitchPurse;

/** R782, R784: Tensura pays for a witch's spells in magicule, at its own magic cost multiplier, and its element boost raises the spell's power. Only with Tensura. */
public final class TensuraWitchPurse implements WitchPurse.Magicule {
    private TensuraWitchPurse() {
    }

    public static void register() {
        WitchPurse.set(new TensuraWitchPurse());
    }

    private static IExistence existence(ServerPlayer p) {
        try {
            return TensuraStorages.getExistenceFrom(p);
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    @Override
    public boolean haveStorage(ServerPlayer p) {
        return existence(p) != null;
    }

    @Override
    public double have(ServerPlayer p) {
        IExistence e = existence(p);
        return e == null ? 0.0 : e.getMagicule();
    }

    @Override
    public void take(ServerPlayer p, double amount) {
        IExistence e = existence(p);
        if (e != null && amount > 0) {
            e.setMagicule(Math.max(0.0, e.getMagicule() - amount));
            e.markDirty();
        }
    }

    @Override
    public double costMultiplier(ServerPlayer p) {
        return Math.max(0.0, p.getAttributeValue(TensuraAttributes.MAGIC_COST_MULTIPLIER));
    }

    @Override
    public double boost(ServerPlayer p, SpellCatalogue.Element element) {
        Holder<Attribute> a = switch (element) {
            case FLAME -> TensuraAttributes.FLAME_BOOST;
            case EARTH -> TensuraAttributes.EARTH_BOOST;
            case WIND -> TensuraAttributes.WIND_BOOST;
            case LIGHTNING -> TensuraAttributes.LIGHTNING_BOOST;
            case NONE -> null;
        };
        return a == null ? 1.0 : Math.max(0.0, p.getAttributeValue(a));
    }
}
