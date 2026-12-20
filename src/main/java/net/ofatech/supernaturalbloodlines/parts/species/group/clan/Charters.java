package net.ofatech.supernaturalbloodlines.parts.species.group.clan;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.ofatech.supernaturalbloodlines.core.group.clan.CharterCost;
import net.ofatech.supernaturalbloodlines.core.group.clan.CharterRules;
import net.ofatech.supernaturalbloodlines.core.group.clan.ClanTime;
import net.ofatech.supernaturalbloodlines.core.group.clan.CharterState;
import net.ofatech.supernaturalbloodlines.parts.species.SpeciesRegistries;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupIndex;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupIndex.CharterRow;
import net.ofatech.supernaturalbloodlines.parts.species.group.GroupsConfig;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackIndex;
import net.ofatech.supernaturalbloodlines.parts.species.pack.PackMembers;
import net.ofatech.supernaturalbloodlines.shared.supernatural.HubRequests;
import org.jetbrains.annotations.Nullable;

/** Forging and reforging the Charter, and the few facts the scan and the guard share about a stack and its row. The server row is the truth; the stack is a token. */
public final class Charters {
    private Charters() {
    }

    public static ItemStack stack(UUID id, UUID group) {
        ItemStack s = new ItemStack(SpeciesRegistries.CLAN_CHARTER.get());
        s.set(SpeciesRegistries.CHARTER_ID.get(), id);
        s.set(SpeciesRegistries.CHARTER_GROUP.get(), group);
        return s;
    }

    public static boolean isCharter(ItemStack s) {
        return !s.isEmpty() && s.is(SpeciesRegistries.CLAN_CHARTER.get());
    }

    /** Whether {@code player} is the leader or a member of the clan with this group id (whatever its type is now). */
    public static boolean isMember(MinecraftServer server, UUID player, UUID group) {
        ServerLevel level = server.overworld();
        PackIndex packs = PackIndex.get(level);
        if (!packs.inPack(player)) {
            return false;
        }
        return GroupIndex.get(level).existingGroupOf(packs.leaderOf(player)).filter(group::equals).isPresent();
    }

    /** The row this stack is the token of, when it is: same group, same id. */
    public static Optional<CharterRow> rowOf(GroupIndex groups, ItemStack stack) {
        UUID id = stack.get(SpeciesRegistries.CHARTER_ID.get());
        UUID group = stack.get(SpeciesRegistries.CHARTER_GROUP.get());
        if (id == null || group == null) {
            return Optional.empty();
        }
        return groups.charterOf(group).filter(r -> CharterRules.valid(id, r.id(), group, group));
    }

    public static Optional<UUID> groupOfRow(GroupIndex groups, UUID entity) {
        return groups.charters().entrySet().stream().filter(e -> e.getValue().entity().filter(entity::equals).isPresent()).map(java.util.Map.Entry::getKey).findFirst();
    }

    public static void tellClan(MinecraftServer server, UUID leader, String key) {
        tellClan(server, leader, key, "");
    }

    public static void tellClan(MinecraftServer server, UUID leader, String key, String arg) {
        for (UUID id : PackIndex.get(server.overworld()).roster(leader)) {
            PackMembers.tell(server, id, key, arg);
        }
    }

    private static int refreshes;

    /** How many times the clan was pushed (a test reads it to see that a quiet scan pushes nothing). */
    public static int refreshes() {
        return refreshes;
    }

    public static void refresh(MinecraftServer server, UUID leader) {
        refreshes++;
        for (UUID id : PackIndex.get(server.overworld()).roster(leader)) {
            ServerPlayer online = server.getPlayerList().getPlayer(id);
            if (online != null) {
                HubRequests.changed(online);
            }
        }
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    /** Whether a stack pays this line: the item itself, or an item of the tag when the line names one (owner rule 2026-12-07). */
    private static boolean pays(CharterCost.Entry e, ItemStack s) {
        return e.isTag() ? s.is(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, ResourceLocation.parse(e.id()))) : s.is(item(e.item()));
    }

