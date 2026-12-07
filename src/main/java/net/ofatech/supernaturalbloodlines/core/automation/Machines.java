package net.ofatech.supernaturalbloodlines.core.automation;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.ofatech.supernaturalbloodlines.SupernaturalBloodlines;

/**
 * Create deployers, Industrial Foregoing, Cyclic and Mob Grinding Utils act through a {@link FakePlayer} (R724). A machine is no person: it earns no ladder or
 * task credit and cannot hurt what {@link #PROOF} lists (the bosses, the NPC Originals, the Hybrid mob). Our own test players are fake players named {@code test-...};
 * they are not machines.
 */
public final class Machines {
    /** What no machine may capture, crush, copy or kill; the machine mods' own capture lists include it. */
    public static final TagKey<EntityType<?>> PROOF = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(SupernaturalBloodlines.MODID, "machine_proof"));
    private static final String TEST_PREFIX = "test-";
    /** The named test players of the species GameTests: {@code caster-1a2b} (a name and four hex digits of the id). */
    private static final java.util.regex.Pattern TEST_NAME = java.util.regex.Pattern.compile("[a-z]+-[0-9a-f]{4}");
    private static final java.util.Set<String> MACHINE_DAMAGE = java.util.Set.of("create", "mob_grinding_utils", "industrialforegoing", "cyclic");

    private Machines() {
    }

    public static boolean machine(boolean fakePlayer, String profileName) {
        return fakePlayer && !profileName.startsWith(TEST_PREFIX) && !TEST_NAME.matcher(profileName).matches();
    }

    /** Whether a damage type of this namespace is dealt by a machine with no player behind it (a Create saw, crushing wheel or fan). */
    public static boolean machineDamage(String namespace) {
        return MACHINE_DAMAGE.contains(namespace);
    }

    public static boolean isMachine(Entity e) {
        return e instanceof FakePlayer fake && machine(true, fake.getGameProfile().getName());
    }
}
