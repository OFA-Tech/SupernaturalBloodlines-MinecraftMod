package net.ofatech.supernaturalbloodlines.restart;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.ofatech.supernaturalbloodlines.core.restart.Scope;
import net.ofatech.supernaturalbloodlines.core.restart.Sealed;

/** What a restart did to one player, for the line the command prints. */
public final class Report {
    final List<String> resets = new ArrayList<>();
    final Map<String, Integer> sealedBy = new LinkedHashMap<>();

    void did(String what) {
        resets.add(what);
    }

    void sealed(List<Sealed> powers) {
        for (Sealed s : powers) {
            sealedBy.merge(s.system(), 1, Integer::sum);
        }
    }

    public int sealedCount() {
        return sealedBy.values().stream().mapToInt(Integer::intValue).sum();
    }

    public List<String> resets() {
        return List.copyOf(resets);
    }

    public Component line(ServerPlayer p, Scope scope) {
        return Component.translatable("supernaturalbloodlines.restart.summary", p.getDisplayName(), scope.id(), resets.isEmpty() ? "-" : String.join(", ", resets),
                sealedCount(), sealedBy.isEmpty() ? "-" : sealedBy.toString().replace("{", "").replace("}", ""));
    }
}
