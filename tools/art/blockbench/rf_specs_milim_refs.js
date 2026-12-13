// Milim Nava, True Dragonoid true form, from the owner's reference images (docs/art/canon/milim-nava.md, "Owner-supplied references (2026-12-12)"): an iridescent pale
// white horn, black-spar wings with a blue-grey membrane, the banded tail, long red claws on hands and feet, the dragon hide (black scales, gold-tan inner arms and
// thighs, red belly scales, red chest veins, white fur collar and hip band) and the red shoulder gem. Load after rf_lib.js and rf_specs_dragonoid.js (the horn shapes).
// Style guide: 4-shade ramps lit from the top left; real colours where a piece is several colours (painted), a grey ramp and a tint where one colour.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const B = (n, o, cubes, kids, r) => ({ n, o, cubes: cubes || [], kids: kids || [], r });
  const C = (x, y, z, w, h, d, mat, extra) => Object.assign({ f: [x, y, z], s: [w, h, d], mat }, extra || {});
  const rgb = (c) => [c >> 16, (c >> 8) & 255, c & 255];
  const lit = (x, y, w, h) => (x + y) / Math.max(1, w + h - 2);
  const rim = (x, y, w, h) => (x === w - 1 && w > 2) || (y === h - 1 && h > 2);
  // the side of a face away from the light: one shade darker
  const SIDE = { top: 0, front: 0, right: 1, left: 1, back: 1, bottom: 2 };
  const shadeOf = (x, y, w, h, face) => Math.min(3, (rim(x, y, w, h) ? 3 : lit(x, y, w, h) < 0.25 ? 0 : lit(x, y, w, h) < 0.6 ? 1 : 2) + (SIDE[face] || 0) * (rim(x, y, w, h) ? 0 : 1));
  const ramp = (r) => (x, y, w, h, rr, face) => [0, 255, rgb(r[shadeOf(x, y, w, h, face)])];

  const R = {
    black: [0x48404f, 0x2b2532, 0x1a161f, 0x0d0b11],
    tan: [0xf2dca2, 0xd8b673, 0xb38c4c, 0x7e6032],
    belly: [0xf05a50, 0xcf302d, 0xa31f22, 0x6f1215],
    fur: [0xffffff, 0xeef0f5, 0xcfd4de, 0xa6adbb],
    red: [0xff6b6b, 0xdc2a32, 0xa6141d, 0x6c0b12],
    pink: [0xffd2e4, 0xf7a8c8, 0xe07fa8, 0xb4577e],
    white: [0xffffff, 0xf2eef4, 0xd8d0dc, 0xb0a6b6],
    gold: [0xffe28a, 0xe0b24a, 0xb0822c, 0x7a5416],
    gem: [0xff9a9a, 0xe8323c, 0xb0141e, 0x6e0810],
    nightspar: [0x3c3c46, 0x26262e, 0x17171d, 0x0b0b0f]
  };
  for (const k of ['red', 'pink', 'white', 'gold', 'gem', 'nightspar', 'fur']) RF.materials['mr_' + k] = ramp(R[k]);

  // black hide scales: a 3x2 scale grid with a pale top edge on each scale
  const scales = (x, y, w, h, r, face) => {
    const cx = (x + (Math.floor(y / 2) % 2) * 1) % 3, cy = y % 2;
    let i = shadeOf(x, y, w, h, face);
    if (cy === 0 && cx === 0) i = Math.max(0, i - 1);
    else if (cy === 1 && cx === 2) i = Math.min(3, i + 1);
    return [0, 255, rgb(R.black[i])];
  };
  RF.materials.mr_black = scales;
  // gold-tan segmented scales: horizontal plates two pixels high, the lower row of each darker
  const segments = (x, y, w, h, r, face) => [0, 255, rgb(R.tan[Math.min(3, (y % 2) + (x === 0 ? 0 : 1) + (rim(x, y, w, h) ? 1 : 0))])];
  // red overlapping belly scales: scales two pixels wide in rows, each row shifted by one, a lit top edge and a dark lower one
  const belly = (x, y, w, h) => {
    const u = (x + ((y >> 1) % 2)) % 2;
    return [0, 255, rgb(R.belly[y % 2 === 0 ? (u === 0 ? 1 : 2) : (u === 0 ? 2 : 3)])];
  };
  // thin red veins on the chest: two lines from under the collar curving out and back in, like ribs (rows 2 to 5 of the front, x from the left)
  const VEINS = new Set(['3,2', '2,3', '2,4', '1,5', '4,2', '5,3', '5,4', '6,5', '1,6', '6,6']);
  // the dragon hide on one part. part: body, arm_r, arm_l, leg_r, leg_l; fur: the collar and the hip band on the body
  // plain: black scales all over, no belly, veins or gold-tan
  const hide = (part, fur, plain) => (x, y, w, h, r, face) => {
    if (plain) return scales(x, y, w, h, r, face);
    if (part === 'body') {
      if (fur && (y <= 1 || y >= h - 2) && face !== 'top' && face !== 'bottom') return [0, 255, rgb(R.fur[y <= 1 ? (x + y) % 2 : 1 + ((x + y) % 2)])];
      if (face === 'front' && y >= 7 && y <= 9) return belly(x, y, w, h);
      if (face === 'front' && VEINS.has(x + ',' + y)) return [0, 255, rgb(R.red[1])];
      return scales(x, y, w, h, r, face);
    }
    // the inner faces of the arms and the upper inner thighs are gold-tan; the right part's inner face is 'left', the left part's 'right'
    const inner = part.endsWith('_r') ? 'left' : 'right';
    if (face === inner && (part.startsWith('arm') || y < h / 2)) return segments(x, y, w, h, r, face);
    return scales(x, y, w, h, r, face);
  };
  const hideSpec = (name, fur, plain) => {
    const m = (part) => { const id = 'mh_' + name + '_' + part; RF.materials[id] = hide(part, fur, plain); return id; };
    const body = [C(-4, 12, -2, 8, 12, 4, m('body'), { inf: 0.32 })];
    if (fur) body.push(C(-4, 22, -2, 8, 2, 4, 'mr_fur', { inf: 0.62 }), C(-4, 12, -2, 8, 2, 4, 'mr_fur', { inf: 0.58 }));
    RF.specs[name] = { name, kind: 'piece', tex: [64, 64], tint: '#ffffff', mounts: {
      body: [B('body_' + name, [0, 24, 0], body)],
      right_arm: [B('arm_r_' + name, [-5, 22, 0], [C(-8, 12, -2, 4, 12, 4, m('arm_r'), { inf: 0.3 })])],
      left_arm: [B('arm_l_' + name, [5, 22, 0], [C(4, 12, -2, 4, 12, 4, m('arm_l'), { inf: 0.3 })])],
      right_leg: [B('leg_r_' + name, [-1.9, 12, 0], [C(-3.9, 0, -2, 4, 12, 4, m('leg_r'), { inf: 0.3 })])],
      left_leg: [B('leg_l_' + name, [1.9, 12, 0], [C(-0.1, 0, -2, 4, 12, 4, m('leg_l'), { inf: 0.3 })])]
    } };
  };
  hideSpec('milim_hide', true);
  hideSpec('milim_hide_bare', false);
  hideSpec('milim_hide_dark', true, true);

  // the horn of the colour art: the faceted shape of milim_horn_facet, iridescent pale white (soft pink, blue and mint lights over a pearl ramp); only the faces away
  // from the light reach the third shade, so it stays white
  const pearl = [[0xffffff, 0xf7f4fd, 0xe6e0f2, 0xc4bcd8], [0xfff7fc, 0xfbe6f2, 0xeccfe2, 0xcaa8c6], [0xf6fcff, 0xe4f3fc, 0xcde2f2, 0xa6bfd8], [0xf7fffa, 0xe6f8ee, 0xcfe9dc, 0xa8c8b8]];
  RF.materials.mr_pearl = (x, y, w, h, r, face) => [0, 255, rgb(pearl[(x + 2 * y) % 4 === 0 ? 0 : 1 + ((y + (x >> 1)) % 3)][face === 'bottom' ? 2 : y * 2 >= h ? 1 : 0])];
  const facet = RF.specs.milim_horn_facet;
  RF.specs.milim_horn_pale = { name: 'milim_horn_pale', kind: 'piece', tex: [32, 32], tint: '#ffffff',
    mounts: { head: facet.mounts.head.map((b) => ({ ...b, cubes: b.cubes.map((c) => ({ f: c.f, s: c.s, mat: 'mr_pearl' })) })) } };

  // the wings of the colour art: the same bat wing, black spars and a blue-grey membrane
  RF.specs.milim_wing_dusk = { name: 'milim_wing_dusk', kind: 'piece', tex: [128, 128], tint: '#ffffff',
    mounts: { body: RF.batWing({ id: 'mw_dusk', ramp: [0xc3cedc, 0x9cabbf, 0x76869f, 0x515f78], arm: 'mr_nightspar', rib: 'mr_nightspar', k: 1, turn: 24 }) } };

  // the tail from the lower back: black scales at the base, then pink and white bands, a red pointed tip. A chain of bones, each tilted from its parent, so the tail
  // curves; segs: [width, length, material]
  const chain = (name, segs, root, bend, y0, z0) => {
    let z = z0;
    const bones = segs.map(([w, len, mat], i) => {
      const b = B(name + '_' + i, [0, y0, z], [C(-w / 2, y0 - w / 2, z, w, w, len, mat)], [], [i === 0 ? root : bend, 0, 0]);
      z += len;
      return b;
    });
    for (let i = bones.length - 2; i >= 0; i--) bones[i].kids = [bones[i + 1]];
    return bones[0];
  };
  const band = (n) => Array.from({ length: n }, (_, i) => [2, 2, i % 2 ? 'mr_white' : 'mr_pink']);
  const tip = [[2, 1, 'mr_red'], [1, 2, 'mr_red']];
  const base = [[3, 3, 'mr_black'], [3, 2, 'mr_black'], [2, 2, 'mr_black']];
  const tails = {
    milim_tail: { segs: [...base, ...band(6), ...tip], root: 38, bend: -7 },
    milim_tail_curl: { segs: [...base, ...band(6), ...tip], root: 30, bend: -17 },
    milim_tail_short: { segs: [...base.slice(0, 2), ...band(3), ...tip], root: 12, bend: -6 }
  };
  for (const [name, t] of Object.entries(tails)) {
    RF.specs[name] = { name, kind: 'piece', tex: [64, 64], tint: '#ffffff', mounts: { body: [chain('tail', t.segs, t.root, t.bend, 13.5, 1.6)] } };
  }

  // long red claws, a grey ramp with the red as the tint (the colour row then recolours them): three on the front edge of each hand, a thumb and a little finger at the
  // sides, three at the toes of each foot. len: hand claw length, hook: the last pixel bent forward
  const greyClaw = [0xf6f6f6, 0xd2d2d2, 0xa2a2a2, 0x6c6c6c];
  // root light, tip darkest, the sides away from the light a shade darker
  RF.materials.mr_claw = (x, y, w, h, r, face) => [0, 255, rgb(greyClaw[Math.min(3, (y === h - 1 && h > 1 ? 3 : y === 0 ? 0 : 1) + (SIDE[face] || 0))])];
  const claws = (name, len, hook) => {
    const hand = (s) => {
      const x0 = s < 0 ? -8 : 4;
      const out = [];
      for (const [dx, dz] of [[0.3, -2.2], [1.5, -2.2], [2.7, -2.2], [s < 0 ? 3.2 : -0.2, -1.2], [s < 0 ? -0.2 : 3.2, -0.6]]) {
        out.push(C(x0 + dx, 12 - len, dz, 1, len, 1, 'mr_claw'));
        if (hook) out.push(C(x0 + dx, 12 - len - 1, dz - 1, 1, 1, 1, 'mr_claw'));
      }
      return B(s < 0 ? 'claws_r' : 'claws_l', [5 * s, 22, 0], out);
    };
    const foot = (s) => {
      const x0 = s < 0 ? -3.9 : -0.1;
      const flen = Math.max(2, len - 2);
      const out = [0.3, 1.5, 2.7].map((dx) => C(x0 + dx, 0, -2 - flen, 1, 1, flen, 'mr_claw'));
      if (hook) [0.3, 1.5, 2.7].forEach((dx) => out.push(C(x0 + dx, 0, -3 - flen, 1, 1, 1, 'mr_claw')));
      return B(s < 0 ? 'toe_claws_r' : 'toe_claws_l', [1.9 * s, 12, 0], out);
    };
    RF.specs[name] = { name, kind: 'piece', tex: [64, 64], tint: '#d8262e', mounts: { right_arm: [hand(-1)], left_arm: [hand(1)], right_leg: [foot(-1)], left_leg: [foot(1)] } };
  };
  claws('milim_claws', 4, false);
  claws('milim_claws_hooked', 3, true);
  claws('milim_claws_short', 2, false);

  // the red round gem on the shoulder, in a thin gold setting on the outside of the upper arm, standing out of the dragon hide (0.3 over the arm)
  const gem = (s, size) => {
    const x = s < 0 ? -8 : 8;
    const out = [C(s < 0 ? x - 0.9 : x - 0.1, 20.5 - size / 2, -0.5 - size / 2, 1, size + 1, size + 1, 'mr_gold')];
    out.push(C(s < 0 ? x - 1.6 : x + 0.6, 21 - size / 2, -size / 2, 1, size, size, 'mr_gem'));
    return B(s < 0 ? 'gem_r' : 'gem_l', [5 * s, 22, 0], out);
  };
  RF.specs.milim_gem = { name: 'milim_gem', kind: 'piece', tex: [32, 32], tint: '#ffffff', mounts: { right_arm: [gem(-1, 2)] } };
  RF.specs.milim_gem_large = { name: 'milim_gem_large', kind: 'piece', tex: [32, 32], tint: '#ffffff', mounts: { right_arm: [gem(-1, 3)] } };
  RF.specs.milim_gem_pair = { name: 'milim_gem_pair', kind: 'piece', tex: [32, 32], tint: '#ffffff', mounts: { right_arm: [gem(-1, 2)], left_arm: [gem(1, 2)] } };
})();
