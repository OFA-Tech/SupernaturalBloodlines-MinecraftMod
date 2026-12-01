package net.ofatech.supernaturalbloodlines.parts.species.item;

import net.minecraft.Util;
import net.ofatech.supernaturalbloodlines.core.blood.BloodKind;
import net.ofatech.supernaturalbloodlines.core.blood.BloodSource;

/** The first release's Hybrid's Blood (D3): a bare one has no seal, so it counts as the blood of a hybrid (it cures venom), and a sealed one keeps its seal. */
public final class LegacyHybridBloodItem extends LegacyBloodItem {
    private static final BloodSource BARE = new BloodSource(Util.NIL_UUID, "", true, BloodKind.HYBRID);

    public LegacyHybridBloodItem(Properties properties) {
        super(properties);
    }

    @Override
    protected BloodSource unsealedSource() {
        return BARE;
    }
}