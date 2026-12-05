package net.ofatech.supernaturalbloodlines.core.spirit;

import java.util.Optional;

/** The six Greater Spirits of the Rite of Elemental Communion. Order is the bit order of {@link ContractMask}. Pure. */
public enum Spirit {
    FIRE("fire", "spirit_contract_fire"), WATER("water", "spirit_contract_water"), WIND("wind", "spirit_contract_wind"), EARTH("earth", "spirit_contract_earth"),
    LIGHT("light", "spirit_contract_light"), DARK("dark", "spirit_contract_dark");

    private final String id;
    private final String contractItem;

    Spirit(String id, String contractItem) {
        this.id = id;
        this.contractItem = contractItem;
    }

    public String id() {
        return id;
    }

    /** The path of this spirit's contract item. */
    public String contractItem() {
        return contractItem;
    }

    public static Optional<Spirit> byId(String id) {
        for (Spirit s : values()) {
            if (s.id.equals(id)) {
                return Optional.of(s);
            }
        }
        return Optional.empty();
    }
}
