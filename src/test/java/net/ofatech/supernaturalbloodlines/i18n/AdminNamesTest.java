package net.ofatech.supernaturalbloodlines.i18n;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.io.IOException;
import java.util.List;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminEdit;
import net.ofatech.supernaturalbloodlines.shared.admin.AdminEntries;
import net.ofatech.supernaturalbloodlines.shared.admin.PlayerSettings;
import net.ofatech.supernaturalbloodlines.shared.admin.SettingEntry;
import org.junit.jupiter.api.Test;

/** Every Admin page setting is named by a lang key ({@link AdminEdit#nameKeys}), so its name follows the game language instead of the English id in words. */
class AdminNamesTest {
    @Test
    void everySettingHasANameKey() throws IOException {
        JsonObject en = DataTextKeysTest.lang("en_us");
        List<String> missing = AdminEntries.ALL.stream().map(SettingEntry::id).filter(id -> AdminEdit.nameKeys(id).stream().noneMatch(en::has))
                .map(id -> id + " (" + AdminEdit.humanize(id) + ")").toList();
        assertTrue(missing.isEmpty(), missing.size() + " Admin settings without a name key:\n" + String.join("\n", missing));
    }

    @Test
    void everyPlayerSettingHasANameKey() throws IOException {
        JsonObject en = DataTextKeysTest.lang("en_us");
        List<String> missing = PlayerSettings.ENTRIES.stream()
                .filter(e -> !en.has("supernaturalbloodlines.hub.settings.key." + e.dottedPath()) && AdminEdit.nameKeys(e.id()).stream().noneMatch(en::has))
                .map(e -> e.id() + " (" + AdminEdit.humanize(e.id()) + ")").toList();
        assertTrue(missing.isEmpty(), missing.size() + " Settings page entries without a name key:\n" + String.join("\n", missing));
    }
}
