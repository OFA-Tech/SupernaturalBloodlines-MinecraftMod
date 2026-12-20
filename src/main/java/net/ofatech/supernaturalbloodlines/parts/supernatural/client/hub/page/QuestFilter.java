package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubModel;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;
import net.ofatech.supernaturalbloodlines.shared.hub.TaskState;
import net.ofatech.supernaturalbloodlines.shared.hub.kit.SourceTag;

/**
 * What the Quests page of every theme shares: the source filter (All, then one per mod), "hide finished", which tasks that leaves, the one chosen, and the line
 * that explains a task. The Grimoire draws the result as a book page, the Blood Moon and Tensura as cards; neither decides what is shown.
 */
final class QuestFilter {
    /** Every tab after All; HNT only while Vampirism is loaded (see {@link #filters}). */
    static final List<SourceTag> FILTERS = List.of(SourceTag.SB, SourceTag.VMP, SourceTag.HNT, SourceTag.WW, SourceTag.ENC, SourceTag.TEN);
    private static final String BOOK = PageKit.HUB + "book.quests.";
    /** Development only: the tab the dev screenshots ask for, taken by the next Quests page drawn (the pages live as long as the game). -1 when unset. */
    private static volatile int devFilterIndex = -1;

    /** Development only (the dev screenshots): the tab of the next Quests page drawn, "all" or a source tag name (sb, vmp, hnt, ww, enc, ten). */
    static void devSetFilter(String tab) {
        devFilterIndex = tab.equalsIgnoreCase("all") ? 0 : new QuestFilter().filters.indexOf(SourceTag.valueOf(tab.toUpperCase(java.util.Locale.ROOT))) + 1;
    }

    private final List<SourceTag> filters;
    private int filter;

    QuestFilter() {
        this(net.neoforged.fml.ModList.get() != null && net.neoforged.fml.ModList.get().isLoaded("vampirism"));
    }

    QuestFilter(boolean vampirism) {
        filters = vampirism ? FILTERS : FILTERS.stream().filter(t -> t != SourceTag.HNT).toList();
    }

    /** The tabs after All, in order. */
    List<SourceTag> filters() {
        return filters;
    }
    private boolean hideDone;

    int filter() {
        return filter;
    }

    void filter(int index) {
        filter = index;
    }

    boolean hideDone() {
        return hideDone;
    }

    void toggleHideDone() {
        hideDone = !hideDone;
    }

    /** "Show finished" while they are hidden, else "Hide finished". */
    Component hideLabel() {
        return Component.translatable(BOOK + (hideDone ? "show" : "hide"));
    }

    /** The labels of the filter row: All first, then each mod's. */
    List<String> labels() {
        List<String> labels = new ArrayList<>(List.of(Component.translatable(BOOK + "all").getString()));
        // HNT is the one tab named in words: "Hunter" says more than three letters (the cards keep the HNT chip)
        filters.forEach(s -> labels.add(s == SourceTag.HNT ? Component.translatable(BOOK + "hunter").getString() : s.label()));
        return labels;
    }

    boolean shown(HubModel.TaskRow row) {
        if (hideDone && row.state() == TaskState.CLAIMED) {
            return false;
        }
        return filter == 0 || matches(row, filters.get(filter - 1));
    }

    /**
     * A row is under a tab when its own source is that mod's: a "One of" step is whole under its own tab (SB) and All. The Hunter tab also holds every step of our
     * hunter ladder, whatever mod a step counts in, and SB holds them too: the ladder is ours, even its Vampirism level steps.
     */
    static boolean matches(HubModel.TaskRow row, SourceTag tag) {
        boolean hunterLadder = row.race() == net.ofatech.supernaturalbloodlines.core.supernatural.SupernaturalRace.HUNTER;
        return SourceTag.of(row.source()) == tag || hunterLadder && (tag == SourceTag.HNT || tag == SourceTag.SB);
    }

