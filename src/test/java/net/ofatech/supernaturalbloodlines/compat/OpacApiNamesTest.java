package net.ofatech.supernaturalbloodlines.compat;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

/**
 * Compat wave 3, I14 (R723): the names {@code ClaimGuard} and {@code OpacBackend} reflect on, read from the pack's Open Parties and Claims 0.34.1 and its Team
 * Claims 1.7.0 fork (both carry the mod id {@code openpartiesandclaims}) instead of the 0.33.0 jar they were first written against. A name in a class file's
 * constant pool is enough to see that a method was not renamed away; the call itself is checked in a client.
 */
class OpacApiNamesTest {
    private static final String PACK_MODS = "C:\\Users\\caiom\\curseforge\\minecraft\\Instances\\OFA - Holy Packs (Client)\\mods";
    private static final String BASE = "xaero/pac/common/";
    private static final Map<String, List<String>> NAMES = Map.of(
            "server/api/OpenPACServerAPI", List.of("getPartyManager", "getServerClaimsManager"),
            "server/claims/api/IServerClaimsManagerAPI", List.of("(Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/core/BlockPos;)"),
            "claims/player/api/IPlayerChunkClaimAPI", List.of("getPlayerId"),
            "server/parties/party/api/IPartyManagerAPI", List.of("getPartyByMember", "getPartyByOwner", "createPartyForOwner"),
            "server/parties/party/api/IServerPartyAPI", List.of("getId", "getMemberInfoStream", "addMember", "removeMember"),
            "parties/party/member/api/IPartyMemberAPI", List.of("getUUID"),
            "parties/party/member/PartyMemberRank", List.of("MEMBER"));

    @Test
    void theReflectedNamesExistInEveryOpacJarOfThePack() throws IOException {
        Path mods = Path.of(System.getProperty("pack.mods", PACK_MODS));
        Assumptions.assumeTrue(Files.isDirectory(mods), "no pack folder here");
        List<Path> jars;
        try (Stream<Path> files = Files.list(mods)) {
            jars = files.filter(f -> f.getFileName().toString().matches("(open-parties-and-claims|opac-team-claims)-neoforge.*\\.jar")).toList();
        }
        Assumptions.assumeFalse(jars.isEmpty(), "no Open Parties and Claims jar in the pack folder");
        List<String> missing = new ArrayList<>();
        for (Path jar : jars) {
            try (ZipFile zip = new ZipFile(jar.toFile())) {
                for (Map.Entry<String, List<String>> e : NAMES.entrySet()) {
                    ZipEntry entry = zip.getEntry(BASE + e.getKey() + ".class");
                    if (entry == null) {
                        missing.add(jar.getFileName() + ": no class " + e.getKey());
                        continue;
                    }
                    String pool;
                    try (InputStream in = zip.getInputStream(entry)) {
                        pool = new String(in.readAllBytes(), StandardCharsets.ISO_8859_1);
                    }
                    for (String name : e.getValue()) {
                        if (!pool.contains(name)) {
                            missing.add(jar.getFileName() + ": " + e.getKey() + " has no " + name);
                        }
                    }
                }
            }
        }
        assertTrue(missing.isEmpty(), "Open Parties and Claims changed: " + missing);
    }
}
