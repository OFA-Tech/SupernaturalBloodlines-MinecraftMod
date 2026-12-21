package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideNav;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.GuideSections;

/** The Guide's hooks outside its pages: the dev screenshots' location, the language reload and the logout that forgets the place. */
public final class GuideLinks {
    private GuideLinks() {
    }

    /**
     * Development only (the dev screenshots): {@code id} a section id (that section), an entry id (that entry, Back to the landing page), the old
     * {@code bosses} / {@code diaries} (the Bestiary / Lore section) or {@code search=<text>} (the landing page searching it); {@code book} a Diaries
     * book's lore id to open instead, or null. {@code -Dsupernaturalbloodlines.devshots.guide=last:<id>;marks:<id>,<id>} seeds Continue reading and the
     * bookmarks first (the landing page's shot; {@code guide_landing} opens it).
     */
    /** Development only (the dev shots): a section's filters, see {@link GuideCodex#devFilter}. */
    public static void devFilter(String section, String spec) {
        GuideCodex.devFilter(section, spec);
    }

    public static void devChapter(String id, String book) {
        GuideNav.reset();
        for (String part : System.getProperty(net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.DevShots.PROPERTY + ".guide", "").split(";")) {
            if (part.startsWith("last:")) {
                net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubClientConfig.setGuideLastEntry(part.substring(5));
            } else if (part.startsWith("marks:")) {
                net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubClientConfig.setGuideBookmarks(java.util.List.of(part.substring(6).split(",")));
            }
        }
        if (book != null) {
            GuideNav.openFromLanding("lore", GuideSections.bookEntry(book));
            return;
        }
        if (id.startsWith("search=")) {
            GuideNav.query(id.substring("search=".length()));
            return;
        }
        String section = net.ofatech.supernaturalbloodlines.shared.factionguide.BestiaryCatalog.autoIds().contains(id) ? "bestiary" : GuideSections.sectionOf(id);
        if (section == null) {
            return;
        }
        if (section.equals(id) || id.equals("bosses") || id.equals("diaries")) {
            GuideNav.openSection(section);
        } else {
            GuideNav.openFromLanding(section, id);
        }
    }

    /** Client only: a resource reload (F3+T, a resource pack, the language) reads the Diaries and the search index again; a logout forgets the place. */
    public static void register(net.neoforged.bus.api.IEventBus modBus) {
        modBus.addListener((net.neoforged.neoforge.client.event.RegisterClientReloadListenersEvent e) -> e.registerReloadListener(
                (net.minecraft.server.packs.resources.ResourceManagerReloadListener) rm -> GuideModel.reload()));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent.LoggingOut e) -> {
            GuideNav.reset();
            net.ofatech.supernaturalbloodlines.shared.hub.kit.client.BestiaryModels.clear();
        });
    }
}
