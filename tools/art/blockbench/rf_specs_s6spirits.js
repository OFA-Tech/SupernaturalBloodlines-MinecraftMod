// Stage 6 Package 2: Spirits and Djinn (addon families quality pass).
// Replaces ghost_lower and flame_aura placeholders with element-specific textures.
// Adds djinn crown/halo variants per rank. Pixies evolve toward the 4D Dryad look.
// All new textures are grey ramps with tint wired in show_looks.json.
// Glowing parts use glow:true (full-bright eyes pass, same as 4E Ifrit embers).
// Build: node tools/art/blockbench/rf_node.js rf_specs_s6spirits.js [name ...]
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const M = RF.materials;
  const rgb = (c) => [c >> 16, (c >> 8) & 255, c & 255];
  const clamp = (v, lo = 0, hi = 255) => Math.max(lo, Math.min(hi, v));
  const B = (n, o, cubes, kids, r) => ({ n, o, cubes: cubes || [], kids: kids || [], r });
  const R = (n) => Math.max(1, Math.round(n));
  const C = (x, y, z, w, h, d, mat) => ({ f: [x, y, z], s: [R(w), R(h), R(d)], mat });
  const edge = (x, y, w, h) => (x === w - 1 && w > 2) || (y === h - 1 && h > 2);
  const GREY = [0xf2f2f2, 0xcfcfcf, 0x9d9d9d, 0x6b6b6b];
  const lit = (ramp, alpha) => (x, y, w, h, r, face) => {
    let i = x + y === 0 ? 0 : edge(x, y, w, h) ? 3 : (x + y) < (w + h) * 0.45 ? 1 : 2;
    if (face === 'top') i = Math.max(0, i - 1);
    if (face === 'bottom') i = Math.min(3, i + 1);
    return [0, typeof alpha === 'function' ? alpha(x, y, w, h) : alpha || 255, rgb(ramp[i])];
  };
  M.s6grey = lit(GREY);
  M.s6pale = lit([0xffffff, 0xf0f0f0, 0xdcdcdc, 0xb4b4b4]);
  M.s6dark = lit([0x9d9d9d, 0x7a7a7a, 0x5e5e5e, 0x484848]);
  M.s6tip = (x, y, w, h) => [0, 255, rgb(edge(x, y, w, h) ? GREY[1] : GREY[0])];

  // ---------------------------------------------------------------------------
  // Wisp bodies: small floating orbs of elemental light, smaller than motes.
  // Each wisp is a single glowing sphere with trailing particles.
  // Gale wisp: wind-green, Zephyr wisp: sky-blue, Divine wisp: gold-white.
  // Pixie and High Pixie share the wisp body but add tiny wings.
  // Wispfolk: a slightly larger wisp with a faint humanoid silhouette.
  const wispBody = (name, ramp, trailCount, hasWings, scale) => {
    const sc = scale || 1;
    const coreMat = 'wisp_core_' + name;
    const haloMat = 'wisp_halo_' + name;
    M[coreMat] = (x, y, w, h) => [0, 255, rgb(w > 1 && (x + y === 0) ? ramp[0] : w > 1 ? ramp[1] : ramp[0])];
    M[haloMat] = (x, y, w, h) => {
      const d = Math.hypot(x - (w - 1) / 2, y - (h - 1) / 2) / Math.max(1, Math.hypot((w - 1) / 2, (h - 1) / 2));
      const a = clamp(Math.round(140 * Math.pow(Math.max(0, 1 - d), 1.2)));
      return [0, a < 15 ? 0 : a, rgb(d < 0.4 ? ramp[1] : ramp[2])];
    };
    const coreSize = Math.round(3 * sc);
    const haloSize = Math.round(6 * sc);
    const cubes = [
      C(-haloSize / 2, 16 - haloSize / 2, -haloSize / 2, haloSize, haloSize, haloSize, haloMat),
      C(-coreSize / 2, 16 - coreSize / 2, -coreSize / 2, coreSize, coreSize, coreSize, coreMat)
    ];
    // trailing particles
    for (let i = 0; i < trailCount; i++) {
      const angle = (i / trailCount) * Math.PI * 2;
      const dist = (2 + i * 0.8) * sc;
      const ty = 14 - i * 1.5 * sc;
      const ts = Math.max(1, Math.round((1.5 - i * 0.2) * sc));
      cubes.push(C(Math.cos(angle) * dist - ts / 2, ty - ts / 2, Math.sin(angle) * dist - ts / 2, ts, ts, ts, haloMat));
    }
    const kids = [];
    if (hasWings) {
      // tiny pixie wings: two small translucent plates
      const wingMat = 'wisp_wing_' + name;
      M[wingMat] = (x, y, w, h, r, face) => {
        if (face !== 'front' && face !== 'back') return [0, 0, [0, 0, 0]];
        const d = Math.hypot(x - w / 2, y - h / 2) / Math.max(1, Math.hypot(w / 2, h / 2));
        const a = clamp(Math.round(180 * (1 - d * 0.7)));
        return [0, a < 20 ? 0 : a, rgb(ramp[1])];
      };
      const ww = Math.round(4 * sc), wh = Math.round(3 * sc);
      kids.push(B('wing_l', [-2 * sc, 17, 0], [C(-ww - 1, 0, -0.5, ww, wh, 1, wingMat)], [], [0, -20, -10]));
      kids.push(B('wing_r', [2 * sc, 17, 0], [C(1, 0, -0.5, ww, wh, 1, wingMat)], [], [0, 20, 10]));
    }
    RF.specs[name] = {
      name, kind: 'model', tex: [32, 32], tint: '#ffffff', glow: true,
      mounts: { root: [B('hover', [0, 16, 0], cubes, kids)] }
    };
  };
  // Gale wisp: green wind spirit
  wispBody('gale_wisp', [0xe8ffe8, 0x90e890, 0x48b848, 0x288828], 4, false, 1);
  // Zephyr wisp: pale blue sky spirit
  wispBody('zephyr_wisp', [0xe8f4ff, 0xa0d4ff, 0x58a8e8, 0x3078b8], 4, false, 1);
  // Divine wisp: gold-white holy spirit
  wispBody('divine_wisp', [0xfffff0, 0xffe8a0, 0xe8c050, 0xc89828], 5, false, 1.1);
  // Pixie: small fairy with wings, pink-lavender
  wispBody('pixie', [0xffe8ff, 0xe0a8f0, 0xc070d8, 0x9848b0], 3, true, 0.9);
  // High Pixie: larger fairy with wings, deeper purple
  wispBody('high_pixie', [0xf0e0ff, 0xc898e8, 0xa060d0, 0x7838a8], 4, true, 1.1);
  // Wispfolk: a wisp with a faint humanoid outline (larger, more particles)
  wispBody('wispfolk', [0xf0f8ff, 0xb8d8f0, 0x78a8d0, 0x4878a8], 6, false, 1.3);

  // ---------------------------------------------------------------------------
  // Phantom: a ghostly lower-body replacement. Translucent tattered robes
  // that fade to nothing below the waist. Grey ramp, tinted pale blue-grey.
  // Replaces ghost_lower for phantom and phantom_djinn.
  M.phantom_robe = (x, y, w, h, r, face) => {
    // vertical fade: full alpha at top, zero at bottom
    const fade = clamp(Math.round(255 * (1 - y / Math.max(1, h))));
    if (fade < 10) return [0, 0, [0, 0, 0]];
    let i = x + y === 0 ? 0 : edge(x, y, w, h) ? 3 : (x + y) < (w + h) * 0.45 ? 1 : 2;
    if (face === 'top') i = Math.max(0, i - 1);
    // tattered edges: random gaps
    if ((x * 7 + y * 13) % 17 === 0 && y > h * 0.6) return [0, 0, [0, 0, 0]];
    return [0, fade, rgb(GREY[i])];
  };
  RF.specs['phantom_lower'] = {
    name: 'phantom_lower', kind: 'piece', tex: [64, 32], tint: '#a0b8cc', glow: true,
    mounts: {
      body: [B('phantom_skirt', [0, 12, 0], [
        C(-4, 0, -2, 8, 12, 4, 'phantom_robe'),
        C(-3.5, -2, -1.5, 7, 3, 3, 'phantom_robe')
      ])]
    }
  };

  // ---------------------------------------------------------------------------
  // Djinn aura: replaces flame_aura. A swirling energy field around the torso.
  // Different tints per djinn rank. Grey ramp with glow.
  M.djinn_aura = (x, y, w, h, r, face) => {
    // swirling pattern: diagonal bands with varying alpha
    const band = Math.sin((x + y * 2) * 0.5) * 0.5 + 0.5;
    const a = clamp(Math.round(180 * band));
    if (a < 20) return [0, 0, [0, 0, 0]];
    let i = x + y === 0 ? 0 : edge(x, y, w, h) ? 3 : band > 0.6 ? 1 : 2;
    return [0, a, rgb(GREY[i])];
  };
  RF.specs['djinn_aura'] = {
    name: 'djinn_aura', kind: 'piece', tex: [64, 32], tint: '#c8a0ff', glow: true,
    mounts: {
      body: [B('aura_wrap', [0, 18, 0], [
        C(-5, 10, -3, 10, 14, 6, 'djinn_aura')
      ])]
    }
  };
  // Djinn aura variant: denser, for higher ranks
  M.djinn_aura_dense = (x, y, w, h, r, face) => {
    const band = Math.sin((x * 3 + y * 2) * 0.7) * 0.5 + 0.5;
    const a = clamp(Math.round(220 * band));
    if (a < 15) return [0, 0, [0, 0, 0]];
    let i = x + y === 0 ? 0 : edge(x, y, w, h) ? 3 : band > 0.5 ? 1 : 2;
    return [0, a, rgb(GREY[i])];
  };
  RF.specs['djinn_aura_dense'] = {
    name: 'djinn_aura_dense', kind: 'piece', tex: [64, 32], tint: '#e0c0ff', glow: true,
    mounts: {
      body: [B('aura_wrap_dense', [0, 18, 0], [
        C(-5.5, 8, -3.5, 11, 16, 7, 'djinn_aura_dense')
      ])]
    }
  };

  // ---------------------------------------------------------------------------
  // Djinn crowns: three tiers by rank.
  // Whisper: no crown (no piece needed).
  // Royal: simple circlet with a single gem.
  // Sovereign: ornate crown with multiple points and gems.
  // Ascended/Infinite/Omniversal/Primordial: use sovereign or a unique variant.
  // Trickster: asymmetric jester-like points.
  // Wishbound: a halo-like ring with dangling chains.
  // Phantom djinn: no crown, uses phantom_lower instead.
  const crownMat = (ramp) => (x, y, w, h, r, face) => {
    let i = x + y === 0 ? 0 : edge(x, y, w, h) ? 3 : (x + y) < (w + h) * 0.45 ? 1 : 2;
    if (face === 'top') i = Math.max(0, i - 1);
    return [0, 255, rgb(ramp[i])];
  };
  const gemMat = (colour) => (x, y) => [0, 255, rgb(colour)];

  // Royal djinn crown: simple band with one front gem
  const royalRamp = [0xffe8a0, 0xe0c060, 0xb89838, 0x887020];
  M.djinn_crown_royal = crownMat(royalRamp);
  M.djinn_gem_royal = gemMat([0x80ffff, 0x40d0e0, 0x20a0b0, 0x107888]);
  RF.specs['djinn_crown_royal'] = {
    name: 'djinn_crown_royal', kind: 'piece', tex: [32, 32], tint: '#ffd860',
    mounts: {
      head: [B('crown_band', [0, 32, 0], [
        C(-4, 32, -4, 8, 2, 8, 'djinn_crown_royal'),
        C(-1, 33, -4.5, 2, 2, 1, 'djinn_gem_royal')
      ])]
    }
  };

  // Sovereign djinn crown: tall pointed crown with three gems
  const sovRamp = [0xfff0c0, 0xe8d080, 0xc8a848, 0x987828];
  M.djinn_crown_sov = crownMat(sovRamp);
  M.djinn_gem_sov = gemMat([0xff6080, 0xe03050, 0xb01830, 0x801020]);
  RF.specs['djinn_crown_sovereign'] = {
    name: 'djinn_crown_sovereign', kind: 'piece', tex: [64, 32], tint: '#ffe080',
    mounts: {
      head: [B('crown_sov', [0, 32, 0], [
        C(-4.5, 32, -4.5, 9, 2, 9, 'djinn_crown_sov'),
        C(-4, 34, -4, 1, 3, 1, 'djinn_crown_sov'),
        C(3, 34, -4, 1, 3, 1, 'djinn_crown_sov'),
        C(-0.5, 34, -4.5, 1, 4, 1, 'djinn_crown_sov'),
        C(-1, 33, -5, 2, 2, 1, 'djinn_gem_sov'),
        C(-4.5, 33, -3, 1, 1, 1, 'djinn_gem_sov'),
        C(3.5, 33, -3, 1, 1, 1, 'djinn_gem_sov')
      ])]
    }
  };

  // Primordial djinn crown: ancient rough stone circlet with glowing runes
  const primRamp = [0xc8b8a0, 0xa09080, 0x786858, 0x584838];
  M.djinn_crown_prim = crownMat(primRamp);
  M.djinn_rune_prim = (x, y) => [0, 255, rgb([0xffa040, 0xe08020, 0xb06010, 0x804008][Math.min(3, (x + y) % 4)])];
  RF.specs['djinn_crown_primordial'] = {
    name: 'djinn_crown_primordial', kind: 'piece', tex: [64, 32], tint: '#b0a088', glow: true,
    mounts: {
      head: [B('crown_prim', [0, 32, 0], [
        C(-4.5, 32, -4.5, 9, 3, 9, 'djinn_crown_prim'),
        C(-3, 33, -5, 1, 1, 1, 'djinn_rune_prim'),
        C(2, 33, -5, 1, 1, 1, 'djinn_rune_prim'),
        C(-0.5, 33, -5, 1, 1, 1, 'djinn_rune_prim')
      ])]
    }
  };

  // Trickster djinn crown: asymmetric jester points
  const trickRamp = [0xe0d0ff, 0xb8a0e0, 0x9070c0, 0x684898];
  M.djinn_crown_trick = crownMat(trickRamp);
  RF.specs['djinn_crown_trickster'] = {
    name: 'djinn_crown_trickster', kind: 'piece', tex: [32, 32], tint: '#c8b0e8',
    mounts: {
      head: [B('crown_trick', [0, 32, 0], [
        C(-4, 32, -4, 8, 2, 8, 'djinn_crown_trick'),
        C(-3.5, 34, -3, 1, 4, 1, 'djinn_crown_trick'),
        C(2, 34, -2, 1, 3, 1, 'djinn_crown_trick'),
        C(-1, 34, -4, 1, 2, 1, 'djinn_crown_trick')
      ], [], [0, 0, 8])]
    }
  };

  // Wishbound djinn crown: a floating ring with chain-like dangles
  const wishRamp = [0xfff8e0, 0xe8e0b0, 0xc8b878, 0xa09050];
  M.djinn_crown_wish = crownMat(wishRamp);
  RF.specs['djinn_crown_wishbound'] = {
    name: 'djinn_crown_wishbound', kind: 'piece', tex: [32, 32], tint: '#f0e8c0', glow: true,
    mounts: {
      head: [B('crown_wish', [0, 34, 0], [
        C(-4, 34, -4, 8, 1, 8, 'djinn_crown_wish'),
        C(-4, 32, -3, 1, 2, 1, 'djinn_crown_wish'),
        C(3, 32, -3, 1, 2, 1, 'djinn_crown_wish'),
        C(-1, 31, -4, 1, 3, 1, 'djinn_crown_wish'),
        C(0, 31, 3, 1, 3, 1, 'djinn_crown_wish')
      ])]
    }
  };

  // ---------------------------------------------------------------------------
  // Elemental Lord and Majin Lord: evolved elementals with a commanding presence.
  // They reuse the greater elemental body pieces but get a unique aura and crest.
  // Elemental Lord: bright white-gold aura, taller crest.
  // Majin Lord: dark purple-red aura, jagged crest.
  // Divine Elemental and Divine Majin Elemental: even more ornate versions.
  // These races share the greater_elemental body but differ in aura tint and crest.

  // Elemental Lord crest: taller, more branching than the greater elemental's
  const elCrestRamp = [0xffffff, 0xf0ece0, 0xd8d0b8, 0xb0a888];
  M.el_crest = lit(elCrestRamp);
  M.el_tip = (x, y, w, h) => [0, 255, rgb(edge(x, y, w, h) ? elCrestRamp[1] : elCrestRamp[0])];
  const elTwig = (n, o, len, r, kids) => B(n, o, [C(o[0] - 0.5, o[1], o[2] - 0.5, 1, len, 1, kids && kids.length ? 'el_crest' : 'el_tip')], kids || [], r);
  RF.specs['elemental_lord_crest'] = {
    name: 'elemental_lord_crest', kind: 'piece', tex: [32, 32], tint: '#fff8d0', glow: true,
    mounts: {
      head: [B('crest_el', [0, 32, 1], [
        C(-1, 32, 0.5, 2, 1, 2, 'el_crest'),
        C(-0.5, 33, 0.5, 1, 5, 1, 'el_crest')
      ], [
        elTwig('crest_el_mid', [0, 38, 1], 5, [0, 0, 0], [
          elTwig('crest_el_mid_l', [0, 42, 1], 3, [0, 0, -35]),
          elTwig('crest_el_mid_r', [0, 42, 1], 3, [0, 0, 35])
        ]),
        elTwig('crest_el_l', [0, 37, 1], 4, [0, 0, -40], [
          elTwig('crest_el_l_twig', [0, 41, 1], 2, [0, 0, -45])
        ]),
        elTwig('crest_el_r', [0, 37, 1], 4, [0, 0, 40], [
          elTwig('crest_el_r_twig', [0, 41, 1], 2, [0, 0, 45])
        ])
      ], [15, 0, 0])]
    }
  };

  // Majin Lord crest: jagged, darker
  const mlCrestRamp = [0xd0a0c0, 0xa87898, 0x805870, 0x583848];
  M.ml_crest = lit(mlCrestRamp);
  M.ml_tip = (x, y, w, h) => [0, 255, rgb(edge(x, y, w, h) ? mlCrestRamp[1] : mlCrestRamp[0])];
  const mlTwig = (n, o, len, r, kids) => B(n, o, [C(o[0] - 0.5, o[1], o[2] - 0.5, 1, len, 1, kids && kids.length ? 'ml_crest' : 'ml_tip')], kids || [], r);
  RF.specs['majin_lord_crest'] = {
    name: 'majin_lord_crest', kind: 'piece', tex: [32, 32], tint: '#c088a8', glow: true,
    mounts: {
      head: [B('crest_ml', [0, 32, 1], [
        C(-1, 32, 0.5, 2, 1, 2, 'ml_crest'),
        C(-0.5, 33, 0.5, 1, 4, 1, 'ml_crest')
      ], [
        mlTwig('crest_ml_l', [0, 36, 1], 4, [0, 0, -50], [
          mlTwig('crest_ml_l_jag', [0, 39, 1], 2, [0, 0, 30])
        ]),
        mlTwig('crest_ml_r', [0, 36, 1], 4, [0, 0, 50], [
          mlTwig('crest_ml_r_jag', [0, 39, 1], 2, [0, 0, -30])
        ]),
        mlTwig('crest_ml_mid', [0, 37, 1], 3, [0, 0, 0])
      ], [20, 0, 0])]
    }
  };

  // Divine Elemental aura: bright golden-white energy field
  M.divine_elem_aura = (x, y, w, h, r, face) => {
    const band = Math.sin((x * 2 + y * 3) * 0.6) * 0.5 + 0.5;
    const a = clamp(Math.round(200 * band));
    if (a < 15) return [0, 0, [0, 0, 0]];
    let i = x + y === 0 ? 0 : edge(x, y, w, h) ? 3 : band > 0.5 ? 1 : 2;
    return [0, a, rgb([0xffffff, 0xfff0c0, 0xe8d080, 0xc8a848][i])];
  };
  RF.specs['divine_elemental_aura'] = {
    name: 'divine_elemental_aura', kind: 'piece', tex: [64, 32], tint: '#fff8d0', glow: true,
    mounts: {
      body: [B('divine_aura', [0, 18, 0], [
        C(-6, 8, -4, 12, 18, 8, 'divine_elem_aura')
      ])]
    }
  };

  // Divine Majin aura: dark crimson-purple energy
  M.divine_majin_aura = (x, y, w, h, r, face) => {
    const band = Math.sin((x * 3 + y * 2) * 0.8) * 0.5 + 0.5;
    const a = clamp(Math.round(220 * band));
    if (a < 15) return [0, 0, [0, 0, 0]];
    let i = x + y === 0 ? 0 : edge(x, y, w, h) ? 3 : band > 0.5 ? 1 : 2;
    return [0, a, rgb([0xe0a0c0, 0xc07098, 0x984870, 0x702848][i])];
  };
  RF.specs['divine_majin_aura'] = {
    name: 'divine_majin_aura', kind: 'piece', tex: [64, 32], tint: '#d090b0', glow: true,
    mounts: {
      body: [B('divine_majin_aura', [0, 18, 0], [
        C(-6, 8, -4, 12, 18, 8, 'divine_majin_aura')
      ])]
    }
  };

})();