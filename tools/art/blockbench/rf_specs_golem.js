// The golem (and the colossus, which is the same body drawn larger by its race's scale): a heavy stone giant on two legs, built of slabs and boulders with moss in the seams,
// a glowing rune core in the chest, a small brow-heavy head with two cold eyes, shoulders like boulders and fists like millstones. Bones move by name (BoneMotion): head
// follows the view, leg_fl/fr walk, arm_l/arm_r swing against them and slam on the attack (with arm_l_low/arm_r_low forearms), the item rides the right fist (held).
(function () {
  const RF = window.RF;
  const { paint, pat, B, C, sides, side } = RF.H;
  paint('gostone', [0xdad8d0, 0xb4b2a8, 0x88867e, 0x595850], pat.stone);
  paint('gostone2', [0xc6c4bc, 0x9e9c94, 0x75736c, 0x4a4944], pat.stone);
  paint('gomoss', [0xb8e07c, 0x88b852, 0x5c8a38, 0x375c24], pat.fur);
  paint('gocrack', [0x6a6860, 0x46453f, 0x2e2d29, 0x1a1a18]);
  paint('gocore', [0xffffff, 0xcff8ff, 0x62d4f6, 0x2088c4]);
  paint('gometal', [0xeaecee, 0xbcc0c8, 0x8c929c, 0x5c626e], pat.metal);

  const leg = (s) => {
    const x = s * 5;
    const id = 'leg_f' + side(s);
    const mx = (a, w) => (s > 0 ? a : -a - w);
    return B(id, [x, 15, 0], [
      C(x - 3.5, 8, -3.5, 7, 8, 7, 'gostone'), C(x - 4, 12, -4, 8, 3, 8, 'gostone2'), C(mx(8.2, 1), 9, -2, 1, 4, 4, 'gomoss'),
    ], [
      B(id + '_low', [x, 8, 0], [
        C(x - 3, 2, -3, 6, 6, 6, 'gostone'), C(x - 3.5, 1, -3.5, 7, 2, 7, 'gostone2'),
        C(x - 4, 0, -7, 8, 2, 11, 'gostone2'), ...[-2.6, 0, 2.6].map((dx) => C(x + dx - 1, 1.6, -8, 2, 2, 2, 'gostone')),
      ])]);
  };
  // an arm: a boulder of a shoulder with moss on it, the upper arm, an elbow block, a heavy forearm and a fist with three knuckles; the right fist carries the held item
  const arm = (s) => {
    const x = s * 11;
    const id = 'arm_' + side(s);
    const mx = (a, w) => (s > 0 ? a : -a - w);
    return B(id, [x, 28, 0], [
      C(mx(8.5, 7), 27, -6, 7, 5, 13, 'gostone2'), C(mx(9, 5), 31, -3.5, 5, 1, 7, 'gomoss'),
      C(mx(9.5, 5), 19, -4, 5, 8, 9, 'gostone'), C(mx(9, 6), 18, -4.5, 6, 3, 10, 'gostone2'),
    ], [
      B(id + '_low', [x, 19, 0], [
        C(mx(8.5, 6), 10, -5, 6, 8, 10, 'gostone'), C(mx(8, 7), 5, -6, 7, 5, 11, 'gostone2'),
        ...[0, 1, 2].map((i) => C(mx(8.4 + i * 2.2, 2), 5, -7.5, 2, 3, 2, 'gostone')), C(mx(9, 2), 9, -5.6, 2, 3, 1, 'gomoss'),
      ], s < 0 ? [B('held', [x - 0.5, 8, -7], [], [], [0, 70, 0])] : [])]);
  };  const head = B('head', [0, 30, 0], [
    C(-3.5, 30, -4, 7, 6, 7, 'gostone2'), C(-4, 34, -4.8, 8, 2, 2, 'gostone'), C(-2.5, 29, -4.6, 5, 2, 2, 'gostone'),
    ...sides((s, c) => [c(1.5, 32, -4.6, 2, 1, 1, 'gocore'), c(4, 33, -1, 1, 3, 2, 'gostone'), c(3.6, 36, 0, 1, 2, 1, 'gostone2')]),
    C(-0.5, 31, -5, 1, 2, 1, 'gocrack'), C(-2, 36, -2, 4, 1, 4, 'gomoss'), C(-1, 37, -1, 2, 1, 2, 'gomoss'),
  ]);

  // what only a colossus wears (looks.json hides the bone `crown` on the plain golems): a belt of metal with rune studs round the hips and a ridge of crystals up the back
  const crown = B('crown', [0, 20, 0], [
    C(-7.5, 15, -4.5, 15, 2, 11, 'gometal'), C(-8, 15.5, -4.8, 16, 1, 12, 'gostone2'),
    C(-1, 15.5, -5.3, 2, 1, 1, 'gocore'), C(-6.5, 15.5, -5, 2, 1, 1, 'gocore'), C(4.5, 15.5, -5, 2, 1, 1, 'gocore'), C(-8.3, 15.5, -1, 1, 1, 2, 'gocore'), C(7.3, 15.5, -1, 1, 1, 2, 'gocore'),
    C(-2, 26, 9.5, 4, 2, 3, 'gometal'), C(-1, 28, 10, 2, 7, 2, 'gocore'), C(-1.5, 28, 10.4, 1, 4, 1, 'gometal'),
    C(-6, 25, 9, 3, 2, 3, 'gometal'), C(-5.5, 27, 9.4, 2, 5, 2, 'gocore'), C(3, 25, 9, 3, 2, 3, 'gometal'), C(3.5, 27, 9.4, 2, 5, 2, 'gocore'),
    C(-1.5, 21, 8, 3, 2, 2, 'gometal'), C(-1, 23, 8.3, 2, 3, 2, 'gocore'),
  ]);

  RF.specs = RF.specs || {};
  RF.specs.golem = {
    name: 'golem', kind: 'model', tex: [256, 256], tint: '#ffffff',
    mounts: {
      root: [
        B('body', [0, 20, 0], [
          C(-6, 14, -3.5, 12, 3, 9, 'gostone2'), C(-3, 10, -4, 6, 5, 1, 'gometal'),
          C(-8, 17, -5, 16, 10, 12, 'gostone'), C(-9, 24, -5.5, 18, 6, 14, 'gostone'), C(-6, 26, 3, 12, 5, 7, 'gostone2'),
          C(-5, 17.5, -5.4, 10, 3, 1, 'gostone2'),
          C(-3.5, 19.5, -5.7, 7, 8, 1, 'gometal'), C(-2.5, 20.5, -6, 5, 6, 1, 'gocore'), C(-0.5, 27.5, -5.7, 1, 3, 1, 'gocore'), C(-4.5, 22.5, -5.7, 1, 3, 1, 'gocore'), C(3.5, 22.5, -5.7, 1, 3, 1, 'gocore'),
          C(-8.5, 28.5, -3, 3, 1, 5, 'gomoss'), C(6, 18, -5.6, 1, 6, 1, 'gomoss'), C(-7, 19, -5.6, 1, 4, 1, 'gomoss'), C(4, 12.4, -4.3, 3, 1, 1, 'gomoss'),
          C(-7, 21, 7, 3, 3, 1, 'gocrack'), C(2, 23, 7, 4, 2, 1, 'gocrack'),
        ]),
        crown, head, leg(-1), leg(1), arm(-1), arm(1),
      ],
    },
    held: { x: 0, y: 1.4, z: 1.1, rot: 0 },
  };
})();
