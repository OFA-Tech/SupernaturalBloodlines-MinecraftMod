package net.ofatech.supernaturalbloodlines.shared.spirit;

import com.mojang.serialization.Codec;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;
import net.ofatech.supernaturalbloodlines.core.spirit.Spirit;

/**
 * What the Rite of Elemental Communion saves in a player or an inventory: the six contract items and the cooldown of each spirit. Core registers them
 * whether the part is on or off, so a world saved with contracts in a chest or a cooldown running keeps them while Enchanted, Tensura or the part is
 * away and has them again when it returns. It names no Tensura, Enchanted or Vampirism class; everything that acts on them is in the enchantedTensura part.
 */
public final class SpiritSaved {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SupernaturalBloodlines.MODID);
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, SupernaturalBloodlines.MODID);

    private static final Map<Spirit, DeferredItem<SpiritContractItem>> CONTRACTS = new EnumMap<>(Spirit.class);

    static {
        for (Spirit s : Spirit.values()) {
            CONTRACTS.put(s, ITEMS.register(s.contractItem(), () -> new SpiritContractItem(s, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC))));
        }
    }

    /** Game time at which each spirit may be called again, by {@link Spirit#id()}. Saved and kept through death. */
    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Map<String, Long>>> READY = ATTACHMENTS.register("spirit_ready",
            () -> AttachmentType.<Map<String, Long>>builder(() -> new HashMap<String, Long>()).serialize(Codec.unboundedMap(Codec.STRING, Codec.LONG)).copyOnDeath().build());

    private SpiritSaved() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        ATTACHMENTS.register(modBus);
    }

    public static DeferredItem<SpiritContractItem> contract(Spirit s) {
        return CONTRACTS.get(s);
    }

    /** The spirit a stack is the contract of, if it is one. */
    public static java.util.Optional<Spirit> spiritOf(ItemStack stack) {
        return stack.getItem() instanceof SpiritContractItem c ? java.util.Optional.of(c.spirit()) : java.util.Optional.empty();
    }

    public static Set<Spirit> all() {
        return CONTRACTS.keySet();
    }
}
