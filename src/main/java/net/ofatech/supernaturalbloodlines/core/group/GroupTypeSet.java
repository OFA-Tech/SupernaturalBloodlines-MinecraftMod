package net.ofatech.supernaturalbloodlines.core.group;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The types one group holds: a mask of the four and the main one. The bit values are wire values. */
public record GroupTypeSet(int mask, GroupType main) {
    public static final int ALL = 15;
    private static final GroupType[] FIXED = {GroupType.PACK, GroupType.CLAN, GroupType.COVEN, GroupType.BROTHERHOOD};

    public GroupTypeSet {
        if (mask < 1 || mask > ALL) {
            throw new IllegalArgumentException("a type mask is 1 to 15: " + mask);
        }
        if ((mask & bit(main)) == 0) {
            throw new IllegalArgumentException("a type set must hold its main type: " + main);
        }
    }

    public static int bit(GroupType type) {
        return switch (type) {
            case PACK -> 1;
            case CLAN -> 2;
            case COVEN -> 4;
            case BROTHERHOOD -> 8;
        };
    }

    public static GroupTypeSet single(GroupType type) {
        return new GroupTypeSet(bit(type), type);
    }

    public static GroupTypeSet of(GroupType main, GroupType... others) {
        int mask = bit(main);
        for (GroupType t : others) {
            mask |= bit(t);
        }
        return new GroupTypeSet(mask, main);
    }

    public static GroupTypeSet ofMask(int mask, GroupType main) {
        return new GroupTypeSet(mask, main);
    }

    public boolean has(GroupType type) {
        return (mask & bit(type)) != 0;
    }

    public boolean multi() {
        return Integer.bitCount(mask) > 1;
    }

    /** The main first, then the others in the fixed order PACK, CLAN, COVEN, BROTHERHOOD. */
    public List<GroupType> ordered() {
        List<GroupType> out = new ArrayList<>(4);
        out.add(main);
        for (GroupType t : FIXED) {
            if (t != main && has(t)) {
                out.add(t);
            }
        }
        return List.copyOf(out);
    }

    /** The same set seen with another member as its main (for the page); unchanged when the type is not a member. */
    public GroupTypeSet focus(GroupType type) {
        return has(type) ? new GroupTypeSet(mask, type) : this;
    }

    /** Without one type; the main moves to the first of the rest when it was the one dropped; the last type cannot be dropped. */
    public GroupTypeSet without(GroupType type) {
        int left = mask & ~bit(type);
        if (left == 0) {
            return this;
        }
        return new GroupTypeSet(left, main == type ? firstOf(left) : main);
    }

    public boolean intersects(GroupTypeSet other) {
        return (mask & other.mask) != 0;
    }

    /** The NBT form of the members, in the fixed order: {@code "pack,clan"}. */
    public String ids() {
        StringBuilder sb = new StringBuilder();
        for (GroupType t : FIXED) {
            if (has(t)) {
                if (sb.length() > 0) {
                    sb.append(',');
                }
                sb.append(t.id());
            }
        }
        return sb.toString();
    }

    /** Reads {@link #ids()}: an unknown id is skipped. Empty when nothing is left or the main is not among them (a stale row). */
    public static Optional<GroupTypeSet> parse(String ids, GroupType main) {
        int mask = 0;
        for (String part : ids.split(",")) {
            Optional<GroupType> t = GroupType.parse(part.trim());
            if (t.isPresent()) {
                mask |= bit(t.get());
            }
        }
        if (mask < 1 || (mask & bit(main)) == 0) {
            return Optional.empty();
        }
        return Optional.of(new GroupTypeSet(mask, main));
    }

    private static GroupType firstOf(int mask) {
        for (GroupType t : FIXED) {
            if ((mask & bit(t)) != 0) {
                return t;
            }
        }
        throw new IllegalArgumentException("empty mask");
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof GroupTypeSet s && s.mask == mask && s.main == main;
    }

    @Override
    public int hashCode() {
        return mask * 31 + main.ordinal();
    }
}
