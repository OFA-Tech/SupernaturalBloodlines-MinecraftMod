# Compat wave 2, part A: render and HUD (player-renderer stack, Curios plus Accessories, boss bars and HUD, entity culling)

Plan: `docs/superpowers/plans/2026-12-07-compat-wave2-render.md`. Source: `docs/superpowers/specs/2026-12-07-modpack-compat-survey.md` (I2, I3, I16, I18 and section 2). Rules R680 to R683 in `docs/superpowers/specs/SPECIES-RULES.md`. Only the jars of the OFA Holy Packs instance were read, with `javap` and zip listings (nothing unpacked in a repo); API, events and reflection are used, no code or art is copied. Picks marked "lead's pick" were not in the survey.

**Not verified in a client.** Nothing was booted with the real pack. Every "no clash" below is a reading of bytecode, not a run.

## What each mod hooks, and what we do

| Item | Mod (version, licence) | Its hook | Clash with us, and what we do |
|---|---|---|---|
| I2 | Skin Layers 3D 1.11.4 (Protective) | mixins `PlayerRenderer.setModelProperties` and `renderHand` (HEAD) inject a sleeve mesh into the shared player model's parts; `ModelPart.render(PoseStack, VertexConsumer, int, int, int)` draws it | **Clash found.** Our flat-colour first-person arm (`FirstPersonHand`) calls that very `render` on the player model's arm: the leftover mesh comes out as a coloured box. `SkinLayersGuard.strip` takes it off before the draw (R681). The creature copy itself is another renderer's model, which has no injected mesh. |
| I2 | Entity Model Features 3.3.15 / Entity Texture Features 7.2.8 (LGPL-3), Fresh Animations packs | mixins `LivingEntityRenderer.render`, `PlayerRenderer.renderHand` (EMF: `EMFModelPartVanilla`), `renderHandsWithItems`; ETF reads the entity uuid, level, name | The copy is built with `EntityType.create(level)` (level and a stable uuid, never in the world). Nothing to change; `debugRender` logs level, uuid and the renderer class of each copy. EMF's hand wrap runs on our grey skin path (the real `PlayerRenderer.renderHand`), which is what it expects. |
| I2 | Not Enough Animations 1.12.7 (Protective) | `ItemInHandLayerMixin.renderArmWithItem` on every `ItemInHandLayer`; `HeldItemHandler.onRenderItem(LivingEntity, ...)`; `LivingEntityMixin.tickHeadTurn` through `PlayerData` | The held-item hook runs on a copy's layer too, with the copy's empty hands: no arm change. Its first-person pass is not reached by our arm draw. Not verifiable without a client. |
| I2 | Player Animator 2.0.4 (MIT) | `BipedEntityModelMixin`, `PlayerRendererMixin`, first-person `ItemInHandRendererMixin`, `LevelRendererMixin` (draws the camera's player detached) | Already handled in wave 0: `FirstPass.forcedIntoView` leaves the event alone when the camera is detached in first person, and `BetterCombatCompat` turns Better Combat's first-person animations off in a creature form. Animator mixins act on `IAnimatedPlayer` (players), not on the copy. |
| I2 | WATUT 1.2.7 (ARR) | `setupRotationsHook` in the player model, a tick listener, GUI render mixins; no `RenderPlayerEvent` | Acts on the player model we do not draw in a creature form; its bubbles follow the player, not the creature. Cosmetic only. |
| I3 | Accessories Compatibility Layer 0.1.13 (MIT) + Curios 9.6.1 + Accessories 1.1.0-beta.54 | `CuriosCompat` mixins back Curios' stack handler with the Accessories container; `CuriosClientProxyMixin` cancels Curios' `addPlayerLayer`; `CuriosRendererRegistryMixin` mirrors `CuriosRendererRegistry.register` into `AccessoriesRendererRegistry` | A stack is seen by both APIs. **Clashes found:** `ArtifactSlots.slotted` listed it twice (`Touch.dropLooseAsh` could drop a copy twice); a second Accessories ring source in first person would draw a second ring; the old startup warning called a supported pair a crash pair. Fixed with `SlotViews` and `FirstPersonRings` (R680, lead's pick). |
| I16 | ImmediatelyFast 1.6.15 (LGPL) | HUD and screen batching; `BufferRenderer`/`_drawWithShader` compat mixin flushes the batch; its published batching API is a stub that logs an error in 1.21.1 | No clash: our raw `Tesselator` draws (`Gfx`, `EclipseClient`) end in `BufferUploader.drawWithShader`, which flushes. No call to its API (it would log an error). |
| I16 | Bosses of Mass Destruction 1.3.3, Block Factory's Bosses, Aether | BOMD mixes `BossHealthOverlay.drawBar` for its own boss names; ours are cancelled in `CustomizeGuiOverlayEvent.BossEventProgress` before `drawBar` | No double bar and no overlap: each mod draws its own bars; our row is one card tall for vanilla's stacking (`BossBarLayout.increment`). |
| I16 | Enhanced Boss Bars (resource pack) | re-skins the vanilla boss bar sprites | Our cards are our own kit art and are not skinned (lead's pick: the pack skin shows on other mods' vanilla bars and on ours until the server's info arrives). |
| I16 | Great Sage 0.0.7.1 | `GuiGraphicsMixin` runs `Paint.ink(color)` on every `drawString` with a float position; a hue shift only when its gilded UI and shader options are both on and the colour has saturation of 0.04 or more | Our white and grey text is unchanged; saturated accent text would be tinted while the player has its gilded UI on. No hook; documented (an option of the player). |
| I16 | Tensura Horizons 0.31 | `HudLayout.custom(Panel)` and `anchor(Panel)` re-route `OverlayHandler.isLeftSide` and `isDefaultRendering`; panels SKILL_1 to 3, ENERGY, STATUS, ARMOUR, HUNGER, BREATH, NOTIFICATIONS | **Clash found:** our blood in Tensura's food spot is drawn at Tensura's default place. `HorizonsHud.foodSpotFree` keeps the originals when the player moved HUNGER (R682, lead's pick). |
| I16 | BetterF3 11.0.3, Overflowing Bars (disabled jar) | F3 screen only; Overflowing Bars replaces the food bar | Nothing to do for BetterF3. With Overflowing Bars on, the hybrid bar (vanilla food layer cancelled) is untested. |
| I18 | Entity Culling 1.12.2 (Protective) | per-tick culling of entities behind blocks; skips entities for which `Minecraft.shouldEntityAppearGlowing` was true at the tick; public `EntityCullingModBase.addDynamicEntityWhitelist(Function<Entity, Boolean>)` | **Clash found (blink):** the sense writes the flag every frame, the mod reads it once per tick. `EntityCullingCompat` hands it the sense's own list (R683). |
| I18 | More Culling 1.0.11 (GPL), Astran Optimisation 1.0.0 (ARR) | More Culling: block faces only. Astran: `EntityRenderMixin.render` cancels past `entityRenderDistance` and behind the view (`aggressiveCulling`) | More Culling: none. Astran: no hook; a sense target past its distance is not drawn: the player sets that distance at or above the sense range. Vampirism's and Werewolves' own senses have the same limit. |

## Only a client can confirm

Start the game with `-Dsupernaturalbloodlines.debugRender=true`; each creature copy and each first-person arm path writes one `[debugRender]` line with the loaded stack mods.

- A creature copy drawn with EMF, ETF and a Fresh Animations pack (look for the renderer class and `level=true` in the line; no crash).
- The flat creature arm (lizardman) with Skin Layers 3D: no box over the arm.
- A ring in a Curios slot with the Compatibility Layer: drawn once on the third-person arm and once in the first person (the pack's Curios 9.6.1 plus layer 0.1.13).
- Not Enough Animations and Player Animator while a creature form holds an item.
- The blood drop with Horizons' HUD editor: move the hunger panel and see the originals come back.
- An outlined entity behind a wall with Entity Culling on.

## Dependencies added

None. Every mod above is reached by name through reflection (their licences are Protective or All Rights Reserved) behind `isLoaded`. No new `neoforge.mods.toml` entry; no new GameTest set; no new `mod-refs-allow.txt` line.

## Sets

Unit tests only (decision logic and source checks); the client parts have no server GameTest. The existing sets run unchanged (`all`, `tensura`, `partsOff-raceForms`, `vampirism+enchanted+curios`, `none`).
