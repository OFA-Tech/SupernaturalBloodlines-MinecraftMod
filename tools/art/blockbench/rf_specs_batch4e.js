// Batch 4E (docs/art/canon/RECHECK.md "Batch 4D-4E", "Safe to build"): the elementals (a lesser elemental's floating lights, the Salamander, the War Gnome, the
// greater elementals' crest, body, trail and Undine's trails, Ifrit's horns, embers, tail, claws and ears, the Sylphide's wings) and the Seraph's six wings.
// Pieces are one neutral grey ramp with the colour as the spec's tint (style guide rule 2) unless painted (Ifrit's embers); bodies are painted in their own ramps.
// Light from the top left, whole-pixel cubes. Build with Node (tools/art/blockbench/rf_node.js rf_specs_batch4e.js) or in Blockbench after rf_lib.js.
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
  // a lit material of one four-shade ramp: the top-left pixel the highlight, the right and bottom edge the shade, the top face a step lighter, the bottom a step darker
  const lit = (ramp, alpha) => (x, y, w, h, r, face) => {
    let i = x + y === 0 ? 0 : edge(x, y, w, h) ? 3 : (x + y) < (w + h) * 0.45 ? 1 : 2;
    if (face === 'top') i = Math.max(0, i - 1);
    if (face === 'bottom') i = Math.min(3, i + 1);
    return [0, typeof alpha === 'function' ? alpha(x, y, w, h) : alpha || 255, rgb(ramp[i])];
  };
  const GREY = [0xf2f2f2, 0xcfcfcf, 0x9d9d9d, 0x6b6b6b];
  M.e4grey = lit(GREY);
  M.e4pale = lit([0xffffff, 0xf0f0f0, 0xdcdcdc, 0xb4b4b4]);
  M.e4edark = lit([0x9d9d9d, 0x7a7a7a, 0x5e5e5e, 0x484848]);
  M.e4tip = (x, y, w, h) => [0, 255, rgb(edge(x, y, w, h) ? GREY[1] : GREY[0])];
  const shift = (b, dx, dy, dz) => ({ ...b, o: [b.o[0] + dx, b.o[1] + dy, b.o[2] + dz], cubes: b.cubes.map((c) => ({ ...c, f: [c.f[0] + dx, c.f[1] + dy, c.f[2] + dz] })), kids: (b.kids || []).map((k) => shift(k, dx, dy, dz)) });
  // a one-pixel plate whose silhouette and colours are the texture: paint(u, v) gives [alpha, colour] or null, u from the root outward, v from the bottom up; the edge
  // faces stay empty (a plate with opaque edges draws a box frame). flip mirrors the texture for the right side.
  const plate = (id, W, H, paint) => {
    const make = (flip) => (x, y, w, h, r, face) => {
      if (face !== 'front' && face !== 'back') return [0, 0, [0, 0, 0]];
      const u = (face === 'back') !== flip ? w - 1 - x : x;
      const px = paint(u, h - 1 - y);
      return px ? [0, px[0], rgb(px[1])] : [0, 0, [0, 0, 0]];
    };
    M[id + '_l'] = make(false);
    M[id + '_r'] = make(true);
  };

  // ---------------------------------------------------------------------------------------------------------------------------------------------------------
  // Lesser elemental (canon: a cluster of tiny floating points of light of unequal size, the larger ones round bright centres in diffuse light, no face, limbs or
  // wings; warm yellow-gold lights, other summonings magenta-violet, and cyan and green). Each light is a bright core in a soft halo whose alpha falls off round it, so
  // it reads round from every side. hover bobs, spin turns the cluster slowly, each stalk_ drifts the light on its own.
  const LIGHTS = {
    gold: [[0xfffbe6, 0xffe9a0, 0xf6c24c, 0xe09a2c]],
    violet: [[0xfff0ff, 0xf2b8f8, 0xd070ea, 0xa848d0]],
    cyan: [[0xf0ffff, 0xa8f4ff, 0x46d2ee, 0x1ea6cc], [0xf4ffe8, 0xbaf6a0, 0x62d65a, 0x34a83a]],
  };
  Object.entries(LIGHTS).forEach(([key, ramps]) => ramps.forEach((ramp, n) => {
    M['mote_core_' + key + n] = (x, y, w, h) => [0, 255, rgb(w > 1 && (x + y === 0) ? ramp[0] : w > 1 ? ramp[1] : ramp[0])];
    M['mote_halo_' + key + n] = (x, y, w, h) => {
      const d = Math.hypot(x - (w - 1) / 2, y - (h - 1) / 2) / Math.max(1, Math.hypot((w - 1) / 2, (h - 1) / 2));
      const a = clamp(Math.round(170 * Math.pow(Math.max(0, 1 - d), 1.1)));
      return [0, a < 20 ? 0 : a, rgb(d < 0.4 ? ramp[1] : ramp[2])];
    };
  }));
  // [x, y, z, core, halo]: three large, five medium, six tiny, around a centre at y 17
  const CLUSTER = [[0, 18, 0, 2, 5], [-4, 14, 1, 2, 4], [3, 21, -2, 2, 4], [4, 15, 1, 1, 3], [-3, 21, 2, 1, 3], [1, 13, -2, 1, 3], [-5, 18, -2, 1, 3], [5, 19, 2, 1, 3],
    [-1, 23.5, 0, 1, 2], [2, 10.5, 1, 1, 2], [-6, 22, 0, 1, 0], [6, 12.5, -1, 1, 0], [-2, 10, -1, 1, 0], [0.5, 16, 4, 1, 2]];
  const ring = [[0, 17, 0, 2, 5]];
  for (let i = 0; i < 10; i++) {
    const a = (i / 10) * Math.PI * 2;
    ring.push([Math.cos(a) * 7, 17 + Math.sin(a) * 2.2, Math.sin(a) * 7, i % 3 === 0 ? 2 : 1, i % 3 === 0 ? 4 : i % 2 ? 0 : 3]);
  }
  ring.push([1, 22.5, 1, 1, 2], [-1.5, 11.5, -1, 1, 2]);
  const veil = [[0, 13, 0, 2, 5], [1, 18, -1, 2, 4], [-1, 23, 1, 2, 4], [-2.5, 9, 1, 1, 3], [2.5, 15.5, 1, 1, 3], [-2, 20, -2, 1, 3], [2, 26, 0, 1, 3], [0, 29.5, -1, 1, 2],
    [-3, 27, 1, 1, 0], [3, 22, 2, 1, 0], [-1, 6.5, -1, 1, 2], [1.5, 4, 1, 1, 0], [-3.5, 16, 0, 1, 0], [0, 32, 1, 1, 0]];
  const motes = (name, key, layout) => {
    const n = LIGHTS[key].length;
    const lights = layout.map(([x0, y0, z0, core, halo], i) => {
      const x = x0 * 1.6, y = 17 + (y0 - 17) * 1.6, z = z0 * 1.6;
      const k = i % n;
      const cubes = [];
      if (halo) cubes.push(C(x - (halo + 1) / 2, y - (halo + 1) / 2, z - (halo + 1) / 2, halo + 1, halo + 1, halo + 1, 'mote_halo_' + key + k));
      cubes.push(C(x - core / 2, y - core / 2, z - core / 2, core, core, core, 'mote_core_' + key + k));
      return B('stalk_' + i, [0, 17, 0], cubes);
    });
    RF.specs[name] = { name, kind: 'model', tex: [64, 64], tint: '#ffffff', glow: true,
      mounts: { root: [B('hover', [0, 17, 0], [], [B('spin', [0, 17, 0], [], lights), B('held', [4, 14, -4], [], [], [0, 70, 0])])] } };
  };
  motes('motes', 'gold', CLUSTER);
  motes('motes_violet', 'violet', CLUSTER);
  motes('motes_cyan', 'cyan', CLUSTER);
  motes('motes_ring', 'gold', ring);
  motes('motes_veil', 'gold', veil);

  // ---------------------------------------------------------------------------------------------------------------------------------------------------------
  // Salamander (canon: a dark red flying reptile, long muzzle, pointed teeth, four clawed limbs, a long thin tail with small spurs near the end; one pair of broad red
  // membrane wings with pointed edges and visible ribs; yellow-orange flames at the wing roots). Ours: the amber eye (the close-up is not confirmed), the belly ramp.
  const SAL = { red: [0xe0583c, 0xb8341f, 0x86201a, 0x561414], belly: [0xf0a060, 0xd8783c, 0xb0562a, 0x7c3a1e], ivory: [0xfff4dc, 0xead8b4, 0xc4aa84, 0x8a7458],
    dark: [0x86201a, 0x6a1a16, 0x561414, 0x3e0e0e], memb: [0xff8a5c, 0xe8543a, 0xbc3424, 0x8a1e18], eye: [0xfff0a0, 0xffd050, 0xffb020, 0xd08010] };
  M.sal_red = (x, y, w, h, r, face) => {
    // scales: a darker fleck in a diagonal lattice over the lit ramp
    const fleck = (x + 2 * (y >> 1)) % 4 === 1 && y % 2 === 1;
    let i = x + y === 0 ? 0 : edge(x, y, w, h) ? 3 : fleck ? 2 : (x + y) < (w + h) * 0.45 ? 1 : 2;
    if (face === 'top') i = Math.max(0, i - 1);
    if (face === 'bottom') i = 3;
    return [0, 255, rgb(SAL.red[i])];
  };
  M.sal_belly = lit(SAL.belly);
  M.sal_ivory = lit(SAL.ivory);
  M.sal_dark = lit(SAL.dark);
  M.sal_eye = (x, y) => [0, 255, rgb(SAL.eye[x + y === 0 ? 0 : 2])];
  M.sal_flame = (x, y, w, h, r) => {
    const t = (h - 1 - y) / Math.max(1, h - 1);
    const a = clamp(255 * (1 - t * 0.55) - (r() < 0.25 ? 60 : 0));
    return [0, a, rgb([0xfff4a8, 0xffc84a, 0xff8c22, 0xe8561a][Math.min(3, Math.floor((1 - t) * 3.2 + (x % 2) * 0.4))])];
  };
  const salamander = (name, p) => {
    const sides = (fn) => [-1, 1].flatMap((s) => fn((x, y, z, w, h, d, m) => C(s < 0 ? -x - w : x, y, z, w, h, d, m), s));
    const tw = p.width;
    const body = [C(-tw / 2, 7, -4, tw, 5, p.length, 'sal_red'), C(-tw / 2 + 0.5, 8, -6, tw - 1, 4, 3, 'sal_red'), C(-tw / 2 + 1, 6, -4, tw - 2, 1, p.length - 1, 'sal_belly'),
      C(-1, 12, -3, 2, 1, p.length - 2, 'sal_dark')];
    // neck to head: the head is carried forward and a little up, a long narrow muzzle, teeth along both jaws, amber eyes
    const teeth = (y, z0, n) => sides((c) => Array.from({ length: n }, (_, i) => c(1, y, z0 - i * 1.6, 1, 1, 1, 'sal_ivory')));
    const jaw = B('jaw', [0, 12, -14], [C(-1.5, 11, -14 - p.muzzle, 3, 1, p.muzzle, 'sal_belly'), ...teeth(12, -15, Math.floor(p.muzzle / 1.6))]);
    const head = B('head', [0, 13, -11], [C(-2, 12, -14, 4, 3.5, 4, 'sal_red'), C(-1.5, 12, -14 - p.muzzle, 3, 2, p.muzzle, 'sal_red'), C(-1, 14, -13.5, 2, 1, 3, 'sal_dark'),
      ...sides((c) => [c(1.6, 13.5, -13.2, 1, 1, 1, 'sal_eye'), c(0.4, 13.5, -13.5 - p.muzzle, 1, 1, 1, 'sal_dark'), c(1.2, 12, -15.5, 1, 1, 1, 'sal_ivory')]),
      ...teeth(11.4, -15.8, Math.floor(p.muzzle / 1.6))], [jaw]);
    const neck = B('strike', [0, 10, -5], [C(-1.5, 9.5, -9, 3, 3, 5, 'sal_red'), C(-1.2, 11, -12, 2.4, 2.6, 4, 'sal_red'), C(-1, 9, -10, 2, 1, 5, 'sal_belly')], [shift(head, 0, p.lift, 0)]);
    // four short legs with three ivory claws each, the elbows out
    const legs = sides((c, s) => {
      const e = s < 0 ? 'r' : 'l';
      const claws = (z) => [0, 1, 2].map((i) => c(tw / 2 + 0.2 + i, 0, z - 1, 1, 1, 1, 'sal_ivory'));
      return [B('leg_f' + e, [s * (tw / 2), 9, -3], [c(tw / 2 - 0.5, 4, -4, 2, 5, 2, 'sal_red'), c(tw / 2, 1, -4.5, 2, 3, 2, 'sal_red'), c(tw / 2 - 0.2, 0, -5, 3, 1, 3, 'sal_dark'), ...claws(-5)],
        s > 0 ? [B('held', [s * (tw / 2 + 1.5), 1, -6], [], [], [0, 70, 0])] : []),
      B('leg_b' + e, [s * (tw / 2), 9, p.length - 6], [c(tw / 2 - 0.5, 4, p.length - 7, 2, 5, 3, 'sal_red'), c(tw / 2, 1, p.length - 7, 2, 3, 2, 'sal_red'),
        c(tw / 2 - 0.2, 0, p.length - 8, 3, 1, 3, 'sal_dark'), ...claws(p.length - 8)])];
    });
    // the tail: nested segments that thin to a point, dark red like the back, small spurs on the last third only
    let tail = null;
    for (let k = p.tail - 1; k >= 0; k--) {
      const z0 = p.length - 4 + k * p.seg;
      const w = Math.max(1, 3 - k * (2 / p.tail));
      const cubes = [C(-w / 2, 9 - k * 0.5 - w / 2, z0, w, w, p.seg, k >= p.tail - 2 ? 'sal_dark' : 'sal_red')];
      if (k >= p.tail - Math.ceil(p.tail / 3)) cubes.push(...sides((c) => [c(w / 2, 9 - k * 0.5, z0 + p.seg / 2, 1, 1, 1, 'sal_ivory')]), C(-0.5, 9 - k * 0.5 + w / 2, z0 + 1, 1, 1, 1, 'sal_ivory'));
      tail = B('tail' + (k + 1), [0, 9 - k * 0.5, z0], cubes, tail ? [tail] : [], k ? [k % 2 ? 4 : -3, 0, 0] : [6, 0, 0]);
    }
    // the wings: RF.batWing's plate and ribs in the membrane's red, moved from a player's shoulders to the salamander's back
    const wings = RF.batWing({ id: 'salw_' + name, k: p.wing, turn: p.turn, y0: 12, ramp: SAL.memb, arm: 'sal_dark', rib: 'sal_dark' })
      .map((w) => shift({ ...w, r: [p.raise, w.r[1], (w.n === 'wing_l' ? -1 : 1) * p.spread] }, w.n === 'wing_l' ? tw / 2 - 2 : -tw / 2 + 2, 0, -6));
    const flames = sides((c, s) => [B('stalk_flame_' + (s < 0 ? 'r' : 'l'), [s * (tw / 2), 12, -3], [c(tw / 2 - 1.5, 12, -4.5, 3, 4, 3, 'sal_flame'), c(tw / 2 - 0.5, 14, -3, 1, 5, 1, 'sal_flame'),
      c(tw / 2 - 2.5, 12, -2, 2, 3, 2, 'sal_flame'), c(tw / 2 + 0.5, 13, -5, 1, 3, 1, 'sal_flame')])]);
    RF.specs[name] = { name, kind: 'model', tex: [128, 128], tint: '#ffffff', mounts: { root: [B('torso', [0, 9, 1], body, [neck, ...legs, tail, ...wings, ...flames])] } };
  };
  salamander('salamander', { width: 6, length: 10, muzzle: 5, lift: 0, tail: 6, seg: 3, wing: 0.85, turn: 24, raise: 0, spread: 8 });
  salamander('salamander_lean', { width: 5, length: 11, muzzle: 6, lift: 1, tail: 7, seg: 3, wing: 0.75, turn: 34, raise: 0, spread: 2 });
  salamander('salamander_broad', { width: 7, length: 10, muzzle: 4, lift: 0, tail: 5, seg: 3, wing: 1.05, turn: 16, raise: 0, spread: 14 });

  // ---------------------------------------------------------------------------------------------------------------------------------------------------------
  // War Gnome (canon: an enormous bipedal knight, thick limbs, broad rounded shoulders, a narrow segmented waist, projecting side plates at the hips; an angular
  // enclosed head with a long central face plate, a small pale forehead diamond and a pair of bright red eye slits in a dark recess; light stone-grey to warm grey
  // plates over very dark joints). Legs leg_fl/leg_fr, arms leg_bl/leg_br (they swing opposite, a walking gait), the right forearm strikes, the held item in its fist.
  const GN = { stone: [0xe4e0d8, 0xc0baae, 0x968f84, 0x6a645c], joint: [0x4c4744, 0x3a3532, 0x2a2624, 0x1c1918], eye: [0xffb090, 0xff5a40, 0xe02a20, 0xa01814],
    pale: [0xfffcf2, 0xf2ecdc, 0xd8d0be, 0xb0a894] };
  M.gn_stone = (x, y, w, h, r, face) => {
    // a plate: highlight on the top-left, a bevel of the shade round the right and bottom, a few hairline chips
    const chip = (x * 7 + y * 5) % 23 === 0 && w > 3;
    let i = x + y === 0 || (y === 0 && x < w / 2) ? 0 : edge(x, y, w, h) ? 3 : chip ? 2 : (x + y) < (w + h) * 0.5 ? 1 : 2;
    if (face === 'top') i = Math.max(0, i - 1);
    if (face === 'bottom') i = 3;
    return [0, 255, rgb(GN.stone[i])];
  };
  M.gn_joint = lit(GN.joint);
  M.gn_eye = (x, y) => [0, 255, rgb(GN.eye[x === 0 ? 1 : 2])];
  M.gn_pale = lit(GN.pale);
  const gnome = (name, p) => {
    const sides = (fn) => [-1, 1].flatMap((s) => fn((x, y, z, w, h, d, m) => C(s < 0 ? -x - w : x, y, z, w, h, d, m), s));
    const hY = p.tall ? 34 : 33;
    const crown = p.crown ? [C(-0.5, hY + 7, -2, 1, 4, 1, 'gn_stone'), ...sides((c) => [c(2, hY + 7, -1.5, 1, 2, 1, 'gn_stone'), c(3, hY + 6, -1, 1, 1, 1, 'gn_stone')])] : [];
    const head = B('head', [0, hY, 0], [
      C(-3.5, hY, -3.5, 7, 7, 7, 'gn_stone'), C(-3, hY + 7, -3, 6, 1, 6, 'gn_stone'),
      // the dark recess across the eyes, the slits either side of the long face plate, the plate itself to the chin, the pale diamond above it
      C(-3, hY + 3, -3.8, 6, 2, 1, 'gn_joint'), C(-2.6, hY + 3.5, -4.2, 2, 1, 1, 'gn_eye'), C(0.6, hY + 3.5, -4.2, 2, 1, 1, 'gn_eye'),
      C(-0.8, hY - 1, -4.6, 1.6, 7, 1, 'gn_stone'), C(-0.5, hY + 6, -4.4, 1, 1, 1, 'gn_pale'),
      ...sides((c) => [c(3.5, hY + 1, -3, 1, 4, 6, 'gn_stone')]), ...crown]);
    const pad = p.bulwark ? 6 : 5;
    const shoulders = sides((c) => [c(6, 27, -4, pad, 5, 8, 'gn_stone'), c(6.5, 32, -3.5, pad - 1, 1, 7, 'gn_stone'), c(6, 25, -3.5, 1, 2, 7, 'gn_joint'),
      ...(p.bulwark ? [c(6 + pad - 1, 31, -4, 1, 3, 8, 'gn_stone')] : [])]);
    const arm = (s) => {
      const c = (x, y, z, w, h, d, m) => C(s < 0 ? -x - w : x, y, z, w, h, d, m);
      const fore = [c(6.5, 14, -3, 5, 7, 6, 'gn_stone'), c(7, 11, -2.5, 4, 3, 5, 'gn_stone'), c(7.2, 21, -2, 3, 1, 4, 'gn_joint')];
      const upper = [c(7, 22, -2.5, 4, 6, 5, 'gn_joint')];
      if (s < 0) {
        const strike = B('strike', [-9, 22, 0], fore, [B('held', [-9, 11, -2], [], [], [-90, 0, 0])], [-12, 0, 0]);
        return B('leg_br', [-9, 28, 0], upper, [strike]);
      }
      return B('leg_bl', [9, 28, 0], [...upper, ...fore]);
    };
    const leg = (s) => {
      const c = (x, y, z, w, h, d, m) => C(s < 0 ? -x - w : x, y, z, w, h, d, m);
      const e = s < 0 ? 'r' : 'l';
      const low = B('leg_f' + e + '_low', [s * 3.5, 9, 0], [c(0.3, 1, -3.3, 6.4, 8, 6.6, 'gn_stone'), c(0, 0, -4.5, 7, 1, 8, 'gn_stone'), c(1.5, 8, -3.8, 3.5, 2, 1, 'gn_stone')]);
      return B('leg_f' + e, [s * 3.5, 16, 0], [c(0.5, 9, -3, 6, 7, 6, 'gn_joint')], [low]);
    };
    const hip = p.bulwark ? 4 : 3;
    const plates = sides((c, s) => [B('plate_' + (s < 0 ? 'r' : 'l'), [s * 5, 18, 0], [c(4.5, 12, -3.5, 2, 6, 7, 'gn_stone'), c(5 + hip - 3, 11, -3, hip - 1, 1, 6, 'gn_stone')], [], [0, 0, -s * 16])]);
    const torso = [C(-4, 16, -2.5, 8, 3, 5, 'gn_joint'), C(-3, 19, -2, 6, 2, 4, 'gn_stone'), C(-3.5, 21, -2.3, 7, 1, 4.6, 'gn_joint'), C(-3.2, 22, -2, 6.4, 2, 4, 'gn_stone'),
      C(-6, 24, -4, 12, 9, 8, 'gn_stone'), C(-4, 26, -4.6, 8, 5, 1, 'gn_stone'), C(-2, 33, -3, 4, 1, 5, 'gn_joint'), ...shoulders];
    const big = (b) => ({ ...b, o: b.o.map((v) => v * 1.4), cubes: b.cubes.map((c) => ({ ...c, f: c.f.map((v) => v * 1.4), s: c.s.map((v) => Math.max(1, Math.round(v * 1.4))) })), kids: b.kids.map(big) });
    RF.specs[name] = { name, kind: 'model', tex: [256, 128], tint: '#ffffff',
      mounts: { root: [big(B('torso', [0, 18, 0], torso, [head, arm(-1), arm(1), leg(-1), leg(1), ...plates]))] } };
  };
  gnome('war_gnome', {});
  gnome('war_gnome_crowned', { crown: true });
  gnome('war_gnome_bulwark', { bulwark: true, tall: true });

  // ---------------------------------------------------------------------------------------------------------------------------------------------------------
  // Greater elementals (canon: Hinata's group, pale upper bodies, dark torso panels, branching crests, human-like upper bodies with tapering curling lower forms; five
  // glows, cyan, green, red-pink, yellow-orange and white: the Colour row). Grey ramps tinted, lit full bright.
  const twig = (n, o, len, r, kids) => B(n, o, [C(o[0] - 0.5, o[1], o[2] - 0.5, 1, len, 1, kids && kids.length ? 'e4grey' : 'e4tip')], kids || [], r);
  const crest = (name, p) => {
    // a stem rising from the crown of the head that branches like coral: a middle tine and a tine to each side, each with a twig
    const top = 32 + p.stem;
    const side = (s) => twig('crest_' + (s < 0 ? 'r' : 'l'), [0, top, 1], p.arm, [0, 0, -s * p.spread], [twig('crest_' + (s < 0 ? 'r' : 'l') + '_twig', [0, top + p.arm, 1], 2, [0, 0, -s * 40])]);
    const mid = twig('crest_mid', [0, top, 1], p.mid, [0, 0, 0], [twig('crest_mid_l', [0, top + p.mid - 1, 1], 2, [0, 0, -35]), twig('crest_mid_r', [0, top + p.mid - 1, 1], 2, [0, 0, 35])]);
    const stem = B('crest', [0, 32, 1], [C(-1, 32, 0.5, 2, 1, 2, 'e4grey'), C(-0.5, 33, 0.5, 1, p.stem - 1, 1, 'e4grey')], [mid, side(-1), side(1)], [p.lean, 0, 0]);
    RF.specs[name] = { name, kind: 'piece', tex: [32, 32], tint: '#8fe8ff', glow: true, mounts: { head: [stem] } };
  };
  crest('elemental_crest', { stem: 3, arm: 4, mid: 4, spread: 38, lean: 18 });
  crest('elemental_crest_tall', { stem: 4, arm: 5, mid: 6, spread: 24, lean: 6 });
  crest('elemental_crest_swept', { stem: 2, arm: 5, mid: 5, spread: 42, lean: 52 });

  // the pale body with the dark panel on the torso, front and back; panel(x, y) on the 8 by 12 face says where it is
  const bodyPiece = (name, panel) => {
    M['eb_' + name] = (x, y, w, h, r, face) => {
      if ((face === 'front' || face === 'back') && w === 8 && panel(x, y)) {
        const rim = !panel(x - 1, y) || !panel(x + 1, y) || !panel(x, y - 1) || !panel(x, y + 1);
        return [0, 255, rgb(rim ? 0x6e6e6e : (x + y) % 5 === 0 ? 0x4e4e4e : 0x565656)];
      }
      let i = x + y === 0 ? 0 : edge(x, y, w, h) ? 2 : (x + 2 * y) % 9 === 0 ? 2 : 1;
      if (face === 'top') i = 0;
      return [0, 255, rgb([0xffffff, 0xeeeeee, 0xd4d4d4, 0xb0b0b0][i])];
    };
    const mat = 'eb_' + name;
    const arm = (s) => C(s < 0 ? -8 : 4, 12, -2, 4, 12, 4, mat);
    RF.specs[name] = { name, kind: 'piece', tex: [64, 32], tint: '#c8f4ff', glow: true, mounts: {
      body: [B('body_' + name, [0, 24, 0], [{ ...C(-4, 12, -2, 8, 12, 4, mat), inf: 0.35 }])],
      right_arm: [B('arm_r_' + name, [-5, 22, 0], [{ ...arm(-1), inf: 0.35 }])], left_arm: [B('arm_l_' + name, [5, 22, 0], [{ ...arm(1), inf: 0.35 }])] } };
  };
  bodyPiece('elemental_body', (x, y) => x >= 2 && x <= 5 && y >= 1 && y <= 10 && !((x === 2 || x === 5) && (y === 1 || y === 10)));
  bodyPiece('elemental_body_v', (x, y) => y >= 0 && y <= 9 && Math.abs(x - 3.5) <= 3.5 - y * 0.38 && Math.abs(x - 3.5) >= 0.5 - (y > 6 ? 1 : 0) - 0.01 + (y < 2 ? 1.2 : 0) - 1.2);
  bodyPiece('elemental_body_band', (x, y) => (y >= 2 && y <= 4) || (x >= 3 && x <= 4 && y >= 4 && y <= 9));

  // the lower form: it narrows from the hips to a point and curls; alpha thins toward the tip
  M.e4trail = (x, y, w, h, r, face) => {
    let i = x + y === 0 ? 0 : edge(x, y, w, h) ? 2 : (x + y) % 4 === 0 ? 2 : 1;
    if (face === 'top') i = 0;
    if (face === 'bottom') i = 3;
    return [0, 235, rgb(GREY[i])];
  };
  M.e4trail_thin = (x, y, w, h) => [0, 190, rgb(GREY[x + y === 0 ? 0 : 1])];
  const trail = (name, segs, tint) => {
    // segs: [width, height, depth, rotation] from the hips down; each hangs from the bottom of the one above
    let bone = null;
    let y = 12;
    const placed = segs.map(([w, h, d, r]) => { const top = y; y -= h; return { w, h, d, r, top }; });
    for (let i = placed.length - 1; i >= 0; i--) {
      const s = placed[i];
      bone = B(i ? 'trail_' + i : 'trail', [0, s.top, 0], [C(-s.w / 2, s.top - s.h, -s.d / 2, s.w, s.h, s.d, i >= placed.length - 2 ? 'e4trail_thin' : 'e4trail')], bone ? [bone] : [], [-s.r[0], s.r[1], s.r[2]]);
    }
    RF.specs[name] = { name, kind: 'piece', tex: [64, 64], tint, glow: true, mounts: { body: [bone] } };
  };
  trail('elemental_trail', [[9, 4, 5, [0, 0, 0]], [7, 4, 4, [10, 0, 0]], [5, 3, 3, [14, 0, 6]], [3, 3, 2, [18, 0, 10]], [2, 2, 2, [30, 0, 12]], [1, 2, 1, [55, 0, 10]], [1, 2, 1, [60, 0, 0]]], '#c8f4ff');
  trail('elemental_trail_coil', [[9, 4, 5, [0, 0, 0]], [7, 3, 4, [8, 30, 10]], [5, 3, 3, [6, 40, 14]], [4, 3, 3, [6, 40, 16]], [3, 2, 2, [8, 45, 18]], [2, 2, 2, [10, 45, 20]], [1, 2, 1, [30, 45, 24]]], '#c8f4ff');

  // Undine (canon: a slender humanoid upper body with long fingers, fluid curling trails with detached droplets round the lower body): a short skirt of water at the
  // hips, thin streams that curl away from it in different directions, droplets floating round them
  M.e4drop = (x, y, w, h) => [0, 225, rgb(x + y === 0 ? GREY[0] : GREY[1])];
  const undine = (name, streams, drops) => {
    const kids = streams.map(([ox, oz, n, turn, curl], k) => {
      let bone = null;
      for (let i = n - 1; i >= 0; i--) {
        const top = 9 - i * 2.4;
        const w = Math.max(1, 2 - i * 0.3);
        bone = B('stream_' + k + '_' + i, [ox, top, oz], [C(ox - w / 2, top - 2.6, oz - w / 2, w, 3, w, i >= n - 2 ? 'e4trail_thin' : 'e4trail')], bone ? [bone] : [], i ? [-curl[0], 0, -curl[1]] : [-turn[0], 0, -turn[1]]);
      }
      return bone;
    });
    const dropBone = B('droplets', [0, 6, 0], drops.map(([x, y, z, s]) => C(x - s / 2, y, z - s / 2, s, s, s, 'e4drop')));
    RF.specs[name] = { name, kind: 'piece', tex: [64, 64], tint: '#8fd8ff', glow: true,
      mounts: { body: [B('skirt', [0, 12, 0], [C(-4.4, 9, -2.4, 8.8, 3, 4.8, 'e4trail'), C(-3.6, 7.6, -1.8, 7.2, 1.4, 3.6, 'e4trail')], [...kids, dropBone])] } };
  };
  undine('undine_trails', [[-2.4, -0.6, 5, [4, -6], [14, -22]], [2.4, -0.6, 5, [4, 6], [14, 22]], [0, 1.2, 5, [10, 0], [22, 6]]],
    [[-5.5, 4, -1, 1], [5, 2, 1, 1], [-2, -2, 3, 1], [3.5, -3.5, -1, 1], [0.5, 1, -3, 1]]);
  undine('undine_trails_spray', [[-3, -0.8, 5, [6, -22], [10, -24]], [3, -0.8, 5, [6, 22], [10, 24]], [-1.2, 1.4, 5, [16, -8], [18, -8]], [1.2, 1.4, 5, [16, 8], [18, 8]], [0, -1.5, 4, [-10, 0], [-14, 0]]],
    [[-6.5, 5, -1, 1], [6.5, 3, 1, 1], [-3, -3, 4, 1], [4, -4, -2, 1], [0, 2, -3.5, 1], [-6, -1, 2, 1], [6, 0, -2, 1], [1, -6, 3, 1], [-1.5, 7, 3, 1]]);

  // ---------------------------------------------------------------------------------------------------------------------------------------------------------
  // Ifrit (canon: two ridged dark brown horns with broad bases sweeping outward and curving up to fine points; pointed ears; one long smooth brown tail tapering to a
  // point; long pointed fingernails and shorter pointed toenails; bright yellow, orange and red fissure-like ember areas on the throat, breastbone, chest, shoulders,
  // arms and abdomen of a dark brown body; black eye surrounds running into dark cheek streaks, eye centres red in battle: a face mask, FaceMask)
  M.ifr_ridge = (x, y, w, h, r, face) => [0, 255, rgb(GREY[x + y === 0 ? 1 : edge(x, y, w, h) ? 3 : 2])];
  const ifritHorns = (name, segs) => {
    // segs: [dx out, dy up, dz back, w, h] from the root at the side of the crown; ridges every other segment, the last two the lighter tip
    const side = (s) => {
      let x = 2.2, y = 31.5, z = -0.5;
      const cubes = segs.map(([dx, dy, dz, w, h], i) => {
        const c = C(s > 0 ? x : -x - w, y, z - w / 2, w, h, w, i >= segs.length - 2 ? 'e4tip' : i % 2 ? 'ifr_ridge' : 'e4grey');
        x += dx; y += dy; z += dz;
        return c;
      });
      return B(s < 0 ? 'horn_r' : 'horn_l', [s * 2.5, 32, 0], cubes);
    };
    RF.specs[name] = { name, kind: 'piece', tex: [32, 32], tint: '#5a3a2c', mounts: { head: [side(-1), side(1)] } };
  };
  ifritHorns('ifrit_horns', [[1.5, 1, 0, 3, 2], [1.5, 0.6, 0, 2.5, 2], [1.2, 1, 0, 2, 2], [0.6, 1.5, 0, 2, 2], [0.2, 1.6, 0, 1.5, 2], [0, 1.4, 0, 1, 2], [0, 1, 0, 1, 1]]);
  ifritHorns('ifrit_horns_swept', [[1.5, 0.6, 0.8, 3, 2], [1.3, 0.4, 1, 2.5, 2], [0.8, 0.8, 1.2, 2, 2], [0.4, 1, 1.2, 2, 2], [0.2, 1, 1, 1.5, 2], [0, 0.8, 1, 1, 2], [0, 0.6, 0.8, 1, 1]]);
  ifritHorns('ifrit_horns_short', [[1.5, 1, 0, 3, 2], [1, 1, 0, 2, 2], [0.4, 1.4, 0, 1.5, 2], [0, 1, 0, 1, 1]]);

  const ifritEars = (name, segs, yaw, tilt) => {
    const side = (s) => {
      const cubes = segs.map(([len, h, d], i) => {
        const x0 = 4 + segs.slice(0, i).reduce((a, g) => a + g[0], 0);
        return C(s > 0 ? x0 : -x0 - len, 28.5 - h / 2, 0.5 - d / 2, len, h, d, i === segs.length - 1 ? 'e4tip' : i === 0 && segs.length < 3 ? 'e4edark' : 'e4grey');
      });
      return B(s < 0 ? 'ear_r' : 'ear_l', [s * 4, 28.5, 0.5], cubes, [], [0, s * yaw, s * -tilt]);
    };
    RF.specs[name] = { name, kind: 'piece', tex: [32, 32], tint: '#8a5a44', mounts: { head: [side(-1), side(1)] } };
  };
  ifritEars('ifrit_ears', [[1, 3, 2], [1, 2, 1], [1, 1, 1]], 28, 18);
  ifritEars('ifrit_ears_long', [[1, 3, 2], [1, 2, 1], [2, 2, 1], [1, 1, 1]], 34, 22);
  ifritEars('ifrit_ears_small', [[1, 2, 2], [1, 1, 1]], 20, 10);

  const ifritTail = (name, segs) => {
    // segs: [length, thickness, rotation of the joint]; nested, so each joint bends the rest
    let bone = null;
    let z = 2;
    const placed = segs.map(([len, t, r]) => { const z0 = z; z += len; return { len, t, r, z0 }; });
    for (let i = placed.length - 1; i >= 0; i--) {
      const s = placed[i];
      bone = B(i ? 'tail' + i : 'tail', [0, 11, s.z0], [C(-s.t / 2, 11 - s.t / 2, s.z0, s.t, s.t, s.len, i === placed.length - 1 ? 'e4tip' : 'e4grey')], bone ? [bone] : [], s.r);
    }
    RF.specs[name] = { name, kind: 'piece', tex: [32, 32], tint: '#5c3a2a', mounts: { body: [bone] } };
  };
  ifritTail('ifrit_tail', [[3, 2, [-38, 0, 0]], [3, 2, [-14, 0, 0]], [3, 2, [-10, 0, 0]], [3, 1.5, [-8, 0, 0]], [3, 1, [-4, 0, 0]], [2, 1, [6, 0, 0]], [2, 1, [10, 0, 0]]]);
  ifritTail('ifrit_tail_curl', [[3, 2, [-30, 0, 0]], [3, 2, [-12, 0, 0]], [3, 2, [-6, 0, 0]], [3, 1.5, [20, 0, 0]], [2, 1, [40, 0, 0]], [2, 1, [50, 0, 0]], [2, 1, [55, 0, 0]]]);
  ifritTail('ifrit_tail_short', [[3, 2, [-34, 0, 0]], [3, 1.5, [-10, 0, 0]], [2, 1, [8, 0, 0]], [2, 1, [12, 0, 0]]]);

  const ifritClaws = (name, len, toe) => {
    const arm = (s) => {
      const x0 = s < 0 ? -8 : 4;
      const cubes = [0, 1, 2, 3].flatMap((i) => {
        const x = x0 + 0.1 + i * 1.02;
        const l = i === 0 || i === 3 ? len - 1 : len;
        return [C(x, 12 - l, -2.1, 1, l, 1, 'e4edark'), C(x, 12 - l - 1, -2.4, 1, 1, 1, 'e4tip')];
      });
      return B(s < 0 ? 'claws_r' : 'claws_l', [5 * s, 22, 0], cubes);
    };
    const foot = (s) => {
      const x0 = s < 0 ? -3.9 : -0.1;
      const cubes = toe ? [0, 1, 2].map((i) => C(x0 + 0.5 + i * 1.3, 0, -2 - toe, 1, 1, toe, i === 1 ? 'e4grey' : 'e4edark')) : [];
      return B(s < 0 ? 'toes_r' : 'toes_l', [s < 0 ? -1.9 : 1.9, 12, 0], cubes);
    };
    RF.specs[name] = { name, kind: 'piece', tex: [32, 32], tint: '#9a7a5e', mounts: { right_arm: [arm(-1)], left_arm: [arm(1)], right_leg: [foot(-1)], left_leg: [foot(1)] } };
  };
  ifritClaws('ifrit_claws', 3, 1);
  ifritClaws('ifrit_claws_long', 4, 2);
  ifritClaws('ifrit_claws_short', 2, 1);

  // the embers (canon: bright fissure-like ember areas on the throat, breastbone, chest, shoulders, arms and abdomen of a dark body, not the legs): a dark overlay on the
  // torso, arms and legs with sparse branching crack lines, densest on the chest and arms and thinning out toward the legs. One grey ramp, a dark base and bright cracks,
  // tinted orange; PiecesLayer draws the cracks once more with the additive eyes render type (PieceNames.GLOW_PASS), so they glow where the base only takes the light.
  const ASH = [0x3c, 0x32, 0x2a, 0x20]; // dark: the glow pass adds the whole texture at full bright, so the base must stay near black
  const cracks = (lines) => {
    const set = new Map();
    for (const pts of lines) {
      for (let i = 0; i + 1 < pts.length; i++) {
        const [x0, y0] = pts[i], [x1, y1] = pts[i + 1];
        const n = Math.max(Math.abs(x1 - x0), Math.abs(y1 - y0), 1);
        for (let t = 0; t <= n; t++) set.set(Math.round(x0 + ((x1 - x0) * t) / n) + ',' + Math.round(y0 + ((y1 - y0) * t) / n), 0);
      }
    }
    // a dim rim on every other side pixel of a crack, where it is not crack already
    const out = new Map(set);
    for (const k of set.keys()) {
      const [x, y] = k.split(',').map(Number);
      for (const [dx, dy] of [[1, 0], [0, 1]]) if (!out.has(x + dx + ',' + (y + dy)) && (x + y) % 2 === 0) out.set(x + dx + ',' + (y + dy), 1);
    }
    return out;
  };
  const embers = (name, faces) => {
    const maps = Object.fromEntries(Object.entries(faces).map(([k, v]) => [k, cracks(v)]));
    const mat = (part) => (x, y, w, h, r, face) => {
      const m = maps[part + ':' + face] || maps[part + ':*'];
      const e = m && m.get(x + ',' + y);
      if (e !== undefined) return [0, 255, rgb(e === 0 ? 0xffffff : 0x9a9a9a)];
      // plain plates of the two middle shades with a sparse, low-contrast fleck, so the bright cracks carry the colour
      let i = x + y === 0 ? 0 : edge(x, y, w, h) ? 3 : (x * 3 + y * 5) % 11 === 0 ? 2 : 1;
      if (face === 'top') i = Math.max(0, i - 1);
      const v = ASH[i];
      return [0, 255, [v, v, v]];
    };
    M['ifr_' + name + '_torso'] = mat('torso');
    M['ifr_' + name + '_arm'] = mat('arm');
    M['ifr_' + name + '_leg'] = mat('leg');
    const arm = (s) => ({ ...C(s < 0 ? -8 : 4, 12, -2, 4, 12, 4, 'ifr_' + name + '_arm'), inf: 0.35 });
    const legC = (s) => ({ ...C(s < 0 ? -3.9 : -0.1, 0, -2, 4, 12, 4, 'ifr_' + name + '_leg'), inf: 0.35 });
    RF.specs[name] = { name, kind: 'piece', tex: [64, 64], tint: '#e08030', mounts: {
      body: [B('body_' + name, [0, 24, 0], [{ ...C(-4, 12, -2, 8, 12, 4, 'ifr_' + name + '_torso'), inf: 0.35 }])],
      right_arm: [B('arm_r_' + name, [-5, 22, 0], [arm(-1)])], left_arm: [B('arm_l_' + name, [5, 22, 0], [arm(1)])],
      right_leg: [B('leg_r_' + name, [-1.9, 12, 0], [legC(-1)])], left_leg: [B('leg_l_' + name, [1.9, 12, 0], [legC(1)])] } };
  };
  // faces are 8 by 12 (torso front and back), 4 by 12 (arm and leg sides), 4 by 4 (tops); y 0 is the top of the face
  const chest = [[[4, 0], [4, 2], [3, 3], [3, 5], [4, 6], [4, 8], [3, 10]], [[3, 3], [2, 3], [1, 2], [0, 2]], [[3, 4], [5, 5], [6, 5], [7, 6]], [[4, 8], [5, 9], [6, 9]]];
  embers('ifrit_embers', {
    'torso:front': chest, 'torso:back': [[[3, 0], [3, 2], [4, 3], [4, 6]], [[3, 2], [2, 3], [1, 3]]], 'torso:top': [[[1, 1], [3, 2]]],
    'arm:*': [[[1, 0], [1, 3], [2, 5], [2, 7]], [[1, 3], [0, 4]]], 'arm:top': [[[1, 1], [2, 2]]], 'leg:*': [[[1, 0], [2, 2]]],
  });
  embers('ifrit_embers_bright', {
    'torso:front': [...chest, [[3, 5], [2, 6], [1, 7]], [[5, 5], [5, 3], [6, 2]], [[4, 6], [5, 7], [6, 8]]], 'torso:back': [[[3, 0], [3, 2], [4, 3], [4, 6], [3, 8]], [[3, 2], [2, 3], [1, 3]], [[4, 5], [5, 6], [6, 6]]],
    'torso:top': [[[1, 1], [3, 2], [5, 1]]],
    'arm:*': [[[1, 0], [1, 3], [2, 5], [2, 8]], [[1, 3], [0, 4]], [[2, 5], [3, 6]], [[2, 8], [1, 10]]], 'arm:top': [[[1, 1], [2, 2]]], 'leg:*': [[[1, 0], [1, 2], [2, 4]]],
  });
  embers('ifrit_embers_few', { 'torso:front': [[[4, 0], [4, 2], [3, 3], [3, 5]], [[3, 3], [2, 3], [1, 2]]], 'arm:top': [[[1, 1], [2, 2]]], 'arm:*': [[[1, 0], [1, 3], [2, 5]]] });

  // ---------------------------------------------------------------------------------------------------------------------------------------------------------
  // Sylphide (canon: translucent turquoise insect-like wings with long upper lobes, fine veins and a smaller lower lobe; a bright cyan-green outline): two plates a side,
  // their outline and veins painted in the alpha, lit full bright
  const lobe = (id, L, Wd, skew) => {
    // u along the lobe from its root, v across it; the outline swells to its widest past the middle and rounds at the tip
    const half = (u) => { const t = u / (L - 1); return Wd * Math.pow(Math.sin(Math.PI * Math.min(1, t * 0.92 + 0.04)), 0.75) * (0.6 + 0.4 * Math.min(1, t * skew)); };
    plate(id, L, Math.ceil(Wd * 2) + 1, (u, v) => {
      const mid = Wd;
      const d = v - mid;
      const hw = half(u);
      if (Math.abs(d) > hw + 0.25) return null;
      const rim = Math.abs(d) > hw - 0.9 || u >= L - 1;
      const vein = Math.abs(d) < 0.5 || (u % 4 === 1 && Math.abs(d) < hw - 0.5) || Math.abs(Math.abs(d) - hw * 0.5) < 0.4;
      // the root, where the lobe joins the back, is the darkest shade
      return u <= 1 ? [230, GREY[3]] : rim ? [225, u <= 4 ? GREY[2] : GREY[0]] : vein ? [190, u <= 4 ? GREY[2] : GREY[1]] : u <= 3 ? [130, GREY[2]] : [96, GREY[0]];
    });
    return { L, H: Math.ceil(Wd * 2) + 1, mid: Wd };
  };
  const sylph = (name, up, low) => {
    const U = lobe('syu_' + name, up.L, up.W, up.skew);
    const D = lobe('syd_' + name, low.L, low.W, low.skew);
    const bones = [-1, 1].flatMap((s) => {
      const e = s < 0 ? 'r' : 'l';
      const cube = (P, id, y0) => ({ f: [s > 0 ? 1 : -1 - P.L, y0 - P.mid, 2.6], s: [P.L, P.H, 1], mat: id + (s > 0 ? '_l' : '_r') });
      return [B('wing_' + e + '_up', [s, 21, 3], [cube(U, 'syu_' + name, 21)], [], [0, s * up.sweep, -s * up.rise]),
        B('wing_' + e + '_low', [s, 18, 3], [cube(D, 'syd_' + name, 18)], [], [0, s * low.sweep, s * low.drop])];
    });
    RF.specs[name] = { name, kind: 'piece', tex: [64, 64], tint: '#86f4e6', glow: true, mounts: { body: bones } };
  };
  sylph('sylphide_wings', { L: 21, W: 3.5, skew: 1.6, sweep: 26, rise: 32 }, { L: 10, W: 2.6, skew: 1.2, sweep: 30, drop: 28 });
  sylph('sylphide_wings_long', { L: 24, W: 3, skew: 2, sweep: 30, rise: 40 }, { L: 11, W: 2, skew: 1.4, sweep: 34, drop: 36 });
  sylph('sylphide_wings_round', { L: 13, W: 4.5, skew: 1, sweep: 22, rise: 24 }, { L: 9, W: 3.5, skew: 1, sweep: 26, drop: 22 });

  // ---------------------------------------------------------------------------------------------------------------------------------------------------------
  // Seraph (canon: three pairs of white wings on the back when displayed, six in total; the feathers layered, as in the light-novel art of a former Seraph). Each wing
  // is one plate painted as a bird's: coverts along the arm, secondaries hanging from it, primaries fanning from the wrist, overlapping like shingles, in a grey ramp
  // that the white tint keeps white; the three pairs stand above one another.
  const featherWing = (id, cfg) => {
    const grid = Array.from({ length: cfg.W }, () => Array(cfg.H).fill(null));
    const feather = (x0, y0, ang, len, wd, base) => {
      const ca = Math.cos((ang * Math.PI) / 180), sa = Math.sin((ang * Math.PI) / 180);
      for (let t = 0; t <= len; t += 0.5) {
        for (let k = -((wd - 1) >> 1); k <= wd >> 1; k++) {
          const px = Math.round(x0 + ca * t - sa * k), py = Math.round(y0 + sa * t + ca * k);
          if (px < 0 || px >= cfg.W || py < 0 || py >= cfg.H) continue;
          grid[px][py] = Math.min(3, base + (k < 0 ? 1 : 0) + (t > len - 1 ? 1 : 0));
        }
      }
    };
    const [sh, el, wr] = cfg.arm;
    const along = (a, b, t) => [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t];
    cfg.prim.forEach(([ang, len], i) => feather(wr[0], wr[1], ang, len, 3, i % 2));
    for (let i = 0; i < cfg.sec; i++) { const p = along(el, wr, i / (cfg.sec - 1)); feather(p[0], p[1], cfg.secAngle - i * 2, cfg.secLen - i * 0.6, 3, 1 + (i % 2)); }
    for (let i = 0; i < 3; i++) { const p = along(sh, el, (i + 0.5) / 3); feather(p[0], p[1], cfg.secAngle + 8, cfg.tertLen, 3, 2); }
    for (let i = 0; i < cfg.cov; i++) {
      const p = i < cfg.cov / 2 ? along(sh, el, (i + 0.5) / (cfg.cov / 2)) : along(el, wr, (i - cfg.cov / 2 + 0.5) / (cfg.cov / 2));
      feather(p[0], p[1] - 1, cfg.secAngle, cfg.covLen, 3, 0);
    }
    // v counts up from the plate's bottom: the arm is near the top
    plate(id, cfg.W, cfg.H, (u, v) => { const s = grid[u] && grid[u][v]; return s === null || s === undefined ? null : [255, [0xffffff, 0xf0f0f0, 0xd8d8d8, 0xb4b4b4][s]]; });
  };
  const seraph = (name, pairs) => {
    const bones = [];
    pairs.forEach((cfg, n) => {
      featherWing('srw_' + name + n, cfg);
      for (const s of [-1, 1]) {
        const e = s < 0 ? 'r' : 'l';
        const cubes = [{ f: [s > 0 ? 1.5 : -1.5 - cfg.W, cfg.y0 - cfg.armV, 3 + n * 0.6], s: [cfg.W, cfg.H, 1], mat: 'srw_' + name + n + (s > 0 ? '_l' : '_r') }];
        bones.push(B('wing_' + e + '_' + (n + 1), [s * 1.5, cfg.y0, 3 + n * 0.6], cubes, [], [0, s * cfg.turn, -s * cfg.lift]));
      }
    });
    RF.specs[name] = { name, kind: 'piece', tex: [128, 128], tint: '#f4f2ff', mounts: { body: bones } };
  };
  const spreadWing = (W, H, armV, y0, lift, turn, scale) => ({ W, H, armV, y0, lift, turn, arm: [[0, H - 2], [Math.round(5 * scale), H - 1], [Math.round(11 * scale), H - 2]],
    prim: [[12, 15], [-2, 16], [-16, 16], [-30, 15], [-44, 13], [-58, 11], [-72, 9]].map(([a, l]) => [a, Math.round(l * scale)]), sec: 6, secAngle: -82, secLen: Math.round(10 * scale), tertLen: 5, cov: 8, covLen: 4 });
  // v counts up, so the feathers hang from the arm at negative angles (the primaries fan from out-and-level to down)
  seraph('seraph_wings', [spreadWing(27, 18, 16, 24, 34, 20, 1.0), spreadWing(26, 17, 15, 21, 4, 24, 0.95), spreadWing(22, 15, 13, 17, -26, 28, 0.82)]);
  seraph('seraph_wings_raised', [spreadWing(27, 18, 16, 24, 58, 16, 1.0), spreadWing(26, 17, 15, 21, 30, 20, 0.95), spreadWing(22, 15, 13, 17, 2, 26, 0.82)]);
  const foldWing = (W, H, armV, y0, turn, lift) => ({ W, H, armV, y0, lift, turn, arm: [[0, H - 2], [2, H - 4], [4, H - 7]],
    prim: [[-80, 12], [-86, 13], [-92, 13], [-98, 12], [-104, 11], [-110, 9]], sec: 5, secAngle: -88, secLen: 9, tertLen: 5, cov: 6, covLen: 4 });
  seraph('seraph_wings_folded', [foldWing(12, 20, 18, 24, 8, -6), foldWing(12, 19, 17, 21, 12, -12), foldWing(11, 17, 15, 18, 16, -18)]);
})();
