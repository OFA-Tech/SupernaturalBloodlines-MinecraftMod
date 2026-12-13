// The automaton: a slim jointed machine of brass and silver plates, dark joint rings, a faceplate with one bright visor slit, a crystal core in the chest, a spinning gear
// on its back and a ring of light turning over its head. Bones move by name (BoneMotion): head follows the view, leg_fl/fr walk, arm_l/arm_r swing and strike (arm_*_low
// forearms), spin_gear and spin_halo turn, the item rides the right hand (held).
(function () {
  const RF = window.RF;
  const { paint, pat, B, C, sides, side } = RF.H;
  paint('aubrass', [0xfff2c0, 0xe6c068, 0xb48c38, 0x7a5c22], pat.metal);
  paint('ausilver', [0xf6f8fa, 0xcad0d8, 0x949ca8, 0x5c6472], pat.metal);
  paint('audark', [0x7a8290, 0x545c6a, 0x373e4b, 0x20252f]);
  paint('aucore', [0xffffff, 0xd2fbff, 0x66dcf8, 0x2290c8]);
  paint('auhalo', [0xffffe8, 0xfff2a8, 0xffd450, 0xd69c28]);

  const leg = (s) => {
    const x = s * 2.8;
    const id = 'leg_f' + side(s);
    return B(id, [x, 13, 0], [
      C(x - 2, 7, -2, 4, 6, 4, 'ausilver'), C(x - 2.5, 5.5, -2.5, 5, 2, 5, 'audark'),
    ], [
      B(id + '_low', [x, 6, 0], [
        C(x - 1.5, 2, -1.5, 3, 4, 3, 'aubrass'), C(x - 2, 4.5, -2, 4, 1, 4, 'ausilver'), C(x - 2.5, 0, -4.5, 5, 2, 7, 'ausilver'), C(x - 1.5, 0.5, -5, 3, 1, 1, 'aubrass'),
      ])]);
  };
  const arm = (s) => {
    const x = s * 6.4;
    const id = 'arm_' + side(s);
    const mx = (a, w) => (s > 0 ? a : -a - w);
    return B(id, [x, 25, 0], [
      C(mx(4, 4), 23.5, -2.5, 4, 3, 5, 'audark'), C(mx(4.5, 3), 17.5, -2, 3, 6, 4, 'ausilver'), C(mx(4.2, 4), 16.5, -2.4, 4, 1, 5, 'aubrass'),
    ], [
      B(id + '_low', [x, 17, 0], [
        C(mx(4.2, 4), 10, -2.5, 4, 7, 5, 'aubrass'), C(mx(4.5, 3), 7, -2, 3, 3, 4, 'ausilver'),
        ...[0, 1, 2].map((i) => C(mx(4.1 + i * 1.1, 1), 4.5, -2.2, 1, 3, 1, 'audark')),
      ], s < 0 ? [B('held', [x - 0.5, 6.5, -2.5], [], [], [0, 70, 0])] : [])]);
  };
  const head = B('head', [0, 26, 0], [
    C(-3, 26.5, -3.5, 6, 6, 7, 'ausilver'), C(-2.5, 29, -4.2, 5, 1, 1, 'aucore'), C(-2, 27, -4.2, 4, 2, 1, 'aubrass'), C(-2, 32, -3, 4, 1, 5, 'aubrass'),
    ...sides((s, c) => [c(3, 28, -1.5, 1, 3, 3, 'aubrass'), c(3.4, 30, 0, 1, 4, 2, 'ausilver'), c(1.2, 25.5, -2.5, 2, 1, 4, 'audark')]),
  ]);
  const halo = B('spin_halo', [0, 36, 0], [
    ...[[-6, -2], [-6, 0], [-6, 2], [6, -2], [6, 0], [6, 2], [-2, -6], [0, -6], [2, -6], [-2, 6], [0, 6], [2, 6], [-4, -4], [4, -4], [-4, 4], [4, 4]].map(([x, z]) => C(x - 1, 35.5, z - 1, 2, 1, 2, 'auhalo')),
  ]);
  const gear = B('spin_gear', [0, 24, 4.5], [
    C(-4, 23, 4, 8, 2, 1, 'ausilver'), C(-1, 20, 4, 2, 8, 1, 'ausilver'), C(-3, 21.5, 4, 6, 5, 1, 'ausilver'), C(-1, 23, 4.2, 2, 2, 1, 'audark'),
    C(-3, 26.5, 4, 1, 1, 1, 'aubrass'), C(2, 26.5, 4, 1, 1, 1, 'aubrass'), C(-3, 20, 4, 1, 1, 1, 'aubrass'), C(2, 20, 4, 1, 1, 1, 'aubrass'),
  ]);

  RF.specs = RF.specs || {};
  RF.specs.automaton = {
    name: 'automaton', kind: 'model', tex: [256, 256], tint: '#ffffff',
    mounts: {
      root: [
        B('body', [0, 19, 0], [
          C(-4.5, 12, -2.5, 9, 3, 5, 'audark'), C(-4, 14, -2.5, 8, 4, 5, 'aubrass'), C(-3, 18, -2, 6, 2, 4, 'audark'),
          C(-5, 20, -3.5, 10, 8, 7, 'aubrass'), C(-5.5, 25, -4, 11, 3, 8, 'ausilver'), C(-4, 21, -4.2, 8, 1, 1, 'ausilver'),
          C(-2, 21.5, -4.6, 4, 5, 1, 'ausilver'), C(-1.5, 22.5, -5, 3, 3, 1, 'aucore'), C(-6, 26.5, -3, 1, 1, 6, 'aubrass'), C(5, 26.5, -3, 1, 1, 6, 'aubrass'),
          C(-3, 23, 3.4, 6, 4, 1, 'audark'),
        ]),
        head, halo, gear, leg(-1), leg(1), arm(-1), arm(1),
      ],
    },
  };
})();
