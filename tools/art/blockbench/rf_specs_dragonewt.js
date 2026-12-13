// The Dragonewt's two true forms (docs/art/canon/gabiru-lizardman.md, "Owner-supplied references (2026-12-12): two Dragonewt true forms"; hair and clothing left out).
// Draconic (Gabiru): our own body, player-sized and humanoid in stance: a dragon head with a long snout, a scaled face and a heavy brow, two long horns sweeping back from
// the top of the head, one pair of bat wings on the back, a thick tail, claws on the hands and feet, a cream belly and throat. Scales purple by default; the Scales colour
// slot repaints the purple ramp and the wing membrane together (ShowLooks.paint), so the followers' green, tan and blue wings match their scales. Eyes are one bone painted
// in the colours of the eye style. Humanoid (Souka): pieces on the player's own skin: two red-brown horns curving up and back from the sides of the head, red bat wings
// with darker spars. Load after rf_lib.js. Style guide: 4-shade ramps lit from the top left, real colours on the body, every pixel exactly a ramp colour.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const px = (c) => [0, 255, [c >> 16, (c >> 8) & 255, c & 255]];
  const SIDE = { top: 0, front: 0, right: 1, left: 1, back: 1, bottom: 2 };
  const shade = (x, y, w, h, face) => {
    const rim = (x === w - 1 && w > 1) || (y === h - 1 && h > 1);
    const base = rim ? 3 : x + y === 0 ? 0 : x + y < (w + h) * 0.45 ? 1 : 2;
    return Math.min(3, base + (rim ? 0 : Math.min(1, SIDE[face] || 0)));
  };
  const noisy = (i, r) => {
    const n = r();
    return n < 0.07 ? Math.max(0, i - 1) : n < 0.17 ? Math.min(3, i + 1) : i;
  };
  const ramps = {
    dscale: [0x9a7cc4, 0x7556a3, 0x553a80, 0x36235a],
    dbelly: [0xfff4d6, 0xeedcb0, 0xd4be8c, 0xa89064],
    dhorn: [0xf4ecdc, 0xd8ccb4, 0xb0a288, 0x7a6e5a],
    dclaw: [0xf6efe0, 0xdcd0b8, 0xb8a888, 0x86785e],
    dmouth: [0x5a2a2e, 0x3e1c20, 0x2a1215, 0x1a0a0c],
    eye_in: [0xfe01a1, 0xfe02a2, 0xfe03a3, 0xfe04a4],
    eye_out: [0xfe11b1, 0xfe12b2, 0xfe13b3, 0xfe14b4]
  };
  for (const [k, ramp] of Object.entries(ramps)) {
    RF.materials[k] = (x, y, w, h, r, face) => px(ramp[k.startsWith('eye') ? 1 : noisy(shade(x, y, w, h, face), r)]);
  }
  // scales: a staggered grid, the top pixel of each scale lit and its lower right dark
  RF.materials.dscale = (x, y, w, h, r, face) => {
    let i = noisy(shade(x, y, w, h, face), r);
    const cx = (x + (Math.floor(y / 2) % 2)) % 3, cy = y % 2;
    if (cy === 0 && cx === 0) i = Math.max(0, i - 1);
    else if (cy === 1 && cx === 2) i = Math.min(3, i + 1);
    return px(ramps.dscale[i]);
  };
  // the belly plates: cream bands two pixels high, a darker seam between them
  RF.materials.dbelly = (x, y, w, h, r, face) => px(ramps.dbelly[face !== 'front' ? 2 : y % 2 === 1 ? 2 : x === 0 || x === w - 1 ? 1 : 0]);

  const B = (n, o, cubes = [], kids = [], r) => ({ n, o, cubes, kids, r });
  const C = (x, y, z, w, h, d, mat = 'dscale') => ({ f: [x, y, z], s: [w, h, d], mat });
  const sides = (fn) => [-1, 1].flatMap((s) => fn((x, y, z, w, h, d, m) => C(s < 0 ? -x - w : x, y, z, w, h, d, m), s));

  // ---- the head: a scaled skull, a heavy brow, a long snout with a cream jaw and throat, nostrils low on the snout's front (at the brow they read as red eyes) and teeth; eyes under the brow, on the snout's top and a little ahead of the brow so they show from the front ----
  const skull = [C(-4, 24, -4, 8, 6, 7), C(-4.5, 29, -5, 9, 2, 3), C(-3, 25, -9, 6, 3.5, 5), C(-2.5, 25.5, -13, 5, 3, 4), C(-2, 28, -12.5, 4, 1, 3), C(-2.5, 23.5, -12.5, 5, 1.5, 8.5, 'dbelly'), C(-3, 23.5, -4, 6, 1, 5, 'dbelly'),
    C(-2.6, 25, -13.1, 5.2, 0.6, 9, 'dmouth'), ...sides((c) => [c(0.8, 26.4, -13.2, 1, 1, 1, 'dscale'), c(1.6, 24.4, -12.4, 1, 1, 1, 'dclaw'), c(1.6, 24.4, -9.6, 1, 1, 1, 'dclaw'), c(1.6, 24.4, -6.8, 1, 1, 1, 'dclaw')])];
  // horn variants: two long horns sweeping back from the top of the head (canon), short stubs, horns that curl down behind the head
  const horn = (name, segs) => B(name, [0, 30, -1], sides((c) => {
    let y = 30, z = -2, out = [];
    segs.forEach(([w, dy, dz], i) => { out.push(c(1.5 + (i > 1 ? 0.5 : 0), y, z, w, w, 2, 'dhorn')); y += Math.max(-0.9, dy); z += dz; });
    return out;
  }));
  const horns = [horn('dnewt_horns_swept', [[2, 1.4, 1.6], [2, 1.2, 1.8], [1, 0.8, 1.8], [1, 0.5, 1.6], [1, 0.2, 1.4]]),
    horn('dnewt_horns_short', [[2, 1.2, 1.2], [1, 0.8, 1.2]]),
    horn('dnewt_horns_curled', [[2, 1.4, 1.4], [2, 0.4, 1.8], [1, -0.8, 1.4], [1, -1.4, 0.6], [1, -1, -0.6]])];
  const eyes = B('eyes', [0, 27, -4], sides((c) => [c(2, 28.5, -5.4, 1, 1, 2, 'eye_in'), c(3, 28.5, -5.4, 1.1, 1, 2, 'eye_out')]));
  const head = B('head', [0, 24, 0], skull, [...horns, eyes]);
  // a short thick neck with a cream throat; named strike so the head lunges on an attack
  const neck = B('strike', [0, 23, 0], [C(-2.5, 22, -2, 5, 2.5, 4), C(-2, 22, -2.3, 4, 2, 1, 'dbelly')], [head]);
  // ---- the body: scaled, a cream belly and chest of banded plates ----
  const body = [C(-4, 12, -2, 8, 11, 4), C(-3, 12.5, -2.6, 6, 10, 1, 'dbelly'), C(-4.5, 20, -2.2, 9, 3, 4.4)];
  // ---- arms and legs: the arms swing with the legs (leg_fl/fr), claws on the hands and the feet; the held item in the hand of one arm ----
  const limbs = sides((c, s) => {
    const end = s < 0 ? 'r' : 'l';
    const hand = [0, 1.5, 3].map((i) => c(4 + i, 10.5, -2.6, 1, 1.5, 1, 'dclaw'));
    const toes = [0, 1.5, 3].map((i) => c(0 + i, 0, -4.4, 1, 1, 1.4, 'dclaw'));
    return [B('leg_f' + end, [s * 5, 22, 0], [c(4, 12, -2, 4, 11, 4), c(4, 18, -2.4, 4, 5, 4.8), ...hand],
        s > 0 ? [B('held', [6, 11.5, -1], [], [], [0, 70, 0])] : []),
      B('leg_b' + end, [s * 2, 12, 0], [c(0, 2, -2, 4, 10, 4), c(0, 7, -2.4, 4, 4, 4.8), c(0, 0, -3, 4, 2, 5), ...toes])];
  });
  // ---- the thick tail, three segments from the lower back to the ground, a cream underside ----
  const tail2 = B('tail_2', [0, 11.5, 11], [C(-1, 10.5, 11, 2, 2, 5), C(-0.5, 11, 16, 1, 1, 2)], [], [12, 0, 0]);
  const tail1 = B('tail_1', [0, 11.5, 6.5], [C(-1.5, 10, 6.5, 3, 3, 5), C(-1, 9.6, 6.5, 2, 0.6, 5, 'dbelly')], [tail2], [12, 0, 0]);
  const tail = B('tail', [0, 11.5, 2], [C(-2.5, 9, 2, 5, 5, 5), C(-2, 8.6, 2, 4, 0.6, 5, 'dbelly')], [tail1], [24, 0, 0]);
  // ---- wings: one pair of bat wings on the back, the membrane in its own purple ramp (recoloured with the scales), the spars in the scale ramp ----
  const wingSet = (name, cfg) => RF.batWing({ id: 'dw_' + name, ramp: [0xb593e0, 0x8f6cc0, 0x6b4c9c, 0x4a3172], arm: 'dscale', rib: 'dscale', y0: 21, ...cfg })
    .map((b) => ({ ...b, n: name + (b.n.endsWith('_l') ? '_l' : '_r') }));
  const wings = [...wingSet('wing_dnewt_bat', { k: 0.95, turn: 30 }), ...wingSet('wing_dnewt_small', { k: 0.6, turn: 36 }), ...wingSet('wing_dnewt_folded', { k: 0.85, turn: 62 })];
  RF.specs.dnewt_draconic = { name: 'dnewt_draconic', kind: 'model', tex: [256, 256], tint: '#ffffff',
    mounts: { root: [B('torso', [0, 12, 0], body, [neck, ...limbs, tail, ...wings])] } };

  // ---- Souka: pieces on the player's own skin ----
  // horns: one grey ramp with the red-brown as the tint (the colour row then recolours them), curving up and back from the sides of the head
  const grey = [0xf4f4f4, 0xd0d0d0, 0xa0a0a0, 0x6c6c6c];
  RF.materials.sk_horn = (x, y, w, h, r, face) => px(grey[Math.min(3, (y === 0 ? 0 : y === h - 1 && h > 1 ? 2 : 1) + (SIDE[face] ? 1 : 0))]);
  const soukaHorn = (name, segs) => {
    const side = (s) => {
      let x = 4, y = 29, z = -1;
      const cubes = segs.map(([w, dx, dy, dz]) => {
        const cube = C(s < 0 ? -x - w : x, y, z, w, Math.max(w, dy + .15), Math.max(w, dz + .15), 'sk_horn');
        x += dx; y += dy; z += dz;
        return cube;
      });
      return B(s < 0 ? 'horn_r' : 'horn_l', [s * 4, 29, 0], cubes);
    };
    RF.specs[name] = { name, kind: 'piece', tex: [64, 64], tint: '#8a4030', mounts: { head: [side(-1), side(1)] } };
  };
  soukaHorn('souka_horns', [[2, 0.4, 1.6, 0.6], [2, 0, 1.6, 1.2], [1, -0.4, 1.2, 1.4], [1, -0.4, 0.6, 1.4], [1, 0, 0, 1]]);
  soukaHorn('souka_horns_short', [[2, 0.4, 1.4, 0.8], [1, 0, 1, 1]]);
  soukaHorn('souka_horns_swept', [[2, 0.6, 1, 1.2], [2, 0.4, 0.6, 1.6], [1, 0.2, 0.2, 1.8], [1, 0, 0, 1.6]]);
  // wings: red membranes with darker spars, in real colours
  const red = [0xf0605a, 0xd03a38, 0xa8242a, 0x781620];
  const spar = [0x6a1a1e, 0x4e1014, 0x380a0e, 0x240608];
  RF.materials.sk_spar = (x, y, w, h, r, face) => px(spar[Math.min(3, shade(x, y, w, h, face))]);
  const soukaWing = (name, cfg) => {
    RF.specs[name] = { name, kind: 'piece', tex: [128, 128], tint: '#ffffff', mounts: { body: RF.batWing({ id: 'sw_' + name, ramp: red, arm: 'sk_spar', rib: 'sk_spar', ...cfg }) } };
  };
  soukaWing('souka_wings', { k: 1, turn: 26 });
  soukaWing('souka_wings_small', { k: 0.6, turn: 34 });
  soukaWing('souka_wings_swept', { k: 1, turn: 52 });
})();