    /**
     * The rows of {@code ladder} that pass the filter. Under another mod's tab a "One of" step is split: only its members of that mod are listed (the Vampire tab
     * shows the vampire parts of a hybrid step, the Werewolf tab the werewolf parts). All and the step's own tab keep it whole.
     */
    List<HubModel.TaskRow> rows(HubModel.LadderView ladder) {
        return rows(ladder.tasks());
    }

    List<HubModel.TaskRow> rows(List<HubModel.TaskRow> tasks) {
        List<HubModel.TaskRow> out = new ArrayList<>();
        for (HubModel.TaskRow row : tasks) {
            if (filter > 0 && !row.members().isEmpty() && !matches(row, filters.get(filter - 1))) {
                row.members().stream().filter(this::shown).forEach(out::add);
            } else if (shown(row)) {
                out.add(row);
            }
        }
        return out;
    }

    /** The whole step a split member belongs to, else the row itself: the detail always shows the whole "One of" step. */
    static HubModel.TaskRow whole(List<HubModel.LadderView> ladders, HubModel.TaskRow row) {
        for (HubModel.LadderView l : ladders) {
            for (HubModel.TaskRow t : l.tasks()) {
                if (t.members().stream().anyMatch(m -> m.task().id().equals(row.task().id()))) {
                    return t;
                }
            }
        }
        return row;
    }

    /** The Tensura evolution rows are under All and the TEN tab. */
    boolean showsTensura() {
        return filter == 0 || filter == filters.indexOf(SourceTag.TEN) + 1;
    }

    /** Every task of every ladder, then the real tasks of the mods (R609), that passes the filter. */
    List<HubModel.TaskRow> all(HubScreen.Frame f) {
        if (devFilterIndex >= 0) {
            filter = devFilterIndex;
            devFilterIndex = -1;
        }
        List<HubModel.TaskRow> all = new ArrayList<>();
        f.view.ladders().forEach(l -> all.addAll(rows(l)));
        all.addAll(real(f));
        return all;
    }

    /** The real Vampirism and Werewolves tasks (R609) that pass the filter. */
    List<HubModel.TaskRow> real(HubScreen.Frame f) {
        return f.view.real().stream().filter(this::shown).toList();
    }

    /** The tasks of the "Other" skill quests that pass the filter: only the All filter lists them. */
    List<HubModel.TaskRow> skillQuestRows(HubScreen.Frame f) {
        List<HubModel.TaskRow> rows = new ArrayList<>();
        if (filter == 0) {
            for (HubModel.QuestView q : HubModel.quests(f.view.skills(), f.view.state(), f.view.races())) {
                q.tasks().stream().filter(this::shown).forEach(rows::add);
            }
        }
        return rows;
    }

    /**
     * The chosen task: the one the player picked if it is still shown, else the first. The skill quests listed under "Other" can be picked too, so they are among
     * the candidates (after the ladder tasks).
     */
    Optional<HubModel.TaskRow> chosen(HubScreen.Frame f, List<HubModel.TaskRow> all) {
        return choose(all, skillQuestRows(f), f.selectedTask());
    }

    /** Pure: the picked task among the ladder tasks and the skill-quest tasks, else the first of the ladder tasks, else the first skill-quest task. */
    static Optional<HubModel.TaskRow> choose(List<HubModel.TaskRow> ladder, List<HubModel.TaskRow> skill, String picked) {
        List<HubModel.TaskRow> candidates = new ArrayList<>(ladder);
        candidates.addAll(skill);
        return HubModel.pick(candidates, picked);
    }

    static boolean isChosen(Optional<HubModel.TaskRow> chosen, String id) {
        return chosen.map(c -> c.task().id().equals(id)).orElse(false);
    }

    /** The text that tells what a task asks: its own hint when the language has one, else its state. */
    static Component hintBody(HubModel.TaskRow row) {
        String hint = row.text().hint();
        return hint != null && I18n.exists(hint) ? Component.translatable(hint)
                : Component.translatable(PageKit.HUB + "task.state." + row.state().name().toLowerCase(java.util.Locale.ROOT));
    }
}
