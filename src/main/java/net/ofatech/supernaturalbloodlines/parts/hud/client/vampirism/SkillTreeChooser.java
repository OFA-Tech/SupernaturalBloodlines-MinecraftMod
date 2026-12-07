package net.ofatech.supernaturalbloodlines.parts.hud.client.vampirism;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * R500, R520: what a hybrid type sees when it asks for the Vampirism skill tree. Vampirism's screen draws the tree of one faction player, and its key opens the
 * current faction's (for a hybrid, Werewolves); the vampire tree is the same screen opened for the player's VampirePlayer (the server side is {@code VampireSide}).
 * This asks which of the two to open. Opened from the Other mods badge, and instead of Vampirism's own screen when its key opens it. In the vampire view the
 * screen's reset button is taken off: it resets the skills of the current faction, which would be the Werewolves tree. Loaded only after {@code isLoaded("vampirism")}.
 */
public final class SkillTreeChooser extends Screen {
    private static final String KEY = "supernaturalbloodlines.hub.other_mods.tree_chooser.";
    private static final String VAMPIRISM_SCREEN = "de.teamlapen.vampirism.client.gui.screens.skills.SkillsScreen";
    private static final String RESET_KEY = "text.vampirism.skill.resetall";
    private static final int WIDTH = 220;
    private static final int HEIGHT = 20;

    private final Screen parent;

    public SkillTreeChooser(Screen parent) {
        super(Component.translatable(KEY + "title"));
        this.parent = parent;
    }

    /** Swaps Vampirism's own screen for the chooser when the player has more than one tree to see, and takes the reset button off the vampire view. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Init.Post e) -> {
            if (VampirismScreens.isVampireScreen(e.getScreen())) {
                e.getListenersList().stream().filter(l -> l instanceof AbstractWidget w && w.getMessage().getContents() instanceof TranslatableContents c && RESET_KEY.equals(c.getKey()))
                        .toList().forEach(e::removeListener);
            }
        });
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Opening e) -> {
            if (!VampirismScreens.openingDirect() && e.getNewScreen().getClass().getName().equals(VAMPIRISM_SCREEN) && VampirismScreens.treeViews().size() > 1) {
                e.setNewScreen(new SkillTreeChooser(e.getCurrentScreen()));
            }
        });
    }

    @Override
    protected void init() {
        int x = (width - WIDTH) / 2;
        int y = height / 2 - HEIGHT - 4;
        addRenderableWidget(Button.builder(Component.translatable(KEY + "faction", VampirismScreens.factionName()), b -> VampirismScreens.openSkillTree())
                .bounds(x, y, WIDTH, HEIGHT).tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable(KEY + "faction.tip"))).build());
        addRenderableWidget(Button.builder(Component.translatable(KEY + "vampire"), b -> VampirismScreens.openVampireTree())
                .bounds(x, y + HEIGHT + 4, WIDTH, HEIGHT).tooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable(KEY + "vampire.tip"))).build());
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, b -> onClose()).bounds(x, y + 2 * (HEIGHT + 4), WIDTH, HEIGHT).build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        g.drawCenteredString(font, title, width / 2, height / 2 - HEIGHT - 20, 0xFFFFFF);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
