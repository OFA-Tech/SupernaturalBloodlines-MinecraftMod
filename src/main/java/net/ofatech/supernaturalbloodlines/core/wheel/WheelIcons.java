package net.ofatech.supernaturalbloodlines.core.wheel;

import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.ofatech.supernaturalbloodlines.core.group.GroupIcons;
import net.ofatech.supernaturalbloodlines.core.group.GroupView;

/**
 * Which picture stands for a wheel category and how an entry's icon id is read. Pure.
 * <p>
 * An entry icon is a texture ({@code .png} path) or, when the path has no extension, the id of an item the client draws as that item (Infinity Stones' stones are drawn by their
 * own renderer, so the stone's texture file is only a corner of its model).
 */
public final class WheelIcons {
    /** What the inner ring draws for a category: the kit sprite, and the item drawn instead when that mod has a better one. */
    public record Category(String sprite, Optional<ResourceLocation> item) {
        /** Two categories with the same key would look the same. */
        public String key() {
            return item.map(ResourceLocation::toString).orElse(sprite);
        }
    }

    /** His gauntlet item: the picture of everything of Infinity Stones that is not one stone. */
    public static final ResourceLocation GAUNTLET = ResourceLocation.fromNamespaceAndPath("infinity", "infinity_gauntlet");

    private WheelIcons() {
    }

    /** An item icon has no file extension: the id of the item, not the path of a texture. */
    public static boolean isItem(ResourceLocation icon) {
        return !icon.getPath().endsWith(".png");
    }

    /** The picture of the stone's own item, as it is registered ({@code infinity:power_stone}). */
    public static ResourceLocation stoneItem(String key) {
        return ResourceLocation.fromNamespaceAndPath("infinity", key + "_stone");
    }

    /** {@code group} is what the viewer's Groups tab knows; our own skills' category wears the tab's icon ({@link GroupIcons#forView}). */
    public static Category category(PowerSource s, GroupView group, long tick, boolean reduceMotion) {
        return switch (s) {
            case BLOODLINE -> new Category(GroupIcons.forView(group, tick, reduceMotion), Optional.empty());
            case VAMPIRISM -> new Category("tag_vmp", Optional.empty());
            case WEREWOLVES -> new Category("tag_ww", Optional.empty());
            case TENSURA -> new Category("tag_ten", Optional.empty());
            case INFINITY -> new Category("infinity_stones", Optional.of(GAUNTLET));
            case GREAT_SAGE -> new Category("great_sage", Optional.empty());
            case CONTEXT -> new Category("bloodline", Optional.empty());
        };
    }
}
