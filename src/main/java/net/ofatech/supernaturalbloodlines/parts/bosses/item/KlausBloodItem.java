package net.ofatech.supernaturalbloodlines.parts.bosses.item;

import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;
import net.ofatech.supernaturalbloodlines.parts.species.item.BloodMigration;
import net.ofatech.supernaturalbloodlines.parts.species.item.LegacyBloodItem;

/**
 * Klaus's Blood (R164, R367): a legacy item. Klaus now drops Vampire Blood sealed with him (the bosses part needs the species part), and an old Klaus's Blood
 * turns into one the first time it is touched; until then drinking it runs the same table as that bottle, with Klaus as the source (an Original hybrid's: it
 * starts the hybrid transition under either setting and cures werewolf venom, and with his line dead it only cures). It has no tooltip (R363).
 */
public final class KlausBloodItem extends LegacyBloodItem {
    public KlausBloodItem(Properties properties) {
        super(properties);
    }

    @Override
    protected BloodSource unsealedSource() {
        return BloodMigration.KLAUS;
    }
}