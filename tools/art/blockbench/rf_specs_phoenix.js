// The phoenix: a tall fire bird, gold and orange and red, feathered in overlapping rows, a long neck and a crest of three plumes, a hooked beak, two taloned legs, a fan of
// long tail plumes, and a pair of wings made of painted flight feathers (silhouette and overlapping rows are the texture) on a bone arm. Full-bright (glow). Bones move by
// name (BoneMotion): head follows the view, strike lunges the neck, wing_l/_r flap in the air, tail* sway, stalk_crest* ripple, leg_bl/br walk.
(function () {
  const RF = window.RF;
  const { paint, pat, B, C, sides, side, shift } = RF.H;
  const plume = [0xfff0a8, 0xffc23a, 0xf07a1e, 0xb02a18];
  paint('phfeather', plume, pat.feather);
  paint('phbreast', [0xffffe0, 0xfff2a8, 0xffd24a, 0xe8962a], pat.feather);
  paint('phtail', [0xfff6c0, 0xffd24a, 0xf58a22, 0xc2381a], (x, y, w, h, r, face) => (face === 'top' || face === 'front' ? (x % 2 === 0 ? 0.4 : -0.3) + (y > h * 0.6 ? 0.4 : 0) : 0.4));
  paint('phtailvane', [0xffe890, 0xf6b030, 0xdd6a1a, 0xa62a16], (x, y, w, h, r, face) => ((x + y) % 3 === 0 ? 0.7 : -0.2));
  paint('phtip', [0xffffee, 0xfff6b8, 0xffe070, 0xf5b030]);
  paint('phbeak', [0xfff4c0, 0xf0c860, 0xb88a30, 0x6e4e18]);
  paint('phtalon', [0xb48a54, 0x8a6638, 0x60441f, 0x3a2812]);
  paint('phquill', [0xf09a3a, 0xc86a22, 0x964216, 0x5e2a10]);
  paint('pheye', [0xffffff, 0xfff6b0, 0xff9a28, 0xb83a1a]);
  const gold = [0xffffff, 0xfff8c8, 0xffe678, 0xf6b83a];

  // the wing: an arm of three joints and flight feathers fanned from the wrist
  const WING = { W: 29, H: 15, vtop: 9, y0: 21 };
  const arm = [[0, 1], [5, 5], [11, 5]];
  RF.H.featherPlate('phwing', WING.W, WING.H, WING.vtop, RF.H.birdWing({
    arm, prim: [[15, 15], [3, 16], [-9, 16], [-21, 15], [-33, 14], [-45, 12], [-57, 10], [-68, 9]], goldN: 5, sec: 7, secAngle: -78, secLen: 10, tertLen: 6, cov: 8, covLen: 4,
  }), plume, gold);
  const wings = [-1, 1].map((s) => {
    const xOf = (u) => (s > 0 ? 2 + u : -3 - u);
    const cubes = [{ f: [s > 0 ? 2 : -2 - WING.W, WING.y0 + WING.vtop - WING.H + 1, 3], s: [WING.W, WING.H, 1], mat: 'phwing' + (s > 0 ? '_l' : '_r') }];
    const seg = (a, b) => {
      const n = Math.max(Math.abs(b[0] - a[0]), Math.abs(b[1] - a[1]));
      for (let i = 0; i <= n; i++) {
        const p = n === 0 ? a : [Math.round(a[0] + ((b[0] - a[0]) * i) / n), Math.round(a[1] + ((b[1] - a[1]) * i) / n)];
        cubes.push(C(xOf(p[0]), WING.y0 + p[1] - 1, 2, 1, 2, 2, 'phquill'));
      }
    };
    seg(arm[0], arm[1]);
    seg(arm[1], arm[2]);
    return B('wing_' + side(s), [2 * s, WING.y0, 3], cubes, [], [0, s * 8, s * -22]);
  });

  // a leg: feathered thigh, a bare tarsus, three forward toes and a back claw, each toe a pixel wide
  const leg = (s) => {
    const x = s * 3;
    const id = 'talon_' + side(s);
    return B(id, [x, 10, 0], [C(x - 2, 5, -2, 4, 5, 4, 'phfeather'), C(x - 2.5, 7.5, -1.5, 1, 2, 3, 'phbreast')], [
      B(id + '_low', [x, 5, 0], [C(x - 0.5, 1, -0.5, 1, 4, 1, 'phtalon'),
        ...[-1.5, 0, 1.5].map((dx) => C(x + dx - 0.5, 0, -4.5, 1, 1, 5, 'phtalon')), ...[-1.5, 0, 1.5].map((dx) => C(x + dx - 0.5, 0, -6, 1, 1, 1.5, 'phbeak')),
        C(x - 0.5, 0, 0.5, 1, 1, 3, 'phtalon')])]);
  };
  // a tail plume: a bright quill, a vane each side, a glowing tip; it droops from the rump and the fan spreads by the ry of each
  const plumeBone = (i, ry, rx, len) => B('tailfan' + (i + 1), [0, 14, 6], [
    C(-0.5, 13.6, 5.5, 1, 1, len, 'phquill'), C(-2.5, 13.2, 6, 2, 1, len - 4, 'phtailvane'), C(0.5, 13.2, 6, 2, 1, len - 4, 'phtailvane'),
    C(-1.5, 13.2, 6 + len - 7, 3, 1, 4, 'phtail'), C(-1, 13.2, 5.5 + len - 2, 2, 1, 4, 'phtip'),
  ], [], [rx, ry, 0]);
  const crest = [0, 1, 2].map((i) => B('stalk_crest' + (i + 1), [0, 27, -9.5], [
    C(-0.5, 27, -9.5, 1, 3, 1, 'phtail'), C(-0.5, 29, -9.5 + 0.5 * i, 1, 3, 1, 'phtip'), C(-0.5, 31, -9.4 + 1.2 * i, 1, 2, 1, 'phtip'),
  ], [], [-22 - 22 * i, 0, 0]));
  // the head: a hooked beak (the upper bill curves down over the lower), a bright eye in a dark brow, and the item the bird holds in the beak
  const head = B('head', [0, 25, -9], [
    C(-2.5, 23, -12.5, 5, 5, 6, 'phfeather'), C(-2, 28, -11.5, 4, 1, 5, 'phfeather'),
    C(-1.5, 24, -16.5, 3, 3, 4, 'phbeak'), C(-1, 24.5, -19, 2, 2, 3, 'phbeak'), C(-0.5, 22.5, -20, 1, 2, 1, 'phbeak'), C(-1, 23, -17, 2, 1, 4, 'phbeak'),
    ...sides((s, c) => [c(2.5, 25.4, -11.8, 1, 2, 2, 'pheye'), c(2, 27, -11.4, 2, 1, 2, 'phquill'), c(2.5, 23, -9, 1, 2, 2, 'phtail')]),
  ], [...crest, B('held', [0, 23.5, -17.5], [], [], [0, 70, 0])]);
  // the chest: rows of overlapping feathers, cream and gold in turn, each a little in front of the one above, so the front is plumage and not a plate; the head is pushed
  // forward of the neck so the beak and eyes stand clear of the chest
  const neck = B('neck', [0, 18, -7], [C(-2.5, 17, -9, 5, 5, 5, 'phfeather'), C(-2, 21, -10.5, 4, 4, 4, 'phfeather'), C(-3, 13, -8.5, 6, 5, 4, 'phbreast'),
    ...[0, 1, 2, 3, 4].map((i) => { const w = [6, 5, 6, 5, 4][i]; return C(-w / 2, 12.5 + i * 2, -9.9 - (i % 2) * 0.5 + i * 0.1, w, 2, 1, i % 2 ? 'phfeather' : 'phbreast'); })], [shift(head, 0, 0, -1.5)]);

  RF.specs = RF.specs || {};
  RF.specs.phoenix = {
    name: 'phoenix', kind: 'model', tex: [256, 256], tint: '#ffffff', glow: true,
    mounts: {
      // `fly` carries the whole bird: in the air it pitches forward (BoneMotion), with the talons folded back and the tail fanned
      root: [B('fly', [0, 13, 0], [], [
        B('body', [0, 13, 0], [
          C(-4.5, 9, -7, 9, 9, 9, 'phfeather'), C(-4, 10, 1, 8, 8, 7, 'phfeather'), C(-3.5, 8, -6, 7, 2, 10, 'phbreast'),
          C(-4, 14, -8, 8, 4, 2, 'phfeather'), C(-3.5, 18, -2, 7, 1, 7, 'phfeather'),
          ...sides((s, c) => [c(4, 11, -6, 2, 5, 3, 'phfeather'), c(3.6, 13.5, -1, 2, 4, 5, 'phfeather'), c(3.2, 12, 3, 2, 4, 4, 'phfeather')]),
        ]),
        B('strike', [0, 16, -7], [], [neck]),
        leg(-1), leg(1), ...wings,
        plumeBone(0, -26, 14, 20), plumeBone(1, -13, 10, 24), plumeBone(2, 0, 7, 28), plumeBone(3, 13, 10, 24), plumeBone(4, 26, 14, 20),
      ])],
    },
  };
})();
