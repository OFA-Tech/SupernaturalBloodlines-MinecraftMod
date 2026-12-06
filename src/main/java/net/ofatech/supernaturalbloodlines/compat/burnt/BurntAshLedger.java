package net.ofatech.supernaturalbloodlines.compat.burnt;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import net.ofatech.supernaturalbloodlines.compat.burnt.BurntAshRules.Ash;

/** The positions where Burnt took one of our blocks and its ash is still to come, one saved file per dimension. */
public final class BurntAshLedger extends SavedData {
    private static final String NAME = "supernaturalbloodlines_burnt_ash";
    private static final String ENTRIES = "entries";

    public record Entry(Ash ash, long since) {
    }

    private final Map<Long, Entry> entries = new HashMap<>();

    public static BurntAshLedger get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(BurntAshLedger::new, BurntAshLedger::load, null), NAME);
    }

    public void add(BlockPos pos, Ash ash, long since) {
        entries.put(pos.asLong(), new Entry(ash, since));
        setDirty();
    }

    public void remove(long pos) {
        if (entries.remove(pos) != null) {
            setDirty();
        }
    }

    public int size() {
        return entries.size();
    }

    public Map<Long, Entry> entries() {
        return entries;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        entries.forEach((pos, e) -> {
            CompoundTag c = new CompoundTag();
            c.putLong("pos", pos);
            c.putString("item", e.ash().item().toString());
            c.putInt("count", e.ash().count());
            c.putLong("since", e.since());
            list.add(c);
        });
        tag.put(ENTRIES, list);
        return tag;
    }

    public static BurntAshLedger load(CompoundTag tag, HolderLookup.Provider registries) {
        BurntAshLedger ledger = new BurntAshLedger();
        for (Tag t : tag.getList(ENTRIES, Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) t;
            ResourceLocation item = ResourceLocation.tryParse(c.getString("item"));
            if (item != null) {
                ledger.entries.put(c.getLong("pos"), new Entry(new Ash(item, Math.max(1, c.getInt("count"))), c.getLong("since")));
            }
        }
        return ledger;
    }
}
