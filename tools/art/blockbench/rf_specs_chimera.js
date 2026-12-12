// The chimera: a lion's body and head in a red-brown mane, a white goat's head growing from its back, a pair of leathery bat wings, a green snake for a tail with a snake's
// head at the end. Load after rf_lib.js and rf_specs_h_common.js. Bones move by name (BoneMotion): head follows the view, strike lunges the neck, jaw opens on the attack,
// leg_fl/fr/bl/br walk, wing_l/_r flap, tail* sway, stalk* (the mane) ripples.
(function () {
  const RF = window.RF;
  const { paint, pat, B, C, sides, side, shift, tuft } = RF.H;
  paint('chfur', [0xf2d68e, 0xd6a95e, 0xa8753a, 0x744a25], pat.fur);
  paint('chbelly', [0xfcecbd, 0xeacd90, 0xc59d5e, 0x8c643a], pat.fur);
  paint('chmane', [0xe09450, 0xb7622f, 0x84411f, 0x532713], pat.fur);
  paint('chmane2', [0xc77a42, 0x9a4f27, 0x6e341a, 0x44200f], pat.fur);
  paint('chmane3', [0xa9633a, 0x7e3f20, 0x572a15, 0x37190c], pat.fur);
  paint('chgoat', [0xffffff, 0xf0ebdc, 0xcfc6b0, 0x948b78], pat.fur);
  paint('chsnake', [0xa8dc74, 0x78b04c, 0x507f33, 0x305022], pat.scale);
  paint('chsnakebelly', [0xe8e6a0, 0xcbc678, 0x9c9754, 0x6c6838], pat.scale);
  paint('chhorn', [0xfaf3de, 0xe2d4b0, 0xaf9d76, 0x706249], (x, y) => (y % 3 === 2 ? 0.6 : 0));
  paint('chclaw', [0xfaf3de, 0xe2d4b0, 0xaf9d76, 0x706249]);
  paint('chdark', [0x6c5c64, 0x483c45, 0x2e2531, 0x1b151f]);
  paint('cheye', [0xfff2b8, 0xffc23a, 0xd27a12, 0x6a3a08]);
  paint('chtongue', [0xff7a7a, 0xe0484e, 0xb02a36, 0x701a24]);
  paint('chbone', [0xb48a74, 0x8c6454, 0x65443a, 0x3e2923], pat.fur);
  RF.materials.cheyeband = (x, y, w, h, r, face) => { const c = face === 'front' && x === 1 ? 0x2e2531 : face === 'front' ? 0xffc23a : 0xd27a12; return [0, 255, [c >> 16, (c >> 8) & 255, c & 255]]; };
  const ramp = [0xf0cfae, 0xd6a584, 0xa97560, 0x6e4540];
  const wingBones = RF.batWing({ id: 'chwing', ramp, arm: 'chbone', rib: 'chbone', k: 0.8, turn: 12, y0: 18 }).map((b) => ({ ...shift(b, 0, 0, -8), r: [0, b.r[1], b.n === 'wing_l' ? -14 : 14] }));

  // the lion's mane: rows of tufts from a dark root to a lighter tip, cheeks, nape, shoulders and withers
  const cheek = sides((s, c) => [[4.4, 22.5], [4.6, 20.5], [4.2, 18.5]].flatMap(([x, y]) => tuft(s * x, y, -12.5, s * 0.5, 'chmane2', 'chmane', 'chmane')));
  const nape = [-3.4, 0, 3.4].flatMap((x) => tuft(x, 25, -10, Math.sign(x) * 0.4, 'chmane2', 'chmane', 'chmane'));
  const neckRow = [-4.2, 0, 4.2].flatMap((x) => tuft(x, 23, -6.5, Math.sign(x) * 0.5, 'chmane3', 'chmane2', 'chmane'));
  const withers = [-4.4, 4.4].flatMap((x) => tuft(x, 19.5, -2.5, Math.sign(x) * 0.5, 'chmane3', 'chmane3', 'chmane2'));
  const bib = [-2.6, 0, 2.6].flatMap((x) => [C(x - 1.5, 11.4, -10.6, 3, 3, 2, 'chmane2'), C(x - 1, 9.2, -10.2, 2, 3, 2, 'chmane'), C(x - 0.5, 7.8, -9.8, 1, 2, 2, 'chmane')]);

  const frontLeg = (s) => {
    const x = s * 4.2;
    const id = 'leg_f' + side(s);
    return B(id, [x, 16, -6], [C(x - 2.5, 8, -8.5, 5, 8, 5, 'chfur'), C(x - 2.5, 13, -8.7, 5, 3, 5, 'chmane2')], [
      B(id + '_low', [x, 8, -6], [C(x - 2, 2, -8, 4, 6, 4, 'chfur'), C(x - 2.5, 0, -11, 5, 2, 6, 'chfur'), ...[-1.5, 0, 1.5].map((dx) => C(x + dx - 0.5, 0, -12.5, 1, 1, 2, 'chclaw'))])]);
  };
  const hindLeg = (s) => {
    const x = s * 4.6;
    const id = 'leg_b' + side(s);
    return B(id, [x, 15, 8], [C(x - 2.5, 8, 5.5, 5, 8, 6, 'chfur'), C(x - 3, 11, 6, 6, 5, 5, 'chfur')], [
      B(id + '_low', [x, 7, 9], [C(x - 1.5, 2, 9, 3, 6, 3, 'chfur'), C(x - 2.5, 0, 6.5, 5, 2, 6, 'chfur'), ...[-1.5, 0, 1.5].map((dx) => C(x + dx - 0.5, 0, 5, 1, 1, 2, 'chclaw'))], [], [-16, 0, 0])], [10, 0, 0]);
  };

  // the snake's tail: seven round segments, tapering, each leaning a little more; the green back over a pale belly, and at the end a snake's head
  const tailSegs = [[3, 3, 4], [3, 3, 4], [3, 3, 4], [2, 3, 4], [2, 2, 4], [2, 2, 4], [1, 2, 4]];
  const snakeTail = (() => {
    let z = 11;
    const bones = tailSegs.map(([w, h, d], i) => {
      const o = [0, 13 + i * 0.3, z];
      const cubes = [C(-w / 2, 13 + i * 0.3 - h / 2, z, w, h, d, 'chsnake'), C(-w / 2 + 0.5, 13 + i * 0.3 - h / 2 - 0.5, z, Math.max(1, w - 1), 1, d, 'chsnakebelly')];
      z += d;
      return { o, cubes };
    });
    const head = B('tail_head', [0, 15, z], [
      C(-2, 14, z, 4, 3, 5, 'chsnake'), C(-1.5, 13.5, z + 5, 3, 2, 2, 'chsnake'), C(-1.5, 13, z + 1, 3, 1, 4, 'chsnakebelly'),
      ...sides((s, c) => [c(1.2, 15.6, z + 2.4, 1, 1, 1, 'cheye'), c(0.8, 13, z + 6, 1, 2, 1, 'chclaw')]), C(-0.5, 13.6, z + 7, 1, 1, 2, 'chtongue'), C(-1.5, 13.6, z + 8.5, 1, 1, 1, 'chtongue'), C(0.5, 13.6, z + 8.5, 1, 1, 1, 'chtongue'),
    ], [], [-14, 0, 0]);
    let node = head;
    for (let i = bones.length - 1; i >= 0; i--) node = B('tail' + (i + 1), bones[i].o, bones[i].cubes, [node], [i === 0 ? -20 : 12, 0, 0]);
    return node;
  })();

  // the goat's head: on a neck that rises from the left of the withers and curls forward, with two ridged horns sweeping back, a beard and a flat amber-eyed face
  const goat = B('head_goat', [3.5, 18, -4], [C(2, 18, -5, 3, 4, 3, 'chgoat'), C(2.5, 21, -6, 3, 4, 3, 'chgoat')], [
    B('goat_head', [4, 25, -7], [
      C(2, 24, -11, 5, 5, 6, 'chgoat'), C(2.5, 23, -14, 4, 3, 3, 'chgoat'), C(3, 23.5, -14.6, 3, 1, 1, 'chdark'), C(3.5, 20, -13, 2, 3, 1, 'chgoat'), C(3.5, 18.5, -12.5, 1, 2, 1, 'chgoat'),
      C(2.5, 26.5, -11.6, 1, 1, 1, 'cheye'), C(5.5, 26.5, -11.6, 1, 1, 1, 'cheye'),
      C(1, 27, -8, 2, 1, 2, 'chgoat'), C(6.5, 27, -8, 2, 1, 2, 'chgoat'),
      C(2.5, 29, -8, 1, 2, 2, 'chhorn'), C(2.5, 30.5, -6.5, 1, 2, 2, 'chhorn'), C(2.5, 31.5, -4.5, 1, 1, 2, 'chhorn'), C(2.5, 31, -2.5, 1, 1, 1, 'chhorn'),
      C(5.5, 29, -8, 1, 2, 2, 'chhorn'), C(5.5, 30.5, -6.5, 1, 2, 2, 'chhorn'), C(5.5, 31.5, -4.5, 1, 1, 2, 'chhorn'), C(5.5, 31, -2.5, 1, 1, 1, 'chhorn'),
    ])], [-8, 0, 0]);

  // the lion's head on a short neck: broad skull, a muzzle with a dark nose, amber eyes, small round ears, a jaw that drops with fangs, and the held item in the mouth
  const head = B('head', [0, 19, -13], [
    C(-4, 17, -18, 8, 7, 7, 'chfur'), C(-3.5, 22.5, -19, 7, 1, 2, 'chfur'),
    C(-1.5, 18, -22, 3, 3, 4, 'chfur'), C(-2.5, 16, -22, 5, 2, 4, 'chbelly'), C(-1, 19.2, -22.6, 2, 1, 1, 'chdark'),
    ...sides((s, c) => [c(1.3, 20.4, -18.5, 3, 1, 1, 'cheyeband'), c(1.2, 21.6, -18.4, 3, 1, 1, 'chmane2'), c(3.2, 24, -15, 2, 2, 2, 'chfur'), c(3.7, 24.2, -14.6, 1, 1, 1, 'chbelly'),
      c(1.6, 15.5, -21.5, 1, 2, 1, 'chclaw')]),
    ...cheek,
  ], [
    B('jaw', [0, 17, -17], [C(-2, 15, -22, 4, 2, 5, 'chbelly'), C(-1.5, 14.6, -21.6, 3, 1, 3, 'chtongue'), ...sides((s, c) => [c(1.2, 17, -21.6, 1, 2, 1, 'chclaw')])]),
    B('held', [0, 17, -20.5], [], [], [0, 70, 0]),
  ]);  const neck = B('neck', [0, 17, -9], [C(-3.5, 14.5, -14.5, 7, 7, 6, 'chfur'), ...nape, ...neckRow], [head]);

  RF.specs = RF.specs || {};
  RF.specs.chimera = {
    name: 'chimera', kind: 'model', tex: [256, 256], tint: '#ffffff',
    mounts: {
      root: [
        B('body', [0, 14, 0], [
          C(-5, 10, -9, 10, 8, 9, 'chfur'), C(-4, 10, -1, 8, 7, 7, 'chfur'), C(-5, 10, 5, 10, 8, 6, 'chfur'),
          C(-3, 9, -8, 6, 1, 16, 'chbelly'), C(-2, 9, 8, 4, 1, 3, 'chbelly'),
          ...[-6, -3, 0, 3, 6, 9].map((z) => C(-1, 18, z, 2, 2, 2, 'chmane3')),
          ...withers, ...bib,
        ]),
        B('strike', [0, 15, -7], [], [neck, goat]),
        frontLeg(-1), frontLeg(1), hindLeg(-1), hindLeg(1),
        ...wingBones, snakeTail,
      ],
    },
  };
})();
