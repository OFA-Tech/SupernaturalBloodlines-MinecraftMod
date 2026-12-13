// The apex races of ours (docs/superpowers/plans: stage 6, package 5): the pieces of the nine looks. Our races are not show characters, so these are drawn from the motifs
// of the shows our kinds come from (the Originals' black veins, a hybrid's claws, a witch's runes, a Hunter's mark that spreads up the arm) and from each race's description.
// Every piece is ONE neutral grey ramp (four shades, light from the top left) and takes its colour as the spec's `tint` (owner rule: grey art, tinted by code), so a swatch
// recolours the whole piece. Whole-pixel cubes. Load after rf_lib.js.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const grey = [0xf0f0f0, 0xcdcdcd, 0x9b9b9b, 0x696969];
  const ramp = (pick) => (x, y, w, h, r, face) => {
    const c = grey[Math.max(0, Math.min(3, pick(x, y, w, h, face)))];
    return [0, 255, [c >> 16, (c >> 8) & 255, c & 255]];
  };
  const edge = (x, y, w, h) => (x === w - 1 && w > 2) || (y === h - 1 && h > 2);
  RF.materials.apLight = ramp((x, y, w, h) => (x + y === 0 ? 0 : edge(x, y, w, h) ? 2 : 1));
  RF.materials.apMid = ramp((x, y, w, h) => (x + y === 0 ? 1 : edge(x, y, w, h) ? 3 : 2));
  RF.materials.apDark = ramp((x, y, w, h) => (x + y === 0 ? 2 : 3));
  RF.materials.apTip = ramp((x, y, w, h) => (edge(x, y, w, h) ? 1 : 0));
  RF.materials.apFur = ramp((x, y, w, h, face) => (((x * 5 + y * 3) % 7 === 0 ? 1 : 0) + (x + y === 0 ? 0 : edge(x, y, w, h) ? 2 : 1)));
  const B = (n, o, cubes, kids, r) => ({ n, o, cubes: cubes || [], kids: kids || [], r });
  const R = (n) => Math.max(1, Math.round(n));
  const C = (x, y, z, w, h, d, mat) => ({ f: [x, y, z], s: [R(w), R(h), R(d)], mat });
  const side = (fn) => [-1, 1].map(fn);
  const shade = (u) => (u < 0.34 ? 'apLight' : u < 0.67 ? 'apMid' : 'apDark');

  // a pixel picture on a plane: `rows` are strings (top row first), '#' a pixel; shaded by position from the top left. plane 'xy' faces the front (-z).
  const picture = (rows, x0, y0, z, plane, light) => {
    const cubes = [];
    const hgt = rows.length;
    rows.forEach((row, r) => {
      let start = -1;
      const flush = (end) => {
        if (start < 0) return;
        const u = ((start + end) / 2 / row.length + r / hgt) / 2;
        const mat = light || shade(u);
        if (plane === 'xy') cubes.push(C(x0 + start, y0 + hgt - 1 - r, z, end - start, 1, 1, mat));
        else if (plane === 'xz') cubes.push(C(x0 + start, y0, z + r, end - start, 1, 1, mat));
        else cubes.push(C(z, y0 + hgt - 1 - r, x0 + start, 1, 1, end - start, mat));
        start = -1;
      };
      for (let i = 0; i < row.length; i++) {
        if (row[i] === '#') { if (start < 0) start = i; } else flush(i);
      }
      flush(row.length);
    });
    return cubes;
  };
  const disc = (cx, cy, rad, inner, notch) => {
    const rows = [];
    for (let dy = rad; dy >= -rad; dy--) {
      let s = '';
      for (let dx = -rad; dx <= rad; dx++) {
        const d = Math.hypot(dx, dy);
        const inDisc = d <= rad + 0.3;
        const hole = inner && d <= inner;
        const cut = notch && Math.hypot(dx - notch[0], dy - notch[1]) <= notch[2];
        s += inDisc && !hole && !cut ? '#' : '.';
      }
      rows.push(s);
    }
    return rows;
  };

  // ---- the primordial vampire: crimson blood that does not stay in the body (glow). motes drift round the body, a mist hangs low, drops fall off the arms ----
  const motePos = [[-7, 26, -2], [7, 22, 1], [-6, 14, 4], [6, 29, -4], [-3, 33, 6], [4, 11, -6], [0, 36, -2], [-8, 19, -5], [8, 16, 5], [2, 27, 8], [-5, 31, 5], [6, 8, 3]];
  RF.specs.blood_motes = { name: 'blood_motes', kind: 'piece', tex: [64, 32], tint: '#b01830', glow: true,
    mounts: { body: [B('motes', [0, 24, 0], motePos.map(([x, y, z], i) => (i % 3 === 0 ? C(x, y, z, 2, 2, 2, 'apLight') : i % 3 === 1 ? C(x, y, z, 1, 1, 1, 'apTip') : C(x, y, z, 1, 2, 1, 'apDark'))))] } };
  const mistRing = (y, rx, rz, n, big) => Array.from({ length: n }, (_, i) => {
    const a = (i / n) * Math.PI * 2;
    return C(Math.cos(a) * rx - 1, y, Math.sin(a) * rz - 1, big && i % 2 ? 3 : 2, 1, big && i % 2 ? 3 : 2, i % 3 === 0 ? 'apLight' : i % 3 === 1 ? 'apMid' : 'apDark');
  });
  RF.specs.blood_mist = { name: 'blood_mist', kind: 'piece', tex: [64, 64], tint: '#a0142c', glow: true,
    mounts: { body: [B('mist', [0, 24, 0], [...mistRing(4, 7, 5, 12, true), ...mistRing(7, 6, 4.5, 10, false), ...mistRing(1, 8, 6, 14, true)])] } };
  const drops = [];
  [-1, 1].forEach((s) => [[8, 20, 3], [9, 15, -1], [8, 11, 2], [7, 7, -2]].forEach(([x, y, z], i) => { drops.push(C(s * x - 0.5, y, z, 1, 3 - (i % 2), 1, i % 2 ? 'apDark' : 'apMid'), C(s * x - 0.5, y - 1, z, 1, 1, 1, 'apTip')); }));
  RF.specs.blood_drops = { name: 'blood_drops', kind: 'piece', tex: [64, 32], tint: '#8a0e24', glow: true, mounts: { body: [B('drops', [0, 24, 0], drops)] } };

  // ---- the elder vampire: centuries of dress: a stiff high collar behind the neck, a short mantle over the shoulders, or two collar spires ----
  const collar = (name, tint, plates) => {
    const cubes = [];
    plates.forEach(([x, y, z, w, h, d, m]) => { cubes.push(C(x, y, z, w, h, d, m)); cubes.push(C(-x - w, y, z, w, h, d, m)); });
    RF.specs[name] = { name, kind: 'piece', tex: [64, 64], tint, mounts: { body: [B('collar', [0, 24, 0], cubes)] } };
  };
  collar('elder_collar', '#6a5a8a', [[0, 24, 2.2, 4, 10, 1, 'apMid'], [0, 25, 1.6, 3, 8, 1, 'apLight'], [3, 33, 2.2, 1, 1, 1, 'apTip'], [3, 24, 1, 2, 6, 2, 'apDark'], [4, 24, -2, 1, 5, 3, 'apMid'], [1, 30, 2.4, 2, 1, 1, 'apLight'], [3, 29, 1.2, 1, 1, 1, 'apLight'], [4.2, 28, -2.2, 1, 1, 1, 'apTip'], [1, 18, -2.6, 2, 6, 1, 'apLight'], [2.5, 16, -2.6, 1, 2, 1, 'apMid']]);
  collar('elder_spires', '#4a3a66', [[1, 24, 2, 3, 3, 1, 'apMid'], [3, 24, 1, 2, 7, 1, 'apLight'], [3.5, 31, 1.2, 1, 3, 1, 'apTip'], [4, 24, -1, 1, 5, 2, 'apDark'], [2, 27, 2.2, 1, 2, 1, 'apLight']]);
  RF.specs.elder_mantle = { name: 'elder_mantle', kind: 'piece', tex: [64, 64], tint: '#4a3a66', mounts: { body: [B('mantle', [0, 24, 0], [
    C(-6, 22, -3, 12, 2, 6, 'apMid'), C(-7, 20, -3.4, 14, 2, 6.8, 'apDark'), C(-6, 24, -2.6, 12, 1, 5.2, 'apLight'), C(-4, 24, 2.4, 8, 5, 1, 'apMid'),
    ...[-6, -3, 0, 3, 5].map((x) => C(x, 18, -3.6, 2, 2, 7, 'apDark')), C(-1, 22.5, -3.4, 2, 2, 1, 'apTip')])] } };

  // ---- claws on the fingertips: slender and long for the hybrids (a wolf's, drawn out by the curse), heavy and short for the alpha ----
  const claws = (name, tint, len, thick, hook, knuckles) => {
    const arm = (s) => {
      const x0 = s < 0 ? -8 : 4;
      const cubes = [0, 1, 2, 3].flatMap((i) => {
        const x = x0 + i * (4 / 4) * 1;
        const out = [C(x, 12 - len, -1.5 + (i % 2) * 0, thick, len, 1, 'apMid'), C(x, 12 - len - 1, -1.5 - (hook ? 1 : 0), thick, 1, hook ? 2 : 1, 'apTip')];
        if (hook) out.push(C(x, 12 - len - 2, -2.5, thick, 1, 1, 'apTip'));
        if (knuckles) out.push(C(x, 12.4, -2.1, thick, 1, 2, 'apDark'));
        return out;
      });
      return B(s < 0 ? 'claws_r' : 'claws_l', [5 * s, 22, 0], cubes);
    };
    RF.specs[name] = { name, kind: 'piece', tex: [64, 64], tint, mounts: { right_arm: [arm(-1)], left_arm: [arm(1)] } };
  };
  claws('hybrid_claws', '#d9d2e0', 3, 1, false, false);
  claws('hybrid_claws_long', '#d9d2e0', 5, 1, false, false);
  claws('hybrid_claws_hooked', '#d9d2e0', 4, 1, true, false);
  claws('wolf_claws', '#c9bca4', 2, 1, false, true);
  claws('wolf_claws_long', '#c9bca4', 3, 1, true, true);
  claws('wolf_claws_rough', '#9a8a74', 3, 1, false, true);

  // ---- the moonblood hybrid: a pale disc of the moon behind the head (a full disc, a ring, a crescent) ----
  const moon = (name, rows, y0) => {
    RF.specs[name] = { name, kind: 'piece', tex: [64, 64], tint: '#bfd4ff', glow: true, mounts: { head: [B('moon', [0, 28, 5], picture(rows, -7, y0, 5.5, 'xy'))] } };
  };
  moon('moon_disc', disc(0, 0, 6, 0), 22);
  moon('moon_ring', disc(0, 0, 7, 5), 21);
  moon('moon_crescent', disc(0, 0, 6, 0, [3, 1, 5.2]), 22);

  // ---- the primeval alpha: a mane of fur round the neck and shoulders (the first wolf); a high ruff; a pelt over one shoulder ----
  const furTuft = (x, y, z, dx, n) => Array.from({ length: n }, (_, i) => C(x - 2 + dx * 0.4 * i, y - 2 * i, z + i, 4 - (i > 1 ? 1 : 0), 2, 3, i === n - 1 ? 'apLight' : i === 0 ? 'apDark' : 'apFur'));
  RF.specs.alpha_mane = { name: 'alpha_mane', kind: 'piece', tex: [64, 64], tint: '#8a6a48', mounts: { body: [B('mane', [0, 24, 0], [
    ...[-5, -2, 1, 4].flatMap((x) => furTuft(x, 22, -3.4, Math.sign(x), 4)), ...[-6, 5].flatMap((x) => furTuft(x, 23, -1, Math.sign(x) * 1.5, 4)),
    ...[-5, -2, 1, 4].flatMap((x) => furTuft(x, 23, 2.2, Math.sign(x), 4)), C(-6, 24, -3, 12, 1, 6, 'apFur')])] } };
  RF.specs.alpha_mane_ruff = { name: 'alpha_mane_ruff', kind: 'piece', tex: [64, 64], tint: '#8a6a48', mounts: { body: [B('ruff', [0, 24, 0], [
    ...[-5.5, 3.5].flatMap((x) => furTuft(x, 24, -2.2, Math.sign(x + 0.1), 3)), ...[-3.5, -1, 1.5].flatMap((x) => furTuft(x, 26, 2.4, Math.sign(x + 0.1), 3)),
    C(-4, 24, -3, 8, 3, 1, 'apFur'), C(-4, 24, 2, 8, 3, 1, 'apFur'), C(-5, 24, -2, 1, 3, 4, 'apDark'), C(4, 24, -2, 1, 3, 4, 'apDark')])] } };
  RF.specs.alpha_mane_pelt = { name: 'alpha_mane_pelt', kind: 'piece', tex: [64, 64], tint: '#8a6a48', mounts: { body: [B('pelt', [0, 24, 0], [
    C(-7, 22.5, -3, 4, 2, 6, 'apFur'), C(-8, 21, -3.4, 4, 2, 6.8, 'apDark'), ...[-8, -6, -4].map((x, i) => C(x, 11 + i * 1.5, -3.4, 2, 8 - i * 1, 1, i === 1 ? 'apFur' : 'apMid')),
    ...[-8, -6, -4].map((x, i) => C(x, 10 + i * 1.5, -3.4, 1, 1, 1, 'apTip')), C(-4, 23, 2.4, 4, 6, 1, 'apFur'), C(-3, 21, -3.6, 8, 1, 1, 'apDark')])] } };

  // ---- the ancestral witch: magic that shows (glow): four rune plates round her at the quarters, floating orbs, a sigil circle on the ground ----
  const glyphs = [
    ['.#.', '###', '.#.', '.#.', '###'], ['###', '#.#', '.#.', '#.#', '###'], ['#.#', '###', '#.#', '.#.', '.#.'], ['.##', '#..', '###', '..#', '##.'],
  ];
  const rune = (name, g, r, y) => { RF.specs[name] = { name, kind: 'piece', tex: [64, 64], tint: '#9a6aff', glow: true, mounts: { body: [B('runes', [0, 24, 0], g)] } }; };
  const runeRing = (r, y) => glyphs.flatMap((g, i) => {
    const sides = [[0, -r, 'xy'], [r, 0, 'zy'], [0, r, 'xy'], [-r, 0, 'zy']][i];
    return picture(g, sides[2] === 'xy' ? sides[0] - 1 : sides[1] - 1, y, sides[2] === 'xy' ? sides[1] : sides[0], sides[2], i % 2 ? 'apLight' : 'apMid');
  });
  rune('witch_runes', runeRing(8, 20));
  const orb = (x, y, z) => [C(x, y, z, 2, 2, 2, 'apLight'), C(x - 1, y, z, 1, 2, 2, 'apDark'), C(x + 2, y, z, 1, 2, 2, 'apDark'), C(x, y + 2, z, 2, 1, 2, 'apTip'), C(x, y - 1, z, 2, 1, 2, 'apDark'), C(x, y, z - 1, 2, 2, 1, 'apMid'), C(x, y, z + 2, 2, 2, 1, 'apMid')];
  rune('witch_orbs', [[-8, 28, -2], [7, 22, 4], [-6, 15, 5], [5, 32, -5], [0, 12, -8]].flatMap(([x, y, z]) => orb(x, y, z)));
  const ground = [];
  for (let i = 0; i < 32; i++) {
    const a = (i / 32) * Math.PI * 2;
    ground.push(C(Math.round(Math.cos(a) * 10) - 0.5, 0.2, Math.round(Math.sin(a) * 10) - 0.5, i % 4 === 2 ? 2 : 1, 1, 1, i % 4 === 0 ? 'apTip' : i % 4 === 2 ? 'apDark' : 'apMid'));
    if (i % 4 === 0) ground.push(C(Math.round(Math.cos(a) * 7) - 0.5, 0.2, Math.round(Math.sin(a) * 7) - 0.5, 1, 1, 1, 'apLight'));
  }
  for (let i = 0; i < 5; i++) {
    const a = (i / 5) * Math.PI * 2 - Math.PI / 2;
    const a2 = ((i + 2) / 5) * Math.PI * 2 - Math.PI / 2;
    for (let t = 0; t <= 9; t++) ground.push(C(Math.round(Math.cos(a) * 9 + (Math.cos(a2) * 9 - Math.cos(a) * 9) * t / 9) - 0.5, 0.2, Math.round(Math.sin(a) * 9 + (Math.sin(a2) * 9 - Math.sin(a) * 9) * t / 9) - 0.5, 1, 1, 1, 'apLight'));
  }
  rune('witch_circle', ground);

  // ---- the void siphon: a hunger that pulls at the world: tendrils of void from the back, floating rift shards (glow), a ring of tears ----
  // a tendril segment: a bright core down the middle of each face, dark at the rim (the piece glows, so the core reads as light inside the void)
  RF.materials.apCore = ramp((x, y, w, h) => { const d = Math.min(x, w - 1 - x, y, h - 1 - y); const m = Math.min(w, h); return m <= 1 ? 0 : m === 2 ? 1 : d >= 1 ? 0 : (x + y) % 3 === 0 ? 2 : 3; });
  // one tendril: a chain of bones, each a segment [length, width, pitch, yaw] turned from the one before, so it curves like a tail; thick at the root, thin at the tip
  const chain = (name, p, segs, i = 0) => {
    if (i >= segs.length) return [];
    const [len, w, rx, ry] = segs[i];
    return [B(name + '_' + (i + 1), p, [C(p[0] - w / 2, p[1] - w / 2, p[2], w, w, len, 'apCore')], chain(name, [p[0], p[1], p[2] + len], segs, i + 1), [rx, ry, 0])];
  };
  RF.specs.void_tendrils = { name: 'void_tendrils', kind: 'piece', tex: [64, 64], tint: '#9a5ae8', glow: true, mounts: { body: [B('tendrils', [0, 24, 0], [], [-1, 1].flatMap((s) => [
    ...chain(s < 0 ? 'tendril_ur' : 'tendril_ul', [s * 2, 21, 2], [[3, 3, -20, s * 40], [3, 3, -22, s * 10], [3, 2, -24, s * 6], [3, 2, -26, 0], [3, 1, -28, 0]]),
    ...chain(s < 0 ? 'tendril_lr' : 'tendril_ll', [s * 2.5, 16, 2], [[3, 3, -6, s * 60], [3, 2, -12, s * 12], [3, 2, -16, s * 6], [2, 1, -20, 0]]),
  ]))] } };
  const shard = (x, y, z, h) => [C(x, y, z, 1, h, 1, 'apLight'), C(x + 1, y + 1, z, 1, h - 2, 1, 'apDark'), C(x, y + h, z, 1, 1, 1, 'apTip'), C(x - 1, y + 1, z, 1, Math.max(1, h - 3), 1, 'apMid')];
  RF.specs.void_rift = { name: 'void_rift', kind: 'piece', tex: [64, 64], tint: '#7a3aff', glow: true, mounts: { body: [B('rift', [0, 24, 0], [[-8, 26, -3, 4], [7, 21, 2, 5], [-6, 12, 4, 3], [5, 30, -4, 3], [0, 35, 3, 4], [-9, 18, -1, 5], [9, 14, -3, 3], [2, 9, 6, 4]].flatMap(([x, y, z, h]) => shard(x, y, z, h)))] } };
  const tears = [];
  for (let i = 0; i < 10; i++) {
    const a = (i / 10) * Math.PI * 2;
    tears.push(C(Math.round(Math.cos(a) * 7) - 0.5, 8 + (i % 3) * 7, Math.round(Math.sin(a) * 6) - 0.5, 1, i % 2 ? 3 : 2, 1, i % 3 === 0 ? 'apLight' : i % 3 === 1 ? 'apMid' : 'apDark'));
  }
  RF.specs.void_tears = { name: 'void_tears', kind: 'piece', tex: [64, 32], tint: '#5a2a9a', glow: true, mounts: { body: [B('tears', [0, 24, 0], tears)] } };

  // ---- the tribrid ascendant: three halves of one whole, no longer at war: three rings joined above the head, a crown of three points (fang, ear, star), three orbs ----
  const ringRows = (rad) => disc(0, 0, rad, rad - 1.6);
  RF.specs.tri_rings = { name: 'tri_rings', kind: 'piece', tex: [64, 64], tint: '#e8d49a', glow: true, mounts: { head: [B('rings', [0, 32, 0], [
    ...picture(ringRows(5), -5, 34, -0.5, 'xy', null), ...picture(ringRows(5), -5, 34, -0.5, 'zy', null), ...picture(ringRows(5), -5, 39, -5, 'xz', null)])] } };
  const spike = (x, y, h, mat) => [C(x - 1, y, -1, 2, 2, 2, mat), C(x - 0.5, y + 2, -0.5, 1, h - 2, 1, 'apTip')];
  RF.specs.tri_crown = { name: 'tri_crown', kind: 'piece', tex: [64, 64], tint: '#e8d49a', glow: true, mounts: { head: [B('crown', [0, 32, 0], [
    C(-4, 32, -4, 8, 1, 1, 'apMid'), C(-4, 32, 3, 8, 1, 1, 'apMid'), C(-4, 32, -3, 1, 1, 6, 'apMid'), C(3, 32, -3, 1, 1, 6, 'apMid'),
    ...spike(0, 33, 6, 'apLight').map((c) => ({ ...c, f: [c.f[0], c.f[1], c.f[2] - 3] })),
    C(-4, 33, 0, 2, 3, 1, 'apLight'), C(-4, 36, 0, 1, 2, 1, 'apTip'), C(3, 33, 0, 2, 3, 1, 'apLight'), C(4, 36, 0, 1, 2, 1, 'apTip'),
    C(-0.5, 33, 3.5, 1, 4, 1, 'apLight'), C(-1.5, 35, 3.5, 3, 1, 1, 'apLight'), C(-0.5, 37, 3.5, 1, 1, 1, 'apTip')])] } };
  RF.specs.tri_orbit = { name: 'tri_orbit', kind: 'piece', tex: [64, 64], tint: '#e8d49a', glow: true, mounts: { head: [B('orbit', [0, 32, 0], [
    ...orb(-8, 28, -1), ...orb(6, 33, -3), ...orb(1, 24, 7),
    ...Array.from({ length: 12 }, (_, i) => { const a = (i / 12) * Math.PI * 2; return C(Math.round(Math.cos(a) * 7) - 0.5, 34, Math.round(Math.sin(a) * 7) - 0.5, 1, 1, 1, i % 4 === 0 ? 'apLight' : 'apDark'); })])] } };

  // ---- the eternal hunter: the Hunter's mark, a dark ink tattoo that climbs from the wrist up the arm and over the chest to the neck (TVD); line work, never a filled sleeve ----
  const ink = (g) => { const c = grey[g]; return [0, 255, [c >> 16, (c >> 8) & 255, c & 255]]; };
  const bare = [0, 0, [0, 0, 0]];
  // A split stem curls around the outer arm into an open diamond at the shoulder.
  const stem = ['..#.', '.#.#', '#..#', '.##.', '..#.', '.###', '.#..', '#.#.', '.#..', '.##.', '..#.', '.#..'];
  const curl = ['....', '.##.', '#..#', '#..#', '.##.', '..#.', '.#..', '#...', '##..', '..#.', '.#..', '....'];
  const armInk = (extent, left) => (x, y, w, h, r, face) => {
    const t = 11 - y; // rows up from the wrist
    if (h !== 12 || t >= extent) return bare;
    const pattern = face === 'front' || face === 'back' ? stem : curl;
    const col = (face === 'back') !== left ? 3 - x : x;
    return pattern[y][col] === '#' ? ink((t + col) % 4) : bare;
  };
  // over the chest: from the shoulder along the collarbone, rising to the neck, with a short stroke down the side
  const chestInk = (one, other) => (x, y, w, h, r, face) => {
    if (face !== 'front' && face !== 'back') return bare;
    const at = (xx) => {
      const rows = [[3], [0, 1, 2], [1, 3], [0, 2], [1], [1, 2]];
      const shade = [[0], [1, 1, 2], [2, 1], [3, 0], [2], [3, 2]];
      const k = y < rows.length ? rows[y].indexOf(xx) : -1;
      return k < 0 ? null : ink(shade[y][k]);
    };
    return (one ? at(x) : null) || (other ? at(w - 1 - x) : null) || bare;
  };
  const sleeve = (name, tint, extentR, extentL, chestA, chestB) => {
    RF.materials[name + '_r'] = armInk(extentR, false);
    RF.materials[name + '_l'] = armInk(extentL, true);
    const mounts = {};
    if (extentR) mounts.right_arm = [B('mark_r', [-5, 22, 0], [{ f: [-8, 12, -2], s: [4, 12, 4], mat: name + '_r', inf: 0.3 }])];
    if (extentL) mounts.left_arm = [B('mark_l', [5, 22, 0], [{ f: [4, 12, -2], s: [4, 12, 4], mat: name + '_l', inf: 0.3 }])];
    if (chestA || chestB) {
      RF.materials[name + '_c'] = chestInk(chestA, chestB);
      mounts.body = [B('mark_c', [0, 24, 0], [{ f: [-4, 12, -2], s: [8, 12, 4], mat: name + '_c', inf: 0.3 }])];
    }
    RF.specs[name] = { name, kind: 'piece', tex: [64, 64], tint, mounts };
  };
  sleeve('hunter_mark_full', '#1c1a2a', 12, 0, true, false);
  sleeve('hunter_mark', '#1c1a2a', 8, 0, false, false);
  sleeve('hunter_mark_spread', '#1c1a2a', 12, 12, true, true);

  // ---- the elder vampire's daylight ring (TVD): a silver band round the hand with a lapis stone on the front; on the left hand; a signet on both ----
  const daylight = (s, big) => {
    const x0 = s < 0 ? -8 : 4;
    const cubes = [{ f: [x0, 12.5, -2], s: [4, 1, 4], mat: 'apMid', inf: 0.2 }, C(x0 + (s < 0 ? 0.5 : 1.5), 12, -2.6, 2, 2, 1, 'apLight'), C(x0 + (s < 0 ? 0.5 : 1.5), 13, -2.7, 1, 1, 1, 'apTip')];
    return B(s < 0 ? 'ring_r' : 'ring_l', [5 * s, 22, 0], cubes);
  };
  const ringSpec = (name, sides, big) => {
    const mounts = {};
    if (sides.includes(-1)) mounts.right_arm = [daylight(-1, big)];
    if (sides.includes(1)) mounts.left_arm = [daylight(1, big)];
    RF.specs[name] = { name, kind: 'piece', tex: [64, 32], tint: '#3a64d8', mounts };
  };
  ringSpec('daylight_ring', [-1], false);
  ringSpec('daylight_ring_left', [1], false);
  ringSpec('daylight_ring_signet', [-1, 1], true);
  // ---- the eternal hunter's stakes (owner-approved, a starred option): a leather strap across the chest from the right shoulder to the left hip holding wooden
  // stakes, a belt of stakes, a holster on the thigh. One grey ramp, tinted brown: the dark shades read as leather, the light ones as pale wood. The stakes stand
  // a pixel proud of the strap, so they still show over a chestplate ----
  const stake = (x, y, z, h, down) => down
    ? [C(x, y - h + 1, z, 1, h - 1, 1, 'apLight'), C(x, y - h, z, 1, 1, 1, 'apTip')]
    : [C(x, y, z, 1, h - 1, 1, 'apLight'), C(x, y + h - 1, z, 1, 1, 1, 'apTip')];
  const strap = [];
  for (let k = 0; k <= 10; k++) {
    const x = -4.5 + k * 0.75;
    strap.push(C(x, 23 - k, -3, 2, 2, 1, k % 5 === 0 ? 'apMid' : 'apDark'), C(x, 23 - k, 2, 2, 2, 1, 'apDark'));
    if (k % 3 === 2) strap.push(...stake(x + 0.5, 22 - k, -3.6, 4, false));
  }
  strap.push(C(-4.5, 24, -3, 2, 1, 6, 'apDark'), C(-1, 18, -3.6, 2, 2, 1, 'apLight'));
  RF.specs.stake_bandolier = { name: 'stake_bandolier', kind: 'piece', tex: [64, 64], tint: '#b08654', mounts: { body: [B('bandolier', [0, 24, 0], strap)] } };
  const belt = [C(-4.5, 12, -3, 9, 1, 1, 'apDark'), C(-4.5, 12, 2, 9, 1, 1, 'apDark'), C(-5, 12, -3, 1, 1, 6, 'apMid'), C(4, 12, -3, 1, 1, 6, 'apMid'), C(-1, 11.6, -3.4, 2, 2, 1, 'apLight')];
  [-3.5, -2.5, 1.5, 2.5].forEach((x) => belt.push(...stake(x, 12, -4, 5, true)));
  RF.specs.stake_belt = { name: 'stake_belt', kind: 'piece', tex: [64, 64], tint: '#b08654', mounts: { body: [B('belt', [0, 24, 0], belt)] } };
  RF.specs.stake_holster = { name: 'stake_holster', kind: 'piece', tex: [64, 32], tint: '#b08654', mounts: { right_leg: [B('holster', [-2, 12, 0], [
    C(-4.5, 9, -2.5, 5, 1, 5, 'apDark'), C(-4.5, 5, -2.5, 5, 1, 5, 'apDark'), C(-5.5, 3, -1.5, 1, 7, 3, 'apMid'), ...stake(-5.5, 10, -1, 4, false), ...stake(-5.5, 10, 0.5, 3, false)])] } };
})();
