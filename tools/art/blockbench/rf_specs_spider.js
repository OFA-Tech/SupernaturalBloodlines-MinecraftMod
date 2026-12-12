// The spider of the Horizons arachnid line: a cephalothorax with a row of eyes and two fanged chelicerae, a big banded abdomen that sways, two feelers, and eight long
// jointed legs that walk in the insect gait. Painted in a neutral shaded grey ramp, so the race's tint (the dark of an arachnid, the pale gold of a fate weaver, the green of
// a venom sovereign) gives it its colour. Bones move by name (BoneMotion): head follows the view, jaw opens on the attack, tail1 (the abdomen) sways, leg_l1.. / leg_r1..
// walk, stalk_pal* (the feelers) wave, the item rides in the fangs (held).
(function () {
  const RF = window.RF;
  const { paint, pat, B, C, sides, side } = RF.H;
  paint('spchitin', [0xf0eef4, 0xc8c4d2, 0x9a96aa, 0x636078], pat.chitin);
  paint('spchitin2', [0xe0dee8, 0xb4b0c2, 0x888498, 0x575468], pat.chitin);
  paint('spleg', [0xf4f2f8, 0xcfccd8, 0xa29eb2, 0x6a6780], (x, y, w, h, r, face) => ((y >> 1) % 4 === 3 ? 1.1 : (y >> 1) % 4 === 1 ? -0.5 : 0));
  paint('spmark', [0xffffff, 0xf8f4ea, 0xd8d0b8, 0x9c947c]);
  paint('spdark', [0x8c88a0, 0x5e5a72, 0x403d52, 0x26243a]);
  paint('spfang', [0xfffaf0, 0xece4cc, 0xb8ae92, 0x786f58]);
  paint('speye', [0xffffff, 0xf6f2d8, 0xc8bc88, 0x7c7048]);

  const legZ = [-5.5, -1.5, 2.5, 6.5];
  const fan = [-38, -14, 12, 36];
  const leg = (s, i) => {
    const z = legZ[i];
    const id = 'leg_' + side(s) + (i + 1);
    const mx = (a, w) => (s > 0 ? a : -a - w);
    // the femur rises out from the body, the knee stands at y 13, the tibia goes down to the floor; every leg of a side is a little longer than the one in front of it
    const reach = 8 + (i === 1 || i === 2 ? 2 : 0);
    return B(id, [s * 3.5, 9, z], [
      C(mx(3.5, reach), 10.5, z - 0.5, reach, 1, 1, 'spleg'), C(mx(3.5, reach), 9.5, z - 1, reach - 2, 1, 2, 'spleg'), C(mx(3.5 + reach - 2, 2), 11.5, z - 1, 2, 2, 2, 'spleg'),
    ], [
      B(id + '_low', [s * (3.5 + reach), 11.5, z], [
        C(mx(3.5 + reach - 0.5, 1), 4, z - 0.5, 1, 8, 1, 'spleg'), C(mx(3.5 + reach - 0.5, 1), 0, z - 0.5, 1, 4, 1, 'spdark'),
      ], [], [0, 0, s * -14])], [0, s * fan[i], 0]);
  };
  const jaw = B('jaw', [0, 7, -10.5], [
    ...sides((s, c) => [c(0.4, 3.5, -11.8, 2, 4, 2, 'spchitin2'), c(0.9, 1, -12, 1, 3, 1, 'spfang'), c(0.9, 0.2, -11.6, 1, 1, 1, 'spfang')]),
  ], [B('held', [0, 1.5, -12], [], [], [0, 70, 0])]);
  const head = B('head', [0, 8, -8], [
    C(-3, 6, -11, 6, 5, 4, 'spchitin'), C(-2.5, 11, -10.5, 5, 1, 3, 'spchitin2'),
    ...sides((s, c) => [c(0.4, 8.6, -11.3, 2, 2, 1, 'speye'), c(2.6, 9.6, -10.8, 1, 1, 1, 'speye'), c(2.2, 10.6, -10.4, 1, 1, 1, 'speye'), c(0.4, 10.8, -11, 1, 1, 1, 'speye')]),
  ], [jaw, ...sides((s, c) => [B('stalk_pal_' + side(s), [s * 3, 6, -10.5], [c(2.4, 5.6, -13.5, 1, 1, 4, 'spchitin2'), c(2.4, 4.6, -15, 1, 2, 1, 'spdark')], [], [-12, s * 12, 0])]).map((b) => b)]);
  // the abdomen: a big oval on a short stalk, banded, with a pale mark on top and spinnerets behind
  const abdomen = B('tail1', [0, 10, 1.5], [
    C(-2, 8, 0, 4, 3, 3, 'spchitin2'),
    C(-6, 6, 2, 12, 11, 10, 'spchitin'), C(-5, 7, 12, 10, 8, 3, 'spchitin'), C(-3.5, 8, 15, 7, 5, 2, 'spchitin2'), C(-2, 8.5, 17, 4, 3, 2, 'spdark'),
    C(-4, 17, 3, 8, 1, 8, 'spchitin2'), C(-1.5, 18, 4, 3, 1, 7, 'spmark'), C(-3, 18, 5.5, 6, 1, 2, 'spmark'), C(-2.5, 18, 9, 5, 1, 2, 'spmark'), C(-1, 17.4, 12, 2, 1, 2, 'spmark'),
    ...[3, 6, 9].map((z) => C(-6.5, 9, z, 1, 6, 2, 'spchitin2')), ...[3, 6, 9].map((z) => C(5.5, 9, z, 1, 6, 2, 'spchitin2')),
  ]);
  RF.specs = RF.specs || {};
  RF.specs.spider = {
    name: 'spider', kind: 'model', tex: [256, 256], tint: '#ffffff',
    mounts: {
      root: [
        B('body', [0, 9, 0], [
          C(-4, 6, -8, 8, 5, 9, 'spchitin'), C(-3.5, 11, -7.5, 7, 1, 8, 'spchitin2'), C(-2, 8, -8.4, 4, 2, 1, 'spmark'), C(-2.5, 5, -7, 5, 1, 7, 'spdark'),
          C(-1, 11.8, -6, 2, 1, 4, 'spdark'), ...[-4.5, 3.5].map((x) => C(x, 8, -5, 1, 3, 6, 'spchitin2')),
        ]),
        head, abdomen,
        ...[0, 1, 2, 3].flatMap((i) => [leg(-1, i), leg(1, i)]),
      ],
    },
  };
})();
