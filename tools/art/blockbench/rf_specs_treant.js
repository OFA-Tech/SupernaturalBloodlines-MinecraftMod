// The treant: a walking tree. A barrel trunk of ridged bark with knots and moss, two root-legs that splay into toes, two branch arms ending in twig fingers and leaf tufts,
// a face grown into the top of the trunk with amber eyes under a heavy brow and a beard of moss, and a canopy of leaf clusters that sway. Bones move by name (BoneMotion):
// head follows the view, leg_fl/fr walk, arm_l/arm_r swing and strike (arm_*_low forearms), stalk_* ripple in the wind, the item rides the right hand (held).
(function () {
  const RF = window.RF;
  const { paint, pat, B, C, sides, side } = RF.H;
  paint('trbark', [0xc09a6c, 0x94704a, 0x684a2e, 0x42301c], pat.bark);
  paint('trbark2', [0xa68058, 0x7c5a3a, 0x573c24, 0x362715], pat.bark);
  paint('trroot', [0x8e6c48, 0x684a30, 0x482f1c, 0x2c1c10], pat.bark);
  paint('trmoss', [0xb8e07c, 0x88b852, 0x5c8a38, 0x375c24], pat.fur);
  paint('trleaf', [0xd4f08c, 0x98d052, 0x62a232, 0x38701e], pat.feather);
  paint('trleaf2', [0xb8e070, 0x84bc44, 0x569028, 0x2f5c1a], pat.feather);
  paint('trblossom', [0xffe8f0, 0xffb8d0, 0xe0709a, 0xa03a68]);
  paint('treye', [0xfff6b0, 0xffc040, 0xe07818, 0x8a3a08]);
  paint('trdark', [0x5a4632, 0x3e2f20, 0x281d13, 0x16100a]);

  const leg = (s) => {
    const x = s * 5;
    const id = 'leg_f' + side(s);
    const mx = (a, w) => (s > 0 ? a : -a - w);
    return B(id, [x, 13, 0], [C(x - 3.5, 6, -3.5, 7, 7, 7, 'trbark2'), C(x - 4, 10, -4, 8, 3, 8, 'trroot')], [
      B(id + '_low', [x, 6, 0], [
        C(x - 3, 2, -3, 6, 4, 6, 'trroot'), C(x - 4, 0, -4, 8, 2, 8, 'trroot'),
        ...[-2.8, 0, 2.8].map((dx) => C(x + dx - 1, 0, -8, 2, 2, 5, 'trroot')), C(x - 1, 0, 3, 2, 2, 3, 'trroot'), C(mx(4.4, 2), 4, -1.5, 2, 3, 3, 'trmoss'),
      ])]);
  };
  const arm = (s) => {
    const x = s * 10;
    const id = 'arm_' + side(s);
    const mx = (a, w) => (s > 0 ? a : -a - w);
    return B(id, [x, 28, 0], [
      C(mx(8, 5), 25, -3, 5, 5, 6, 'trbark2'), C(mx(8.5, 3), 29, -2, 3, 2, 4, 'trmoss'),
      C(mx(8.5, 4), 19, -2.5, 4, 7, 5, 'trbark'), C(mx(8, 5), 25.5, -3.5, 5, 1, 7, 'trdark'),
    ], [
      B(id + '_low', [x, 19, 0], [
        C(mx(8.2, 4), 11, -3, 4, 8, 6, 'trbark'), C(mx(7.8, 5), 8, -3.5, 5, 3, 7, 'trbark2'),
        ...[0, 1, 2].map((i) => C(mx(7.8 + i * 1.7, 1), 3, -3 + i * 2, 1, 5, 1, 'trbark')), ...[0, 1, 2].map((i) => C(mx(7.8 + i * 1.7, 1), 2, -3 + i * 2, 1, 1, 1, 'trleaf')),
        C(mx(8, 5), 11.5, -3.5, 5, 2, 7, 'trleaf'),
      ], s < 0 ? [B('held', [x - 0.5, 5, -3], [], [], [0, 70, 0])] : [])]);
  };
  const head = B('head', [0, 29, 0], [
    C(-4.5, 29, -5, 9, 7, 8, 'trbark'), C(-5, 33, -5.6, 10, 2, 2, 'trbark2'), C(-1, 30.5, -5.8, 2, 3, 1, 'trbark2'), C(-2.5, 28, -5.4, 5, 2, 2, 'trmoss'),
    ...sides((s, c) => [c(1.6, 31.6, -5.2, 2, 1, 1, 'treye'), c(1.2, 32.8, -5.4, 3, 1, 1, 'trdark'), c(5, 30, -3, 2, 3, 4, 'trbark2'), c(5.4, 33, -1, 1, 2, 2, 'trbark')]),
    C(-1.5, 26, -5.6, 3, 2, 1, 'trmoss'), C(-0.5, 24, -5.7, 1, 2, 1, 'trmoss'),
    // antler branches rising over the brow
    ...sides((s, c) => [c(2, 36, -2, 1, 4, 1, 'trbark'), c(3, 39, -2, 1, 3, 1, 'trbark'), c(1.4, 38, -3, 1, 2, 1, 'trbark'), c(4, 41, -2, 1, 2, 1, 'trbark2')]),
  ]);
  // the canopy: clusters of leaves on thin branches, each swaying on its own
  const clump = (i, x, y, z, big) => B('stalk_leaf' + (i + 1), [x, y - 2, z], [
    C(x - 3, y, z - 3, big ? 7 : 5, 3, big ? 7 : 5, i % 2 ? 'trleaf' : 'trleaf2'), C(x - 2, y + 3, z - 2, big ? 5 : 4, 2, big ? 5 : 4, 'trleaf'), C(x - 1, y - 2, z - 1, 2, 3, 2, 'trbark2'),
    C(x + 2, y + 1.5, z - 1, 1, 1, 1, 'trblossom'),
  ]);
  const canopy = [[0, 0, 39, 0, true], [1, -6, 36, -2, false], [2, 6, 36, -2, false], [3, -3, 38, 4, false], [4, 3, 38, 4, false], [5, 0, 42, -3, false]].map(([i, x, y, z, big]) => clump(i, x, y, z, big));

  RF.specs = RF.specs || {};
  RF.specs.treant = {
    name: 'treant', kind: 'model', tex: [256, 256], tint: '#ffffff',
    mounts: {
      root: [
        B('trunk', [0, 20, 0], [
          C(-8, 12, -6, 16, 2, 12, 'trroot'),
          C(-7, 13, -5, 14, 8, 10, 'trbark'), C(-8, 21, -5.5, 16, 9, 11, 'trbark'), C(-7.5, 30, -5, 15, 1, 10, 'trbark2'),
          C(-3, 22, -5.8, 3, 3, 1, 'trdark'), C(2.5, 17, -5.4, 2, 2, 1, 'trdark'), C(-6, 26, -6, 2, 1, 1, 'trmoss'),
          C(-8.5, 27, -3, 3, 1, 6, 'trmoss'), C(5, 27, -3, 3, 1, 6, 'trmoss'), C(-2, 29.5, 1, 4, 1, 4, 'trmoss'),
          ...[-5, -1, 3].map((x) => C(x - 0.5, 14, 5.2, 2, 11, 1, 'trbark2')), C(-4, 20, 5.3, 8, 1, 1, 'trdark'),
          // roots flaring at the base and a hollow in the belly
          ...[-7, 5].map((x) => C(x, 11.5, -7, 3, 1, 3, 'trroot')), ...[-7, 5].map((x) => C(x, 11.5, 4, 3, 1, 3, 'trroot')),
        ]),
        head, ...canopy, leg(-1), leg(1), arm(-1), arm(1),
      ],
    },
  };
})();
