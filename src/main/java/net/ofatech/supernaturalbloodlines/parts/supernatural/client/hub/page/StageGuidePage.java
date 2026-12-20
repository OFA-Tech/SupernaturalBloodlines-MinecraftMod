package net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.page;

import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubPageView;
import net.ofatech.supernaturalbloodlines.parts.supernatural.client.hub.HubScreen;

/** The Guide for the Blood Moon and Tensura. */
public final class StageGuidePage implements HubPageView {
    private final GuidePage plain = new GuidePage();

    @Override
    public void render(HubScreen.Frame f) {
        plain.render(f);
    }

    @Override
    public boolean keyPressed(int key, int modifiers) {
        return GuideCodex.keyPressed(key, modifiers);
    }

    @Override
    public boolean typing() {
        return GuideCodex.typing();
    }

    @Override
    public boolean charTyped(char c, int modifiers) {
        return GuideCodex.charTyped(c);
    }
}