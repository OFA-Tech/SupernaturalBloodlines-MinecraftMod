// Stage 6, Package 4: the wolf family's own bodies. Mysticism's 38 wolf races were one Tensura direwolf copy with a tint each; here every line (the eight colour fangs, frost,
// guitar, scorch, the star line, the divine wolf) has bodies of ours, one per stage, on the rig of Ranga's wolf (same bone names, so the walk, the howl, the strike and the ears
// work the same). Every texture is a grey ramp and the line's colour is the body's default tint (owner rule: all new art is grey with tint, and the defaults give the intended
// colours): each colour of the line's palette is painted as the grey that, times the tint, comes closest to it.
//   tier 1  fang      lean, a short ruff, bared canines, the line's own ears, tail tip, back marks and flank marks
//   tier 2  mystic    full ruff, longer canines, a glowing brow mark, shoulder studs, a tufted tail, the line's first feature
//   tier 3  spirit    the whole mane, a halo or orbit, the line's own crest (a wave, flames, a fan of rays, shards, rune plates ...), tail and aura at full size, ghostly trails
// Ranga's own bodies (rf_specs_batch4b.js) are not touched. Run through rf_lib.js or rf_offline.js.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const M = RF.materials;
  const B = (n, o, cubes, kids, r) => ({ n, o, cubes: cubes || [], kids: kids || [], r });
  const R = (n) => Math.max(1, Math.round(n));
  const C = (x, y, z, w, h, d, mat) => ({ f: [x, y, z], s: [R(w), R(h), R(d)], mat });
  const sideOf = (s, x, y, z, w, h, d, mat) => C(s < 0 ? -x - R(w) : x, y, z, w, h, d, mat);
  const sides = (fn) => [-1, 1].flatMap(fn);
  const hex = (c) => [c >> 16, (c >> 8) & 255, c & 255];
  const mix = (a, b, t) => { const p = hex(a), q = hex(b); return (Math.round(p[0] + (q[0] - p[0]) * t) << 16) | (Math.round(p[1] + (q[1] - p[1]) * t) << 8) | Math.round(p[2] + (q[2] - p[2]) * t); };
  // the tint of a line: its coat's highlight at full strength (the scorch line leans half way to its lava, "tm"); a colour is painted as the grey g with g * tint closest to it (so the coat is
  // exact, the marks and glows keep their light and dark but take the line's hue: one tint cannot carry two hues)
  const tintOf = (c) => { const p = hex(c), m = Math.max(...p); return p.map((v) => Math.round((v * 255) / m)); };
  const greyOf = (t) => (c) => { const p = hex(c); const g = Math.min(1, (p[0] * t[0] + p[1] * t[1] + p[2] * t[2]) / (t[0] * t[0] + t[1] * t[1] + t[2] * t[2])); const v = Math.round(g * 255); return [v, v, v]; };
  const lit = (x, y, w, h) => (x + y) / Math.max(1, w + h - 2);
  const rim = (x, y, w, h) => (x === w - 1 && w > 2) || (y === h - 1 && h > 2);
  const GAP = [0, 0, [0, 0, 0]];
  const rampMat = (ramp, pick, alpha, hx) => (x, y, w, h, r, face) => { const i = pick(x, y, w, h, r, face); return i < 0 ? GAP : [0, alpha || 255, hx(ramp[i])]; };
  // the accent layer: a second grey texture (same uv layout, <body>_accent.png under textures/entity/race_forms/accents) drawn again over the body at its own tint and full bright
  // (RenderType.eyes, the glow pass of the 4E Ifrit cracks): eyes, flames, lava, notes, bolts, stars, halos. A cube with `acc` is painted there only, not on the coat.
  const AR = [0xffffff, 0xe0e0e0, 0xb4b4b4, 0x808080];
  const accRamp = (pick, alpha) => rampMat(AR, pick, alpha, hex);
  const hash = (x, y, k) => ((x * 73856093) ^ (y * 19349663) ^ (k * 83492791)) >>> 0;

  // ---- the fur patterns of the lines: where the mark ramp replaces the fur on a face of a cube (small faces: they read as texture) ----
  const PAT = {
    none: () => false,
    ember: (x, y) => (x + y * 2) % 5 === 0,
    waves: (x, y) => (y + (x % 4 < 2 ? 0 : 1)) % 3 === 0,
    curls: (x, y) => ((x + y) % 5 === 0 && x % 2 === 0) || (x % 5 === 2 && y % 5 === 3),
    dapple: (x, y) => (x * 7 + y * 13 + x * y * 3) % 11 < 3,
    runes: (x, y) => (x % 4 === 1 && y % 3 === 1) || (x % 4 === 1 && y % 3 === 0 && x > 1) || (x % 4 === 0 && y % 3 === 1),
    shade: (x, y) => (x + y) % 4 === 0 && y % 2 === 0,
    rays: (x, y) => (x * 2 + y) % 7 === 0,
    sparks: (x, y) => (x * 5 + y * 3) % 13 === 0 || (x * 3 + y * 7) % 17 === 0,
    frost: (x, y, w, h) => y >= h - 2 && (x + y) % 2 === 0,
    stripes: (x, y) => y % 3 === 1 && x % 7 !== 3,
    scorch: (x, y, w, h) => y >= h - 3 && (x + y) % 3 !== 0,
    stars: (x, y) => (x * 11 + y * 7) % 19 === 0,
    bolts: (x, y) => (x + y) % 4 === 0 && x % 3 !== 0,
    halo: (x, y) => (x + y * 2) % 6 === 0 && x % 2 === 0,
  };

  // ---- the lines: palettes (highlight, light, base, shade) and what each adds ----
  // fur: coat; light: muzzle, ruff, bib; mark: pattern and brow marks; glow: effects (crests, halos, flames); crest: what stands on the back of a fang and a mystic;
  // spirit: the crest of the top stage (its own silhouette); ear: the ear shape; ruff: the shape of the ruff
  const LINES = {
    red: { at: 0xff8a2a, ma: 1, tc: 0xff6648, fur: [0xc9604a, 0x9e3d30, 0x6e241e, 0x41130f], light: [0xf2c8a8, 0xd9966f, 0xb0654a, 0x7a3a2a], mark: [0xffb04a, 0xff7a2a, 0xd24a14, 0x8a2208], glow: [0xfff0a0, 0xffc040, 0xff7a1a, 0xc23a08], pat: 'ember', crest: 'spikes', spirit: 'flames', halo: 'none', tail: 'flame', extra: 'cracks', paw: 'ember', ear: 'jag', ruff: 'spiky' },
    blue: { at: 0x7adcff, fur: [0x6a9ad0, 0x42709e, 0x2c4c78, 0x192e50], light: [0xd0e8f8, 0xa0c8e8, 0x6f9ccb, 0x46689a], mark: [0xb0f0ff, 0x6ed0f0, 0x2ea0d0, 0x1a6a98], glow: [0xe8fcff, 0x9ae6ff, 0x4ab8e8, 0x2478b0], pat: 'waves', crest: 'fin', spirit: 'wave', halo: 'none', tail: 'fin', extra: 'gillfins', ear: 'fin', ruff: 'long' },
    green: { at: 0xb4f070, fur: [0x78b060, 0x508040, 0x345a2c, 0x1e3a1a], light: [0xdcefb8, 0xb4d890, 0x86b062, 0x56803c], mark: [0xd8f890, 0xa0e060, 0x62b83a, 0x3a7a22], glow: [0xf0ffc0, 0xc0f088, 0x84d050, 0x4a9a2a], pat: 'curls', crest: 'leaves', halo: 'none', tail: 'swirl', extra: 'ribbons', ear: 'tuft', ruff: 'wide' },
    brown: { at: 0xffbe50, fur: [0xa87850, 0x7e5636, 0x583a22, 0x372213], light: [0xe6cfa6, 0xc8a878, 0x9a7a52, 0x6a4e30], mark: [0xd8b078, 0xb08850, 0x8a6234, 0x5a3e1e], glow: [0xe0d8c0, 0xb8a888, 0x8a7a62, 0x5a4e3c], pat: 'dapple', crest: 'plates', halo: 'none', tail: 'club', extra: 'brow', ear: 'round', ruff: 'mantle' },
    black: { at: 0xb89aff, fur: [0x585868, 0x3a3a48, 0x242430, 0x12121a], light: [0x9a9aae, 0x74748a, 0x50506a, 0x30303f], mark: [0xd0d0f0, 0xa0a0d8, 0x7070b8, 0x484890], glow: [0xffffff, 0xd8c8ff, 0x9a7aff, 0x5a3ab8], pat: 'runes', crest: 'spikes', spirit: 'runefloat', halo: 'arcane', tail: 'runes', extra: 'runeplates', ear: 'tall', ruff: 'collar' },
    darkness: { at: 0xc070ff, fur: [0x4a3a60, 0x30264a, 0x1e1630, 0x0e0a1a], light: [0x8a74a8, 0x66528a, 0x483a68, 0x2c2244], mark: [0xc070ff, 0x9040e0, 0x6a22b0, 0x44107a], glow: [0xe0b0ff, 0xb070f0, 0x7a38c8, 0x4a1a90], pat: 'shade', crest: 'tendrils', halo: 'moon', tail: 'wisp', extra: 'tendrils', ear: 'swept', ruff: 'long' },
    light: { at: 0xfff0a0, ma: 1, fur: [0xfff4d0, 0xf0dca0, 0xd8b868, 0xa88a40], light: [0xffffff, 0xfff8e0, 0xf0e0b0, 0xd0b878], mark: [0xfffbe0, 0xffe890, 0xf0c040, 0xc08a14], glow: [0xffffff, 0xfff8c0, 0xffe060, 0xf0b020], pat: 'rays', crest: 'rays', spirit: 'fan', halo: 'sun', tail: 'rays', extra: 'none', ear: 'pointed', ruff: 'bib' },
    purple: { at: 0xe890ff, ma: 1, fur: [0xa070d0, 0x7a4aa8, 0x573080, 0x371a56], light: [0xe8d0f8, 0xc8a0e8, 0x9a6ac0, 0x6a3e90], mark: [0xf0c0ff, 0xd080f8, 0xa848d8, 0x7620a8], glow: [0xffe0ff, 0xf0a0ff, 0xc060f0, 0x8a28c0], pat: 'sparks', crest: 'studs', halo: 'orbit', tail: 'moon', extra: 'none', ear: 'star', ruff: 'wide' },
    frost: { at: 0xa0e8ff, ma: 1, tc: 0xa8d4ff, fur: [0xdcefff, 0xaed4f0, 0x7ab0d8, 0x4a80ac], light: [0xffffff, 0xeaf6ff, 0xc4e2f4, 0x8cb8d8], mark: [0xffffff, 0xd8f4ff, 0x9ae0ff, 0x4ab8e8], glow: [0xffffff, 0xc8f0ff, 0x80d8ff, 0x38a8e0], pat: 'frost', crest: 'crystals', spirit: 'shards', halo: 'none', tail: 'crystal', extra: 'icicles', paw: 'frost', ear: 'crystal', ruff: 'wide' },
    guitar: { at: 0xff70c0, ma: 1, fur: [0xf0d890, 0xd8b45a, 0xb08a32, 0x745a1c], light: [0xfff4d0, 0xf2dc9c, 0xd8b868, 0xa08038], mark: [0x6a5a7a, 0x483a5a, 0x2c2238, 0x160f1e], glow: [0xffc0e8, 0xff80c8, 0xe0409c, 0xa01a68], pat: 'stripes', crest: 'frets', halo: 'notes', tail: 'frets', extra: 'notes', ear: 'droop', ruff: 'mantle' },
    scorch: { at: 0xff7a1a, ma: 1, fur: [0x6a5a54, 0x463a36, 0x2c2422, 0x181210], light: [0xa89088, 0x7e6a62, 0x56463f, 0x342a26], mark: [0xffd070, 0xff9030, 0xd05010, 0x8a2a06], glow: [0xfff0a0, 0xffc030, 0xff6a10, 0xc02a04], tm: 0.5, pat: 'scorch', crest: 'flames', spirit: 'slabs', halo: 'none', tail: 'flame', extra: 'cracks', paw: 'ember', ear: 'flick', ruff: 'spiky' },
    star: { at: 0xffe890, ma: 1, fur: [0x3a4a88, 0x28346a, 0x1a2250, 0x0e1230], light: [0x9ab0e8, 0x6c84c8, 0x485ea0, 0x2c3c78], mark: [0xffffff, 0xfff4c0, 0xffe080, 0xc8a040], glow: [0xffffff, 0xd8e8ff, 0x98b8ff, 0x5a7ad8], pat: 'stars', crest: 'studs', halo: 'none', tail: 'star', extra: 'constellation', ear: 'star', ruff: 'wide' },
    storm: { at: 0xffee40, ma: 1, fur: [0x8a98b0, 0x5e6c88, 0x404e68, 0x28324a], light: [0xdce4f0, 0xb4c0d8, 0x8898b8, 0x5a6a8a], mark: [0xffffff, 0xfff8a0, 0xffe030, 0xc09a08], glow: [0xffffff, 0xc0d8ff, 0x70a0f0, 0x3868c8], pat: 'bolts', crest: 'bolts', spirit: 'zigzag', halo: 'clouds', tail: 'fork', extra: 'bolts', ear: 'flick', ruff: 'long' },
    divine: { at: 0xffc840, ma: 1, tc: 0xffe49a, fur: [0xffffff, 0xfff4d0, 0xf0d890, 0xc8a458], light: [0xffffff, 0xffffff, 0xfff8e8, 0xe8d8b0], mark: [0xffffe0, 0xfff0a0, 0xf0c840, 0xb88a14], glow: [0xffffff, 0xfffbd0, 0xffe880, 0xf0c040], pat: 'halo', crest: 'rays', halo: 'sun', tail: 'rays', extra: 'lightwings', ear: 'tall', ruff: 'bib' },
  };

  const backY = (z) => (z < -1.4 ? 16.6 : z < 3.6 ? 14.8 : 15.2);
  // ring of cubes in a plane (xy: facing the front, xz: flat) round (cx, cy, cz)
  const ring = (cx, cy, cz, rx, ry, plane, n, mat, sz) => {
    const out = []; const seen = new Set();
    for (let i = 0; i < n; i++) {
      const a = (i / n) * Math.PI * 2;
      const u = Math.round(rx * Math.cos(a)), v = Math.round(ry * Math.sin(a));
      const key = u + ',' + v;
      if (seen.has(key)) continue;
      seen.add(key);
      const s = sz || 1;
      out.push(plane === 'xy' ? C(cx + u - s / 2, cy + v - s / 2, cz, s, s, 1, mat) : C(cx + u - s / 2, cy, cz + v - s / 2, s, 1, s, mat));
    }
    return out;
  };

  // ---- one body ----
  function build(name, line, tier, o) {
    o = o || {};
    const L = LINES[line];
    const k = (x) => name + '_' + x;
    const pat = PAT[o.pat || L.pat];
    const T = tintOf(L.tc !== undefined ? L.tc : mix(L.fur[0], L.mark[1], L.tm || 0));
    const hx = greyOf(T);
    const rm = (ramp, pick, alpha) => rampMat(ramp, pick, alpha, hx);
    // ramps: the coat and what is made of it
    const dark = [mix(L.fur[3], 0, 0.1), mix(L.fur[3], 0, 0.3), mix(L.fur[3], 0, 0.5), mix(L.fur[3], 0, 0.65)];
    // fur in strands: 3 px long, running down the sides and front to back on top, lighter at the root end (top, left) and darker at the tip end; the darkest shade only on the seams
    const furPick = (x, y, w, h, r, face) => {
      const off = hash(x, 5, 3) % 3;
      const pos = (y + off) % 3;
      const u = lit(x, y, w, h);
      let i = u < 0.2 ? 0 : u < 0.55 ? 1 : 2;
      if (pos === 0) i -= 1; else if (pos === 2) i += 1;
      if (hash(x, (y + off) / 3 | 0, 11) % 6 === 0) i -= 1;
      i = Math.max(0, Math.min(2, i));
      return rim(x, y, w, h) ? 3 : i;
    };
    M[k('fur')] = (x, y, w, h, r, face) => [0, 255, hx(L.fur[furPick(x, y, w, h, r, face)])];
    M[k('furm')] = (x, y, w, h, r, face) => {
      const i = furPick(x, y, w, h, r, face);
      if ((face === 'left' || face === 'right' || face === 'top') && w >= 5 && h >= 4 && pat(x, y, w, h, face)) return [0, 255, hx(L.mark[Math.min(3, Math.max(1, i + 1))])];
      return [0, 255, hx(L.fur[i])];
    };
    const solid = (ramp, a) => rm(ramp, (x, y, w, h) => (x + y === 0 ? 0 : rim(x, y, w, h) ? 3 : lit(x, y, w, h) < 0.5 ? 1 : 2), a);
    const bright = (ramp, a) => rm(ramp, (x, y, w, h) => (x + y === 0 ? 0 : rim(x, y, w, h) ? 2 : lit(x, y, w, h) < 0.45 ? 0 : 1), a);
    M[k('light')] = solid(L.light);
    // a tuft slab: strands, pale at the top, darkest on its lower edge
    const ruffRow = (ramp) => rm(ramp, (x, y, w, h) => { const pos = (y + hash(x, 9, 3)) % 3; let i = x + y === 0 ? 0 : pos === 0 ? 1 : pos === 1 ? 1 : 2; if (y >= h - 1 && h > 2) i = 3; return i; });
    M[k('ruff1')] = ruffRow(L.light);
    M[k('ruff2')] = ruffRow([L.light[1], L.light[2], L.light[3], L.fur[3]]);
    M[k('ruff3')] = ruffRow([L.light[2], L.light[3], L.fur[2], L.fur[3]]);
    const accPick = (x, y, w, h) => (x + y === 0 ? 0 : rim(x, y, w, h) ? 2 : lit(x, y, w, h) < 0.45 ? 0 : 1);
    // glow, ghost (a fainter glow) and, on the lines with `ma`, the mark cubes are accent: they are not on the coat
    M[k('mark')] = L.ma ? accRamp(accPick) : solid(L.mark);
    M[k('glow')] = accRamp(accPick);
    M[k('ghost')] = accRamp(accPick, 130);
    const accentMats = new Set([k('glow'), k('ghost'), k('eye')]);
    if (L.ma) accentMats.add(k('mark'));
    M[k('mist')] = bright(L.light, 105);
    M[k('dark')] = solid(dark);
    M[k('mouth')] = solid([dark[0], dark[1], dark[2], dark[3]].map((c, i) => mix(c, L.fur[Math.min(3, i + 1)], 0.35)));
    M[k('stone')] = solid([L.light[1], L.light[2], L.light[3], L.fur[3]]);
    M[k('under')] = solid([L.fur[1], L.fur[2], L.fur[3], dark[1]]);
    // the eyes: small bright almonds in the accent colour, a highlight at the inner end
    M[k('eye')] = accRamp((x, y, w, h) => (x === 0 ? 0 : 1));
    M[k('ivory')] = rm([0xfaf6ea, 0xe0d8c2, 0xb0a68e, 0x786f5c], (x, y, w, h) => (x + y === 0 ? 0 : rim(x, y, w, h) ? 3 : lit(x, y, w, h) < 0.5 ? 1 : 2));
    M[k('nose')] = rm([0x2e2a40, 0x1a1726, 0x0f0d17, 0x07060c], (x, y, w, h) => (x + y === 0 ? 0 : rim(x, y, w, h) ? 3 : lit(x, y, w, h) < 0.4 ? 1 : 2));
    M[k('paw')] = o.paw === 'ember' || L.paw === 'ember'
      ? (x, y, w, h, r, face) => (y >= h - 1 || (x + y) % 3 === 0 ? [0, 255, hx(L.mark[1 + ((x + y) % 2)])] : M[k('fur')](x, y, w, h, r, face))
      : L.paw === 'frost' ? (x, y, w, h, r, face) => ((x + y) % 2 === 0 ? [0, 255, hx(L.light[0])] : M[k('fur')](x, y, w, h, r, face)) : M[k('fur')];
    const fur = k('fur'), furm = k('furm'), light = k('light'), glow = k('glow'), ghost = k('ghost'), mark = k('mark'), darkM = k('dark'), stone = k('stone'), under = k('under');
    const ivory = k('ivory'), nose = k('nose'), eye = k('eye');

    // plates painted with a picture on their flanks (a 1-thick cube): lines of a constellation, notes, lava cracks
    // (the paint function gives a shade 0..3 of the accent ramp and an optional alpha; the plate is on the accent layer)
    const plateMat = (key, paint) => {
      M[k(key)] = (x, y, w, h, r, face) => {
        if (face !== 'left' && face !== 'right') return GAP;
        const c = paint(face === 'left' ? x : w - 1 - x, y, w, h);
        return c ? [0, c[1] === undefined ? 255 : c[1], hex(AR[c[0]])] : GAP;
      };
      accentMats.add(k(key));
      return k(key);
    };
    // a plate painted on its front and back faces (a rune): a border and the picture, a faint field
    const facePlate = (key, rows) => {
      M[k(key)] = (x, y, w, h, r, face) => {
        if (face !== 'front' && face !== 'back') return [0, 120, hex(AR[3])];
        if (x === 0 || y === 0 || x === w - 1 || y === h - 1) return [0, 255, hex(AR[2])];
        return rows[y - 1] && rows[y - 1][x - 1] === 'X' ? [0, 255, hex(AR[0])] : [0, 120, hex(AR[3])];
      };
      accentMats.add(k(key));
      return k(key);
    };

    // ---- legs, as Ranga's rig ----
    const clawLen = tier;
    const paw = k('paw');
    const frontLeg = (s) => {
      const x = s * 3.1;
      const id = 'leg_f' + (s < 0 ? 'r' : 'l');
      return B(id, [x, 13.4, -6.4], [C(x - 1.5, 7.2, -7.9, 3, 6, 3, fur), C(x - 2, 11.4, -8.1, 4, 3, 3, fur)], [
        B(id + '_low', [x, 7.4, -6.4], [C(x - 1, 1.4, -7.6, 2, 6, 2, fur), C(x - 1.5, 0, -9.4, 3, 2, 4, paw),
          ...[-1, 0, 1].map((dx) => C(x + dx - 0.5, 0, -9.4 - clawLen + 0.5, 1, 1, clawLen, ivory))])]);
    };
    const hindLeg = (s) => {
      const x = s * 3.4;
      const id = 'leg_b' + (s < 0 ? 'r' : 'l');
      return B(id, [x, 14.6, 6.8], [C(x - 2, 8.4, 4.6, 4, 6, 5, fur)], [
        B(id + '_low', [x, 8.8, 7.4], [C(x - 1, 1.4, 6.5, 2, 7, 2, fur), C(x - 1.5, 0, 3.8, 3, 2, 5, paw),
          ...[-1, 0, 1].map((dx) => C(x + dx - 0.5, 0, 3.8 - clawLen + 0.5, 1, 1, clawLen, ivory))], [], [-22, 0, 0])], [12, 0, 0]);
    };

    // ---- the mane: tufts swept down and back, a dark root to a pale tip ----
    const tuft = (x, y, z, dx, slabs) => [C(x - 2, y - 2, z, 4, 2, 3, k('ruff3')), C(x - 2 + dx * 0.4, y - 4, z + 1, 4, 2, 3, k('ruff2')), C(x - 1.5 + dx * 0.8, y - 6, z + 2, 3, 2, 3, k('ruff2')), C(x - 1 + dx * 1.2, y - 8, z + 3, 2, 2, 3, k('ruff1'))].slice(0, slabs);
    // the ruff of the line: how far out and how long the cheek tufts hang, and what else the fang wears round the neck
    const rs = L.ruff;
    const cheekSlabs = tier === 1 ? (rs === 'long' || rs === 'wide' ? 3 : 2) : 4;
    const cheekX = rs === 'wide' ? 5.4 : 4.6;
    const cheek = sides((s) => tuft(s * cheekX, 22, -15, s * 0.6, cheekSlabs));
    const ruffExtra = [];
    if (rs === 'spiky') sides((s) => { ruffExtra.push(sideOf(s, cheekX + 1.4, 20.2, -14.6, 2, 1, 1, k('ruff1')), sideOf(s, cheekX + 2.4, 21.4, -14.2, 2, 1, 1, k('ruff1')), sideOf(s, cheekX + 3.2, 22.4, -13.8, 1, 1, 1, k('ruff2'))); return []; });
    if (rs === 'collar' && tier === 1) ruffExtra.push(...[-4, 0, 4].flatMap((x) => tuft(x, 22, -7, Math.sign(x) * 0.6, 3)));
    if (rs === 'mantle' && tier === 1) ruffExtra.push(...[-4.4, -1.5, 1.5, 4.4].flatMap((x) => tuft(x, 19.5, -2.5, Math.sign(x) * 0.5, 3)));
    if (rs === 'long' && tier === 1) ruffExtra.push(...[-3.6, 3.6].flatMap((x) => tuft(x, 24, -11.5, Math.sign(x) * 0.5, 3)));
    const nape = tier >= 2 ? [-3.6, 0, 3.6].flatMap((x) => tuft(x, 24, -11.5, Math.sign(x) * 0.5, 4)) : [];
    const neckRow = tier >= 2 ? [-4, 0, 4].flatMap((x) => tuft(x, 22, -7, Math.sign(x) * 0.6, 4)) : [];
    const withers = tier >= 3 ? [-4.4, -1.5, 1.5, 4.4].flatMap((x) => tuft(x, 19.5, -2.5, Math.sign(x) * 0.5, 4)) : [];
    const bib = tier >= 2 ? [-2.6, 0, 2.6].flatMap((x) => [C(x - 1.5, 11.5, -11.4, 3, 4, 2, k('ruff1')), C(x - 1, 9, -11, 2, 3, 2, k('ruff2')), ...(tier >= 3 ? [C(x - 0.5, 7.4, -10.6, 1, 2, 2, k('ruff3'))] : [])])
      : rs === 'bib' ? [C(-2.5, 11.5, -11.2, 5, 4, 2, k('light')), C(-1.5, 9.2, -11, 3, 3, 2, k('ruff1'))] : [C(-1.5, 11.5, -11.2, 3, 4, 2, k('light'))];

    // ---- what the line adds: collected per bone ----
    const add = { body: [], head: [], tail3: [], tail2: [], bones: [], neck: [] };
    const spike = (z, h, mat, w) => { const ww = w || 2; return [C(-ww / 2, backY(z), z, ww, h, 2, mat), C(-0.5, backY(z) + h, z + 0.5, 1, Math.max(1, h - 1), 1, mat)]; };
    const crest = (style, cnt, mats) => {
      const zs = tier === 1 ? [-4, 3] : tier === 2 ? [-7, -2, 4] : [-8, -5, -2, 1, 4, 7];
      zs.slice(0, cnt).forEach((z, i) => {
        const by = backY(z);
        const grow = tier === 3 ? 1 : 0;
        switch (style) {
          case 'spikes': add.body.push(...spike(z, 3 + grow * 2 + (i % 2), mats[0], 3), C(-0.5, backY(z) + 6 + grow * 2, z + 0.5, 1, 2, 1, mats[1])); break;
          case 'fin': add.body.push(C(-0.5, by, z, 1, 4 + grow * 3 - (i > 3 ? 1 : 0), 3, mats[0]), C(-0.5, by + 4 + grow * 3 - (i > 3 ? 1 : 0), z + 1, 1, 2, 2, mats[1])); break;
          case 'leaves': add.body.push(C(-1.5, by, z, 3, 1, 2, mats[0]), C(-1, by + 1, z + 0.5, 2, 1 + grow, 1, mats[1]), C(-0.5, by + 2 + grow, z + 0.5, 1, 1 + grow, 1, mats[1])); break;
          case 'plates': add.body.push(C(i % 2 ? -3 : -2.5, by - 0.5, z, 5 + (i % 2), 3 + grow, 3, stone), C(-1.5, by + 2.5 + grow, z + 0.5, 3, 2, 2, stone)); break;
          case 'tendrils': add.body.push(C(-1, by, z, 2, 3 + grow, 1, mats[1]), C(-0.5, by + 3 + grow, z + 1, 1, 3, 1, mats[1]), C(-0.5, by + 5 + grow, z + 2, 1, 2, 1, mats[1])); break;
          case 'rays': add.body.push(C(-2.5, by - 0.5, z, 5, 1, 2, under), C(-2.5 + (i % 2 ? 1 : 0), by + 0.5, z, 1, 3 + grow, 1, mats[0]), C(1.5 - (i % 2 ? 1 : 0), by + 0.5, z, 1, 4 + grow, 1, mats[0]), C(-0.5, by + 1, z, 1, 5 + grow * 2, 1, mats[1])); break;
          case 'studs': add.body.push(C(-1.5, by, z, 3, 2, 3, mats[0]), C(-0.5, by + 2, z + 1, 1, 2 + grow * 2, 1, mats[1])); break;
          case 'crystals': add.body.push(C(-1.5, by, z, 3, 3 + grow, 3, mats[1]), C(-1, by + 3 + grow, z + 0.5, 2, 3 + grow * 2, 2, mats[0]), ...(i % 2 ? [C(0.5, by, z + 1, 1, 1 + grow, 1, mats[1])] : [])); break;
          case 'frets': add.body.push(C(-2.5, by, z, 5, 2, 1, mats[0]), C(-2, by + 2, z, 4, 1, 1, mats[1])); break;
          case 'flames': add.body.push(C(-1.5, by, z, 3, 3 + grow, 2, mats[1]), C(-1, by + 3 + grow, z, 2, 3 + grow * 2, 1, mats[0]), C(-0.5, by + 2, z + 1, 1, 3, 1, mats[0])); break;
          case 'bolts': add.body.push(C(i % 2 ? 0 : -1, by, z, 2, 3, 1, mats[0]), C(i % 2 ? -2 : 0, by + 3, z, 2, 3, 1, mats[0]), C(i % 2 ? 0 : -1, by + 6, z, 1, 2 + grow, 1, mats[1])); break;
          default: break;
        }
      });
    };
    // the crests of the top stage: each its own silhouette, named after its element
    const spiritCrest = (style, mats) => {
      const b = add.body;
      const [mk, gl] = mats;
      switch (style) {
        case 'wave': {
          // a breaking wave: it climbs from the tail to the shoulders and curls over forwards, foam on its lip
          [[8, 0], [6, 1], [4, 2], [2, 3], [0, 4], [-2, 5], [-4, 6], [-6, 7], [-7.5, 8], [-8.5, 7.5], [-9, 6]].forEach(([z, dy], i, a) => b.push(C(-1, backY(z) + dy, z, 2, 2, 2, i > a.length - 4 ? gl : mk)));
          [[0, 6], [-3, 8], [-6, 10]].forEach(([z, dy]) => b.push(C(-0.5, backY(z) + dy, z, 1, 1, 1, ghost)));
          sides((s) => { b.push(sideOf(s, 1, backY(2) + 1, 2, 1, 2, 3, gl), sideOf(s, 1, backY(-3) + 3, -3, 1, 2, 3, gl)); return []; });
          break;
        }
        case 'flames': {
          // tongues that lean back and flicker from side to side
          [[-7, 4], [-3, 6], [1, 7], [5, 5], [9, 3]].forEach(([z, lv]) => {
            for (let j = 0; j < lv; j++) b.push(C(-1.5 + (j % 2 ? 0.5 : -0.5) * (j > 0 ? 1 : 0), backY(z) + j * 2, z + j * 1.2, Math.max(1, 3 - (j >= 2 ? 1 : 0) - (j >= 4 ? 1 : 0)), 2, 2, j < 2 ? mk : gl));
          });
          break;
        }
        case 'fan': {
          // rays fanned out from the shoulders like a sun behind the back
          [[-4, 1], [3, 0.62]].forEach(([z0, sc]) => [-72, -48, -24, 0, 24, 48, 72].forEach((deg, i) => {
            const a = (deg * Math.PI) / 180, len = Math.round([5, 7, 9, 11, 9, 7, 5][i] * sc);
            for (let r = 2; r <= len; r++) b.push(C(Math.round(Math.sin(a) * r) - 0.5, backY(z0) + Math.round(Math.cos(a) * r), z0, 1, 1, 2, r > len - 2 ? gl : mk));
          }));
          break;
        }
        case 'shards': {
          // ice shards that lean back over the tail
          [[-8, 4, -1], [-4, 6, 1], [0, 7, -1], [4, 5, 1], [8, 3, 0]].forEach(([z, lv, xo]) => {
            for (let j = 0; j < lv; j++) b.push(C(-1.5 + xo, backY(z) + j * 2, z + j * 1.2, Math.max(1, 3 - (j >= lv - 2 ? 1 : 0) - (j >= lv - 1 ? 1 : 0)), 2, 2, j % 3 === 2 ? gl : mk));
          });
          break;
        }
        case 'slabs': {
          // broad plates of hot rock with glowing seams between them, and lava running down the flanks
          [-8, -3, 2, 7].forEach((z) => {
            b.push(C(-3, backY(z) - 0.5, z, 6, 2, 3, darkM), C(-2.5, backY(z) + 1.5, z + 0.5, 5, 1, 2, stone), C(-2.5, backY(z) - 0.5, z + 3, 5, 2, 2, gl));
            sides((s) => { b.push(sideOf(s, 3, backY(z) - 4, z + 1, 1, 3, 1, mk)); return []; });
          });
          break;
        }
        case 'zigzag': {
          // bolts that zig-zag up from the back
          [[-6, 4], [0, 5], [6, 4]].forEach(([z, n]) => {
            for (let j = 0; j < n; j++) b.push(C(j % 2 ? -0.5 : -2.5, backY(z) + j * 3, z, 3, 3, 1, j === n - 1 ? gl : mk));
          });
          break;
        }
        case 'runefloat': {
          // rune plates that hover over the back
          const rows = ['.X.', 'XXX', '.X.'];
          facePlate('runef', rows);
          [[-8, 5], [-4, 8], [0, 9], [4, 8], [8, 5]].forEach(([z, dy]) => b.push(C(-2.5, backY(z) + dy, z, 5, 5, 1, k('runef')), C(-0.5, backY(z) + dy - 2, z, 1, 1, 1, gl)));
          break;
        }
        default: break;
      }
    };
    // the ears: a shape of the line (a fang's ears are the first thing to tell its line)
    const earCubes = (style, s) => {
      const f = (x, y, z, w, h, d, m) => sideOf(s, x, y, z, w, h, d, m);
      const th = tier === 3 ? 3 : 2;
      const tipM = tier >= 2 ? mark : fur;
      switch (style) {
        case 'round': return [f(1.2, 25.5, -13.6, 3, 2, 2, fur), f(1.7, 27.5, -13.6, 2, 1, 2, fur), f(1.7, 25.7, -14.2, 2, 1, 1, light)];
        case 'tuft': return [f(1.4, 25.5, -13.6, 2, 3, 2, fur), f(1.9, 28.5, -13.2, 1, th, 1, tipM), f(3.4, 27.5, -13.2, 1, 2, 1, tipM), f(0.9, 27.8, -13.2, 1, 2, 1, tipM)];
        case 'swept': return [f(1.4, 25.5, -13.2, 2, 2, 3, fur), f(1.6, 26.5, -10.4, 1, 1, 3, tipM), f(1.9, 27, -7.6, 1, 1, 2 + tier, tipM)];
        case 'fin': return [f(1.4, 25.5, -13.8, 1, 4, 4, fur), f(2.4, 26, -13.4, 1, 3, 3, tipM), f(1.4, 29.5, -13.4, 1, 1, 2, tipM)];
        case 'tall': return [f(1.6, 25.5, -13, 2, 4, 1, fur), f(2.1, 29.5, -13, 1, th + 1, 1, tier >= 2 ? glow : fur)];
        case 'star': return [f(1.4, 25.5, -13.6, 2, 3, 2, fur), f(1.9, 28.5, -13.2, 1, 2, 1, tipM), f(1.4, 29.7, -13.2, 3, 1, 1, glow)];
        case 'crystal': return [f(1.4, 25.5, -13.6, 2, 3, 2, fur), f(1.4, 28.5, -13.4, 1, 3, 1, glow), f(2.4, 28.5, -13, 1, 2, 1, mark)];
        case 'droop': return [f(1.4, 25.5, -13.6, 2, 2, 2, fur), f(3.4, 24.5, -13.6, 1, 2, 2, fur), f(3.9, 23.5, -13.4, 1, 1, 1, tipM)];
        case 'jag': return [f(1.4, 25.5, -13.6, 2, 3, 2, fur), f(1.4, 28.5, -13.4, 1, th, 1, tipM), f(2.4, 28.5, -13.4, 1, 1, 1, tipM)];
        case 'flick': return [f(1.4, 25.5, -13.6, 2, 3, 2, fur), f(1.9, 28.5, -13.2, 1, 1, 1, tipM), f(2.4, 29.5, -13.0, 1, th, 1, tier >= 2 ? glow : fur)];
        default: return [f(1.4, 25.5, -13.6, 2, 3, 2, fur), f(1.9, 28.5, -13.2, 1, th, 1, tipM)];
      }
    };
    const tailBits = (style) => {
      const t3 = add.tail3;
      switch (style) {
        case 'flame': t3.push(C(-1, 14.8, 17.6, 2, 3, 2, glow), C(-0.5, 17.8, 18, 1, 2, 1, mark), C(-1.5, 14.2, 19.5, 1, 2, 1, glow), C(0.5, 14.2, 19.5, 1, 2, 1, glow)); if (tier === 3) t3.push(C(-1, 17.8, 18.5, 2, 3, 1, glow), C(-0.5, 20.8, 18.5, 1, 2, 1, glow), C(-1, 12.5, 22, 2, 2, 3, ghost), C(-0.5, 12.5, 25, 1, 2, 2, ghost)); break;
        case 'fin': t3.push(C(-3, 11.6, 19, 6, 1, 4, mark), C(-2, 12.6, 20, 4, 1, 3, glow), C(-0.5, 14.8, 18, 1, 2, 3, mark)); if (tier === 3) t3.push(C(-4, 11.4, 23, 8, 1, 4, ghost), C(-0.5, 12.4, 22, 1, 3, 3, glow)); break;
        case 'swirl': t3.push(C(-3, 12.4, 19, 2, 2, 2, ghost), C(1, 14.8, 20, 2, 2, 2, ghost), C(-2, 16.4, 19, 2, 1, 2, ghost)); if (tier === 3) t3.push(C(-2, 11.8, 22.5, 4, 2, 2, ghost), C(-3, 14, 24.5, 2, 2, 2, ghost), C(1, 16.8, 23, 2, 2, 2, ghost)); break;
        case 'club': t3.push(C(-2, 10.4, 20, 4, 4, 4, stone), C(-1, 14.4, 21, 2, 1, 2, stone), C(-2.5, 11, 19.5, 1, 2, 2, stone)); break;
        case 'runes': t3.push(C(-1.5, 14.8, 18, 3, 1, 1, glow), C(-0.5, 15.8, 18, 1, 1, 1, glow)); if (tier === 3) t3.push(C(-1, 11, 23, 2, 2, 2, ghost), C(-0.5, 12, 26, 1, 1, 1, ghost)); break;
        case 'wisp': t3.push(C(-1, 11.4, 22, 2, 2, 3, ghost), C(-0.5, 11.8, 25.5, 1, 1, 3, ghost)); if (tier === 3) t3.push(C(-1.5, 12.8, 22.5, 3, 3, 3, ghost), C(-1, 12.4, 26, 2, 2, 4, ghost), C(-0.5, 12.2, 30, 1, 1, 3, ghost)); break;
        case 'rays': t3.push(C(-1.5, 14.8, 18, 1, 3, 1, glow), C(0.5, 14.8, 18, 1, 3, 1, glow), C(-0.5, 14.8, 19, 1, 4, 1, mark)); if (tier === 3) t3.push(C(-3, 11.8, 22, 6, 1, 1, ghost), C(-0.5, 9.8, 22, 1, 5, 1, ghost)); break;
        case 'moon': t3.push(C(-1, 14.8, 18, 2, 1, 2, glow), C(-1, 15.8, 18, 1, 1, 2, glow), C(0, 17.8, 18, 1, 1, 2, glow)); if (tier === 3) t3.push(C(-0.5, 11.8, 23, 1, 1, 2, ghost)); break;
        case 'crystal': t3.push(C(-1, 14.8, 17.6, 2, 2, 2, glow), C(-0.5, 16.8, 18, 1, 3, 1, mark), C(-2.5, 11.4, 21, 1, 3, 1, glow), C(1.5, 11.4, 21, 1, 3, 1, glow)); if (tier === 3) t3.push(C(-1.5, 11.5, 23, 3, 3, 3, glow), C(-0.5, 14.5, 24, 1, 3, 1, mark)); break;
        case 'frets': t3.push(C(-2, 11.6, 18.1, 4, 3, 1, darkM), C(-2, 11.6, 20.5, 4, 3, 1, darkM), C(-1.5, 11, 21.8, 3, 1, 1, mark)); if (tier === 3) t3.push(C(-0.5, 11.8, 23, 1, 2, 6, ghost)); break;
        case 'star': t3.push(C(-0.5, 11.4, 22, 1, 3, 1, glow), C(-1.5, 12.4, 22, 3, 1, 1, glow), C(-0.5, 12.4, 21.5, 1, 1, 1, mark)); if (tier === 3) t3.push(C(-2, 11, 24, 4, 1, 1, ghost)); break;
        case 'fork': t3.push(C(-1.5, 14.8, 17.6, 1, 3, 1, mark), C(0.5, 14.8, 18.6, 1, 3, 1, mark), C(-1.5, 17.8, 18.6, 1, 2, 1, glow), C(0.5, 17.8, 19.6, 1, 2, 1, glow), C(-0.5, 19.8, 19, 1, 1, 1, glow)); if (tier === 3) t3.push(C(-1, 11.4, 22.5, 2, 2, 3, ghost), C(0, 10.4, 25.5, 1, 2, 2, ghost)); break;
        default: break;
      }
    };
    const haloBits = (style) => {
      // behind the head (the head's own frame): a disc facing the front
      const h = add.head;
      switch (style) {
        case 'arcane': h.push(...ring(0, 22, -9.5, 6, 6, 'xy', 20, glow), ...[[0, 3], [0, -3], [3, 0], [-3, 0]].map(([x, y]) => C(x - 0.5, 22 + y - 0.5, -9.5, 1, 1, 1, mark)), C(-0.5, 28.5, -9.5, 1, 2, 1, glow)); break;
        case 'moon': h.push(...ring(0, 22, -9.5, 6, 6, 'xy', 28, ghost).filter((c) => c.f[0] < 1.5), ...ring(1, 22, -9.5, 5, 5, 'xy', 24, ghost).filter((c) => c.f[0] < -1), C(-4, 22.5, -10, 2, 2, 1, glow), C(3.5, 24, -9.5, 1, 1, 1, glow)); h.push(C(-0.5, 25.5, -17.5, 1, 2, 1, glow), C(-1.5, 26.5, -17.5, 1, 1, 1, ghost), C(0.5, 26.5, -17.5, 1, 1, 1, ghost)); break;
        case 'sun': h.push(...ring(0, 22, -9.5, 5, 5, 'xy', 24, glow, 1), ...[0, 1, 2, 3, 4, 5, 6, 7].map((i) => { const a = (i / 8) * Math.PI * 2; return C(Math.round(8 * Math.cos(a)) - 0.5, 22 + Math.round(8 * Math.sin(a)) - 0.5, -9.5, 1, 1, 1, mark); }), ...[0, 1, 2, 3].map((i) => { const a = (i / 4) * Math.PI * 2 + Math.PI / 4; return C(Math.round(6.5 * Math.cos(a)) - 0.5, 22 + Math.round(6.5 * Math.sin(a)) - 0.5, -9.5, 1, 1, 1, glow); })); break;
        case 'clouds': h.push(C(-6, 19, -12, 4, 3, 4, k('mist')), C(2, 19, -12, 4, 3, 4, k('mist')), C(-5, 22, -11, 3, 3, 3, k('mist')), C(2, 22, -11, 3, 3, 3, k('mist')), C(-3, 26, -11, 6, 2, 3, k('mist')), C(-0.5, 27, -17.5, 1, 2, 1, mark), C(-1.5, 25.5, -17.5, 1, 1, 1, mark), C(0.5, 24.5, -17.5, 1, 1, 1, mark)); break;
        case 'orbit': break;
        case 'notes': break;
        default: break;
      }
    };
    const extraBits = (style) => {
      const b = add.body;
      switch (style) {
        case 'cracks': sides((s) => { b.push(C(s < 0 ? -5 : 4, 9.6, -8, 1, 6, 6, plateMat('crack', (x, y, w, h) => ((x + y * 2) % 4 === 0 || (x * 2 + y) % 7 === 0 ? [(x + y) % 2] : y % 3 === 1 && x % 2 === 0 ? [2, 200] : null))), C(s < 0 ? -5 : 4, 10.2, 4, 1, 4, 5, k('crack'))); return []; }); break;
        case 'gillfins': sides((s) => { add.head.push(sideOf(s, 4.4, 20.4, -15.8, 1, 3, 3, mark), sideOf(s, 4.4, 18.6, -15.2, 1, 2, 2, glow)); return []; }); break;
        case 'ribbons': sides((s) => { b.push(sideOf(s, 4.2, 14, -6, 1, 1, 3, ghost), sideOf(s, 5.2, 14.5, -3, 1, 1, 4, ghost), sideOf(s, 6.4, 15, 1, 1, 1, 4, ghost)); if (tier === 3) b.push(sideOf(s, 7.4, 13.6, 5, 1, 1, 5, ghost), sideOf(s, 8.6, 14.4, 10, 1, 1, 4, ghost), sideOf(s, 5, 12, -4, 1, 1, 4, ghost)); return []; }); break;
        case 'brow': add.head.push(C(-3, 24.2, -17.6, 6, 1, 1, stone), ...(tier === 3 ? [C(-3.5, 23.2, -17.6, 1, 1, 1, stone), C(2.5, 23.2, -17.6, 1, 1, 1, stone)] : [])); break;
        case 'runeplates': sides((s) => { b.push(C(s < 0 ? -5 : 4, 10, -7, 1, 5, 5, plateMat('rune', (x, y, w, h) => ((x === 2 && y >= 1 && y <= 3) || (y === 2 && x >= 1 && x <= 3) || (x === 0 && y === 0) || (x === 4 && y === 4) ? [1] : (x + y) % 5 === 1 ? [3, 210] : null)))); return []; }); break;
        case 'tendrils': sides((s) => { b.push(sideOf(s, 4.2, 15, -7, 1, 2, 3, ghost), sideOf(s, 5, 13, -5, 1, 2, 4, ghost), sideOf(s, 5.8, 11.4, -2, 1, 2, 5, ghost)); if (tier === 3) b.push(sideOf(s, 6.4, 14, 3, 1, 2, 6, ghost), sideOf(s, 7.6, 12.6, 8, 1, 2, 5, ghost), sideOf(s, 8.6, 11.2, 12, 1, 2, 4, ghost)); return []; }); break;
        case 'icicles': add.head.push(C(-3, 14.5, -15.5, 1, 2, 1, glow), C(-1, 14, -15.5, 1, 3, 1, glow), C(1, 14.5, -15.5, 1, 2, 1, glow), C(2.5, 14, -15.5, 1, 3, 1, glow)); if (tier === 3) sides((s) => { b.push(sideOf(s, 3, 7.5, -9, 1, 2, 1, glow), sideOf(s, 2, 7, -5, 1, 3, 1, glow), sideOf(s, 3, 7.5, -1, 1, 2, 1, glow)); return []; }); break;
        case 'notes': sides((s) => { b.push(C(s < 0 ? -5 : 4, 9, -7, 1, 7, 5, plateMat('note', (x, y, w, h) => { const rows = ['..XX.', '..XXX', '..X..', '..X..', '.XX..', 'XXX..', '.X...']; return rows[y] && rows[y][x] === 'X' ? [0] : null; }))); return []; }); break;
        case 'constellation': sides((s) => { b.push(C(s < 0 ? -5 : 4, 9.6, -8, 1, 6, 7, plateMat('const', (x, y, w, h) => {
          const pts = [[1, 1], [3, 2], [5, 1], [5, 4], [2, 4], [0, 3]];
          for (const [px, py] of pts) if (x === px && y === py) return [0];
          const segs = [[0, 1], [1, 2], [1, 3], [3, 4], [4, 5]];
          for (const [a, c] of segs) { const [x0, y0] = pts[a], [x1, y1] = pts[c]; const n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0)); for (let i = 1; i < n; i++) if (Math.round(x0 + ((x1 - x0) * i) / n) === x && Math.round(y0 + ((y1 - y0) * i) / n) === y) return [2, 215]; }
          return null;
        }))); return []; }); add.head.push(C(-0.5, 22.5, -17.5, 1, 3, 1, mark), C(-1.5, 23.5, -17.5, 3, 1, 1, mark)); break;
        case 'bolts': sides((s) => { b.push(sideOf(s, 4.2, 12.4, -6, 1, 2, 1, mark), sideOf(s, 4.2 + 1, 10.4, -6.5, 1, 2, 1, mark), sideOf(s, 4.2, 8.4, -7, 1, 2, 1, glow)); if (tier === 3) b.push(sideOf(s, 4.2, 12.4, 2, 1, 2, 1, mark), sideOf(s, 5.2, 10.4, 1.5, 1, 2, 1, mark), sideOf(s, 4.2, 8.4, 1, 1, 2, 1, glow)); return []; }); break;
        case 'lightwings': sides((s) => { for (let i = 0; i < 5; i++) { b.push(sideOf(s, 3 + i * 1.6, 15.5 + i * 1.8 - (i > 2 ? i - 2 : 0), 0.5 + i * 0.4, 1, 3 + (i < 3 ? i : 2) + 1, 3, i % 2 ? glow : ghost)); } return []; }); break;
        default: break;
      }
    };

    // ---- the line's features, by tier ----
    const crestMats = [mark, glow];
    // on a line whose mark is accent the coat-coloured parts of a crest are `under` and the glowing ones the accent
    const accCrest = { spikes: [under, glow], flames: [glow, darkM], frets: [under, glow], studs: [under, glow], rays: [glow, glow], bolts: [glow, glow], crystals: [glow, under] };
    const crestStyleMats = L.crest === 'tendrils' || L.crest === 'plates' ? [darkM, ghost] : L.ma ? accCrest[L.crest] : crestMats;
    if (tier === 3 && L.spirit) spiritCrest(L.spirit, crestMats); else crest(L.crest, tier === 1 ? 2 : tier === 2 ? 3 : 6, crestStyleMats);
    if (tier >= 2) {
      add.head.push(C(-0.5, 22.5, -17.5, 1, tier === 2 ? 2 : 3, 1, glow));
      if (tier === 3) add.head.push(C(-1.5, 23.5, -17.5, 3, 1, 1, mark));
      sides((s) => { add.body.push(sideOf(s, 3.4, 16.6, -7, 2, 1, 2, mark), sideOf(s, 3.8, 17.6, -6.5, 1, 1 + (tier - 1), 1, glow)); return []; });
      extraBits(L.extra);
      if (tier === 3) haloBits(L.halo);
    }
    tailBits(L.tail);
    if (tier === 1 && (L.extra === 'notes' || L.extra === 'cracks' || L.extra === 'constellation')) extraBits(L.extra);
    // a fang's flanks carry the line's pattern in raised marks, so the line reads from a distance
    if (tier === 1 && !['notes', 'cracks', 'constellation'].includes(L.extra)) {
      const fp = PAT[L.pat];
      sides((s) => { add.body.push(C(s < 0 ? -5 : 4, 9.6, -8.5, 1, 6, 8, plateMat('flank', (x, y, w, h) => (fp(x, y, w, h) ? [L.mark[1 + ((x + y) & 1)]] : null)))); return []; });
    }
    if (tier >= 2 && L.halo === 'notes') {
      const notesBone = B('spin_notes', [0, 13, 0], [], [], [0, 0, 0]);
      const pos = [[0, 22, 9], [6.5, 18, 6], [-6.5, 20, 0], [-4.5, 23, -8], [5, 24, -6]];
      pos.slice(0, tier === 3 ? 5 : 2).forEach(([x, y, z]) => notesBone.cubes.push(C(x, y, z, 1, 2, 1, glow), C(x + 1, y + 2, z, 1, 1, 1, glow), C(x - 1, y - 1, z, 2, 1, 1, glow)));
      add.bones.push(notesBone);
    }
    if (tier === 3 && L.halo === 'orbit') {
      const ringBone = B('spin_ring', [0, 13, 0], [...ring(0, 11, 0, 10, 12, 'xz', 28, glow, 1), ...ring(0, 11, 0, 10, 12, 'xz', 14, ghost, 2), C(9, 10.5, 0, 2, 2, 2, mark), C(-12, 10.5, 2, 2, 2, 2, mark)], []);
      add.bones.push(B('orbit', [0, 13, 0], [], [ringBone], [0, 0, 14]));
    }
    if (tier === 3 && line === 'guitar') {
      add.body.push(C(-0.5, 17.6, -8, 1, 1, 18, ghost), C(-1.5, 17.6, -8, 1, 1, 16, ghost), C(0.5, 17.6, -8, 1, 1, 16, ghost), C(-2.5, 17, -8, 1, 1, 14, ghost), C(1.5, 17, -8, 1, 1, 14, ghost));
      sides((s) => { add.body.push(...ring(s < 0 ? -5 : 4.5, 12.5, -1, 2, 2, 'xy', 8, glow).map((c) => ({ f: [c.f[0] + 0, c.f[1], c.f[2]], s: [1, 1, 1], mat: c.mat }))); return []; });
    }
    if (tier === 3 && line === 'divine') {
      // the outer ring of the halo is a shade darker than the inner one, so the head stands out from the crest and the halo
      add.head.push(...ring(0, 22, -8.5, 9, 9, 'xy', 36, glow), ...ring(0, 22, -8.5, 10, 10, 'xy', 20, mark));
    }

    // ---- the whole body ----
    const strike = B('strike', [0, 15, -7], [], [
      B('howl', [0, 16, -9], [], [
        B('neck', [0, 18, -10.5], [C(-3, 14.6, -11.6, 6, 5, 5, fur), C(-2.5, 17.6, -13.2, 5, 4, 4, fur), ...neckRow, ...add.neck], [
          B('head', [0, 20, -12], [
            // skull wider than the snout; a dark brow band with two bright eyes, a nose bridge, a stepped snout narrowing to a dark nose pad, a mouth line
            C(-4, 17.5, -17, 8, 8, 6, fur),
            ...sides((s) => [sideOf(s, 0.5, 23.4, -17.3, 3, 1, 1, darkM), sideOf(s, 1, 21.4, -17.3, 2, 1, 1, eye), sideOf(s, 2, 22.4, -17.3, 1, 1, 1, eye)]),
            C(-1, 20.5, -19.5, 2, 1, 2, fur),
            C(-2, 17.5, -20, 4, 3, 3, light), C(-1.5, 17.8, -22, 3, 2, 2, light), C(-1, 18.8, -22.3, 2, 1, 1, nose), C(-1.5, 17.8, -22.2, 3, 1, 1, k('mouth')),
            ...sides((s) => [sideOf(s, 1.5, 17.5 - (tier === 1 ? 2 : 3), -19.5, 1, tier === 1 ? 2 : 3, 1, ivory)]),
            ...cheek, ...ruffExtra, ...nape, ...add.head], [
            B('howl_jaw', [0, 17.5, -16.4], [C(-1.5, 16.5, -21.5, 3, 1, 5, light),
              ...sides((s) => [sideOf(s, 1.0, 17.0, -21.2, 1, 1, 1, ivory), sideOf(s, 1.0, 17.0, -19.2, 1, 1, 1, ivory)])], [
              B('held', [0, 16.6, -20.6], [], [], [0, 55, 0])]),
            ...sides((s) => [B(s < 0 ? 'ear_r' : 'ear_l', [s * 2.6, 25.5, -13], earCubes(L.ear, s))])])])])]);
    // the same shift as Ranga's: the neck and head sit lower and a little back
    const shift = (bone, dy, dz) => { bone.o = [bone.o[0], bone.o[1] + dy, bone.o[2] + dz]; bone.cubes.forEach((cu) => { cu.f = [cu.f[0], cu.f[1] + dy, cu.f[2] + dz]; }); bone.kids.forEach((kid) => shift(kid, dy, dz)); return bone; };
    shift(strike, -4.5, -1.5);
    const bodyBone = B('body', [0, 13, 0], [C(-4, 8.6, -9.4, 8, 8, 8, furm), C(-3, 9.8, -1.4, 6, 5, 5, furm), C(-3.5, 9.2, 3.6, 7, 6, 6, furm), ...withers, ...bib, ...add.body]);
    const tail3 = B('tail3', [0, 13.8, 17.8], [C(-1.5, 11.8, 17.6, 3, 3, 3, fur), C(-1, 11.0, 20.2, 2, 2, 2, tier >= 2 ? k('ruff1') : fur), ...add.tail3], [], [16, 0, 0]);
    const tail = B('tail1', [0, 14.6, 9.2], [C(-1.5, 12.4, 9.2, 3, 3, 4, furm)], [
      B('tail2', [0, 14.0, 13.4], [C(-2, 11.4, 13.2, tier === 1 ? 4 : 5, tier === 1 ? 4 : 5, 5, tier >= 2 ? k('ruff2') : fur), ...add.tail2], [tail3], [18, 0, 0])], [22, 0, 0]);
    const root = [bodyBone, strike, frontLeg(-1), frontLeg(1), hindLeg(-1), hindLeg(1), tail, ...add.bones];
    const mounts = { root };
    const tint = '#' + T.map((v) => v.toString(16).padStart(2, '0')).join('');
    const AT = tintOf(L.at);
    const accent = { tint: '#' + AT.map((v) => v.toString(16).padStart(2, '0')).join(''), glow: true };
    // the cubes made of an accent material go to the accent layer
    const toAccent = (bones) => bones.forEach((b) => { (b.cubes || []).forEach((cu) => { if (accentMats.has(cu.mat)) cu.acc = cu.mat; }); toAccent(b.kids || []); });
    toAccent(root);
    RF.specs[name] = { name, kind: 'model', tex: [256, tier === 3 ? 256 : 128], tint, accent, held: { x: 0, y: 1, z: -0.5, rot: 0 }, mounts };
    (RF.wolfBodies = RF.wolfBodies || []).push(name);
  }

  // ---- the bodies: [line, fang body, mystic body, spirit body] ----
  const COLOURS = [['red', 'volcanic'], ['blue', 'ocean'], ['green', 'gale'], ['brown', 'mountain'], ['black', 'magic'], ['darkness', 'penumbra'], ['light', 'antumbra'], ['purple', 'planet']];
  COLOURS.forEach(([c, spirit]) => {
    build('wolf_fang_' + c, c, 1);
    build('wolf_mystic_' + c, c, 2);
    build('wolf_spirit_' + spirit, c, 3);
  });
  build('wolf_frost', 'frost', 1); build('wolf_frost_nivalis', 'frost', 2); build('wolf_spirit_glacier', 'frost', 3);
  build('wolf_guitar', 'guitar', 1); build('wolf_guitar_amped', 'guitar', 2); build('wolf_spirit_string', 'guitar', 3);
  build('wolf_scorch', 'scorch', 1); build('wolf_scorch_blazing', 'scorch', 2); build('wolf_spirit_molten', 'scorch', 3);
  build('wolf_constellation', 'star', 2);
  build('wolf_spirit_storm', 'storm', 3);
  build('wolf_divine', 'divine', 3);
})();
