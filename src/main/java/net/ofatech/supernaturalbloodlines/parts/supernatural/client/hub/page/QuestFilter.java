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
    static final List<SourceTag> FILTERS = List.of(SourceTag.SB, SourceTag.VMP, SourceTag.WW, SourceTag.ENC, SourceTag.TEN);
    private static final String BOOK = PageKit.HUB + "book.quests.";
    /** Development only: the filter index set by devshots before the Quests page renders. -1 when unset. */
    static volatile int devFilterIndex = -1;

    /** Development only (the dev screenshots): sets the quest filter for the next render. Index matches FILTERS (0=All, 1=SB, 2=VMP, 3=WW, 4=ENC, 5=TEN). */
    public static void devSetFilter(int index) {
        devFilterIndex = index;
    }

    private int filter;
    private boolean hideDone;

    QuestFilter() {
        if (devFilterIndex >= 0) {
            filter = devFilterIndex;
            devFilterIndex = -1; // consume once
        }
    }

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
        FILTERS.forEach(s -> labels.add(s.label()));
        return labels;
    }

    boolean shown(HubModel.TaskRow row) {
        if (hideDone && row.state() == TaskState.CLAIMED) {
            return false;
        }
        return filter == 0 || matches(row, FILTERS.get(filter - 1));
    }

    /**
     * A row is under a tab when its source is that mod's. For a group ("One of"), the group itself lists only under All/SB;
     * each member lists under its own mod's tab so VMP shows only vampire children and WW only werewolf children.
     */
    static boolean matches(HubModel.TaskRow row, SourceTag tag) {
        if (!row.members().isEmpty()) {
            return false; // group headers stay on All/SB only; members are listed individually below
        }
        return SourceTag.of(row.source()) == tag;
    }

    /** The rows of {@code ladder} that pass the filter. Under a mod tab, group members are listed individually; under All/SB the group header stays. */
    List<HubModel.TaskRow> rows(HubModel.LadderView ladder) {
        List<HubModel.TaskRow> out = new ArrayList<>();
        for (HubModel.TaskRow row : ladder.tasks()) {
            if (!row.members().isEmpty() && filter > 0) {
                SourceTag tag = FILTERS.get(filter - 1);
                for (HubModel.TaskRow m : row.members()) {
                    if (SourceTag.of(m.source()) == tag && !(hideDone && m.state() == TaskState.CLAIMED)) {
                        out.add(m);
                    }
                }
            } else if (shown(row)) {
                out.add(row);
            }
        }
        return out;
    }

    /** Every task of every ladder, then the real tasks of the mods (R609), that passes the filter. */
    List<HubModel.TaskRow> all(HubScreen.Frame f) {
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
