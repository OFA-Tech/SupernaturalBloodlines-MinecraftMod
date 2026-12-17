# Pack Compatibility Implementation Plan

**Goal:** Make custom race bodies and the pack's blood addons behave consistently with their native counterparts.

**Approved approach:** Reuse Infinity's gauntlet renderer on race-body anchors, use the boat's actual rowing state for seated poses, and make matching blood and organ inputs interchangeable while preserving existing stacks, purity, and weapon restrictions.

**Baseline:** Supernatural Bloodlines 0.7.2-beta; Minecraft 1.21.1 and NeoForge; use the jars in the OFA - Holy Packs (Client) instance as compatibility references. Addon absence must remain supported.

- [x] **Race rendering:** Trace Infinity 1.3.4 and `BodyRenderEvents`, `CopyHandsGeo`, and `FirstPersonHand`. Verify worn and held placement on the correct limb, first and third person, main and off hand, and a creature with no matching hand. Verify wheel/hub openers against the installed jar. Use boat paddle state in the race-body pose, including idle, either paddle, dismount, and the custom first-person arm.
- [ ] **Blood addon interoperability:** Inventory Create Vampirism and MekaVamp's recipes, fluids, organs, weapons, and eligibility checks. Reuse Vampirism blood fluids and existing Supernatural Bloodlines tags; add specific tags and recipe support only where equivalence is real. Verify ordinary blood, impure/pure blood tiers, organ inputs and diets, Enchanted ingredients, and weapon permissions without duplicating drops or converting saved items.
- [ ] **Werewolf Rank glow:** Reproduce the calm True Dragonewt with Rank and Rank glow selected. Fix the shared eye draw path for the world and gallery, retaining the automatic flare and calm choices when Rank glow is disabled. Keep the selected tile and swatches consistent with what's actually drawn.
- [ ] Verify each change at its normal entry point and test with the optional mods present and absent. Assemble and test the combined build before calling it ready.