    private static int held(ServerPlayer p, CharterCost.Entry e) {
        if (!e.isTag()) {
            return p.getInventory().countItem(item(e.item()));
        }
        int n = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            n += pays(e, s) ? s.getCount() : 0;
        }
        return n;
    }

    private static boolean has(ServerPlayer p, List<CharterCost.Entry> cost) {
        return cost.stream().allMatch(e -> held(p, e) >= e.count());
    }

    private static void pay(ServerPlayer p, List<CharterCost.Entry> cost) {
        for (CharterCost.Entry e : cost) {
            int left = e.count();
            for (int i = 0; i < p.getInventory().getContainerSize() && left > 0; i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (pays(e, s)) {
                    int take = Math.min(left, s.getCount());
                    s.shrink(take);
                    left -= take;
                }
            }
        }
    }

    private static Component costWords(List<CharterCost.Entry> cost) {
        net.minecraft.network.chat.MutableComponent out = Component.empty();
        for (int i = 0; i < cost.size(); i++) {
            out.append(i == 0 ? "" : ", ").append(Component.translatable("supernaturalbloodlines.group.charter.cost_line", cost.get(i).count(), nameOf(cost.get(i))));
        }
        return out;
    }

    /** The item's name; for a tag the name of its first item (the vanilla one comes first in the common tags), or the tag id when it holds none. */
    private static Component nameOf(CharterCost.Entry e) {
        if (!e.isTag()) {
            return item(e.item()).getDescription();
        }
        return BuiltInRegistries.ITEM.getTag(net.minecraft.tags.TagKey.create(net.minecraft.core.registries.Registries.ITEM, ResourceLocation.parse(e.id())))
                .flatMap(set -> set.stream().findFirst()).map(h -> h.value().getDescription()).orElse(Component.literal(e.item()));
    }

    private static void give(ServerPlayer p, ItemStack stack) {
        if (!p.getInventory().add(stack)) {
            ItemEntity drop = new ItemEntity(p.serverLevel(), p.getX(), p.getY(), p.getZ(), stack);
            drop.setDeltaMovement(net.minecraft.world.phys.Vec3.ZERO);
            p.serverLevel().addFreshEntity(drop);
        }
    }

    @Nullable
    private static Component common(ServerPlayer p) {
        Component gate = ClanDiscipline.gate(p);
        if (gate != null) {
            return gate;
        }
        ClanScope.Clan clan = ClanScope.of(p.serverLevel(), p.getUUID());
        if (!p.getUUID().equals(clan.leader())) {
            return ClanText.error("leader_only");
        }
        return GroupsConfig.charterActive() ? null : ClanText.error("charter_off");
    }

    private static String code(String rule) {
        return "charter_" + switch (rule) {
            case "lost_use_reforge" -> "use_reforge";
            default -> rule;
        };
    }

    @Nullable
    public static Component forge(ServerPlayer p) {
        Component no = common(p);
        if (no != null) {
            return no;
        }
        ServerLevel level = p.serverLevel();
        ClanScope.Clan clan = ClanScope.of(level, p.getUUID());
        GroupIndex groups = GroupIndex.get(level);
        int members = PackIndex.get(level).roster(clan.leader()).size();
        Optional<String> refusal = CharterRules.mayForge(members, groups.charterOf(clan.group()).map(CharterRow::state).orElse(null), GroupsConfig.charterMinMembers());
        if (refusal.isPresent()) {
            return ClanText.error(code(refusal.get()));
        }
        List<CharterCost.Entry> cost = GroupsConfig.charterForgeCost();
        if (!has(p, cost)) {
            return ClanText.error("charter_cost", costWords(cost));
        }
        pay(p, cost);
        UUID id = UUID.randomUUID();
        long now = PackIndex.now();
        groups.setCharter(clan.group(), new CharterRow(id, Optional.of(p.getUUID()), CharterState.HELD, now, now, Optional.empty(), 0));
        give(p, stack(id, clan.group()));
        p.sendSystemMessage(ClanText.of("charter_forged"));
        refresh(p.server, clan.leader());
        return null;
    }

    @Nullable
    public static Component reforge(ServerPlayer p) {
        Component no = common(p);
        if (no != null) {
            return no;
        }
        ServerLevel level = p.serverLevel();
        ClanScope.Clan clan = ClanScope.of(level, p.getUUID());
        GroupIndex groups = GroupIndex.get(level);
        Optional<CharterRow> row = groups.charterOf(clan.group());
        if (row.isEmpty()) {
            return ClanText.error("charter_none");
        }
        Optional<String> refusal = CharterRules.mayReforge(row.get().state(), row.get().lostAt(), PackIndex.now());
        if (refusal.isPresent()) {
            return "reforge_wait".equals(refusal.get())
                    ? ClanText.error(code(refusal.get()), ClanTime.span(CharterRules.REFORGE_WAIT - (PackIndex.now() - row.get().lostAt())))
                    : ClanText.error(code(refusal.get()));
        }
        List<CharterCost.Entry> cost = GroupsConfig.charterForgeCost();
        if (!has(p, cost)) {
            return ClanText.error("charter_cost", costWords(cost));
        }
        pay(p, cost);
        UUID id = UUID.randomUUID();
        long now = PackIndex.now();
        groups.setCharter(clan.group(), new CharterRow(id, Optional.of(p.getUUID()), CharterState.HELD, now, now, Optional.empty(), 0));
        give(p, stack(id, clan.group()));
        p.sendSystemMessage(ClanText.of("charter_reforged"));
        refresh(p.server, clan.leader());
        return null;
    }
}
