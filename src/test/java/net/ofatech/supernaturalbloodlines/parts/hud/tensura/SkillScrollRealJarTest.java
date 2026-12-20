package net.ofatech.supernaturalbloodlines.parts.hud.tensura;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * What the skill output key calls is in the pack's real jars (docs/compat/skill-output-audit.md): ManasCore's scroll packet and its server handler, the
 * {@code canScroll}/{@code onScroll} pair a scaling skill overrides, and Tensura's skills that do and do not override it. {@code -PpackMods=<mods folder>} makes a
 * missing jar a failure; without it the owner's instance is tried and a machine without it skips, as PackScreensRealJarTest does.
 */
class SkillScrollRealJarTest {
    private static final String DEFAULT = "C:\\Users\\caiom\\curseforge\\minecraft\\Instances\\OFA - Holy Packs (Client)\\mods";
    private static final String SKILL_API = "io.github.manasmods.manascore.skill.api.";
    private static final String PACKET = "io.github.manasmods.manascore.skill.impl.network.c2s.RequestSkillScrollPacket";

    private static File mods() {
        String given = System.getProperty("pack.mods");
        File dir = new File(given != null ? given : DEFAULT);
        if (Boolean.getBoolean("pack.mods.required")) {
            assertTrue(dir.isDirectory(), "-PpackMods points at " + dir + ", which is not a folder");
        } else {
            Assumptions.assumeTrue(dir.isDirectory(), "no pack mods folder here");
        }
        return dir;
    }

    private static File jar(String prefix) {
        File[] hits = mods().listFiles((d, n) -> n.startsWith(prefix) && n.endsWith(".jar"));
        assertTrue(hits != null && hits.length == 1, "one jar named " + prefix + "*.jar: " + (hits == null ? "none" : Arrays.toString(hits)));
        return hits[0];
    }

    /** ManasCore's skill module is a jar inside its jar. */
    private static URL nested(File outer, String prefix) throws Exception {
        try (ZipFile z = new ZipFile(outer)) {
            ZipEntry e = z.stream().filter(x -> x.getName().startsWith("META-INF/jars/" + prefix)).findFirst().orElseThrow(() -> new AssertionError("no " + prefix + " in " + outer));
            Path out = Files.createTempFile("manascore-skill", ".jar");
            out.toFile().deleteOnExit();
            try (InputStream in = z.getInputStream(e)) {
                Files.copy(in, out, StandardCopyOption.REPLACE_EXISTING);
            }
            return out.toUri().toURL();
        }
    }

    private static ClassLoader loader() throws Exception {
        File manascore = jar("manascore-neoforge-");
        return new URLClassLoader(new URL[] {nested(manascore, "manascore-skill-"), nested(manascore, "manascore-network-"), nested(manascore, "manascore-storage-"),
                jar("architectury-").toURI().toURL(), jar("tensura-neoforge-").toURI().toURL()}, SkillScrollRealJarTest.class.getClassLoader());
    }

    private static Class<?> cls(ClassLoader l, String name) throws ClassNotFoundException {
        return Class.forName(name, false, l);
    }

    private static Method declared(Class<?> c, String name) {
        return Arrays.stream(c.getDeclaredMethods()).filter(m -> m.getName().equals(name)).findFirst().orElseThrow(() -> new AssertionError(c.getName() + " has no " + name));
    }

    @Test
    void theScrollPacketIsARecordOfDeltaAndSkillModes() throws Exception {
        Class<?> packet = cls(loader(), PACKET);
        assertTrue(packet.isRecord(), PACKET + " is no record");
        packet.getConstructor(double.class, Map.class);
        assertEquals("delta", packet.getRecordComponents()[0].getName());
        assertEquals("skillList", packet.getRecordComponents()[1].getName());
        Method handle = declared(packet, "handle");
        assertEquals("dev.architectury.networking.NetworkManager$PacketContext", handle.getParameterTypes()[0].getName(), "the server handler changed");
    }

    @Test
    void aSkillDeclaresScrollingByOverridingCanScroll() throws Exception {
        ClassLoader l = loader();
        Class<?> skill = cls(l, SKILL_API + "ManasSkill");
        Class<?> inst = cls(l, SKILL_API + "ManasSkillInstance");
        Class<?> living = net.minecraft.world.entity.LivingEntity.class;
        skill.getDeclaredMethod("canScroll", inst, living, int.class);
        skill.getDeclaredMethod("onScroll", inst, living, double.class, int.class);
        inst.getDeclaredMethod("canScroll", living, int.class);
        inst.getDeclaredMethod("getTag");
        inst.getDeclaredMethod("getSkillId");
        // the same test SkillScroll.declares makes, on a skill that scales and one that does not
        Method fighter = cls(l, "io.github.manasmods.tensura.ability.skill.unique.FighterSkill").getMethod("canScroll", inst, living, int.class);
        assertNotEquals(skill, fighter.getDeclaringClass(), "Fighter no longer scrolls");
        Method corrosion = cls(l, "io.github.manasmods.tensura.ability.skill.common.CorrosionSkill").getMethod("canScroll", inst, living, int.class);
        assertEquals(skill, corrosion.getDeclaringClass(), "Corrosion now scrolls: pick another non-scaling skill for the GameTest");
    }
}
