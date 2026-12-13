package net.ofatech.supernaturalbloodlines.compat.silver;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;

/**
 * For the GameTests: puts one item into an item tag for the length of a test (the pack's unified silver is another mod's item that only the common tag
 * names, and no such item is on the dev classpath). Closing it binds every item tag back as it was.
 */
public final class SilverTestTag implements AutoCloseable {
    private final Map<TagKey<Item>, List<Holder<Item>>> before = new HashMap<>();

    private SilverTestTag() {
        BuiltInRegistries.ITEM.getTags().forEach(named -> before.put(named.getFirst(), new ArrayList<>(named.getSecond().stream().toList())));
    }

    /** @return a handle whose {@link #close()} restores the tags; {@code item} is in {@code tag} until then. */
    public static SilverTestTag add(TagKey<Item> tag, Item item) {
        return add(item, List.of(tag));
    }

    /**
     * {@code item} in every one of {@code tags} until {@link #close()}. A pack that adds an item to a tag does so before tags are flattened, so it is also in every tag
     * that includes that one (silver_ingots inside jewellery_metals); binding tags at runtime does not flatten, so a test names each enclosing tag itself.
     */
    public static SilverTestTag add(Item item, List<TagKey<Item>> tags) {
        SilverTestTag handle = new SilverTestTag();
        Map<TagKey<Item>, List<Holder<Item>>> after = new HashMap<>();
        handle.before.forEach((k, v) -> after.put(k, new ArrayList<>(v)));
        tags.forEach(tag -> after.computeIfAbsent(tag, k -> new ArrayList<>()).add(BuiltInRegistries.ITEM.wrapAsHolder(item)));
        ((MappedRegistry<Item>) BuiltInRegistries.ITEM).bindTags(after);
        return handle;
    }

    @Override
    public void close() {
        ((MappedRegistry<Item>) BuiltInRegistries.ITEM).bindTags(before);
    }
}
