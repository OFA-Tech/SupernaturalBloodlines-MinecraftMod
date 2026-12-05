package net.ofatech.supernaturalbloodlines.core.spirit;

import java.util.Optional;

/** The six Greater Spirits of the Rite of Elemental Communion. Order is the bit order of {@link ContractMask}. Pure. */
public enum Spirit {
    FIRE("fire"), WATER("water"), WIND("wind"), EARTH("earth"), LIGHT("light"), DARK("dark");

    private final String id;

    Spirit(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    /** The path of this spirit's contract item. */
    public String contractItem() {
        return "spirit_contract_" + id;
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
