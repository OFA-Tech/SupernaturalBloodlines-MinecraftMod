// The spider of the Horizons arachnid line: a cephalothorax that tapers to a face with a bright cluster of eyes and two fanged chelicerae, an egg-shaped abdomen in stepped
// tiers with a pale hourglass on its back, banded sides and spinnerets behind, two feelers, and eight bristled legs of three segments that walk in the insect gait (a thick
// femur climbs to a knee above the body, a thin tibia drops to the ground). Painted in a shaded chitin ramp (a warm dark grey that the family's brown tint turns into near-black
// brown, and a race's own tint turns into its colour: the pale gold of a fate weaver, the green of a venom sovereign). Bones move by name (BoneMotion): head follows the view,
// jaw opens on the attack, tail1 (the abdomen) sways, leg_l1.. / leg_r1.. walk, stalk_pal* (the feelers) wave, the item rides in the fangs (held).
(function () {
  const RF = window.RF;
  const { paint, pat, B, C, sides, side } = RF.H;
  paint('spchitin', [0xd8d0c8, 0xaaa198, 0x7a7068, 0x4c443e], pat.chitin);
  paint('spchitin2', [0xeee6dc, 0xc4baae, 0x92877c, 0x5a5048], pat.chitin);
  paint('spleg', [0xe4dcd2, 0xb4aaa0, 0x82776c, 0x514941], (x, y, w, h, r, face) => ((y >> 1) % 5 === 4 ? 1.2 : (y >> 1) % 5 === 1 ? -0.5 : 0));
  paint('spmark', [0xffffff, 0xfffaec, 0xf0e6c4, 0xc8bc94]);
  paint('spdark', [0x8a7e74, 0x5e554e, 0x3e3731, 0x26211d]);
  paint('spfang', [0xfffaf0, 0xece4cc, 0xb8ae92, 0x786f58]);
  paint('speye', [0xffffff, 0xfff6c0, 0xffd860, 0xd89820]);

  const legZ = [-5.5, -1.5, 2.5, 6.5];
  const fan = [-38, -14, 12, 36];
  const leg = (s, i) => {
    const z = legZ[i];
    const id = 'leg_' + side(s) + (i + 1);
    const mx = (a, w) => (s > 0 ? a : -a - w);
    // the legs of the middle pairs are the longest; the femur is a stair of thick blocks that climbs out of the body to a knee above its back
    const R = 8 + (i === 1 || i === 2 ? 2 : 0);
    const steps = R === 8 ? [[3.5, 9.5], [6, 11], [8.5, 12.5]] : [[3.5, 9.5], [6, 11], [8.5, 12.5], [11, 14]];
    const kx = 3.5 + R;
    const ky = steps[steps.length - 1][1] + 1;
    const femur = steps.map(([x, y]) => C(mx(x, 3), y, z - 1, 3, 2, 2, 'spleg'));
    const bristle = (dx, dy, dz) => C(mx(kx + dx, 1), ky + dy, z + dz, 1, 1, 1, 'spdark');
    return B(id, [s * 3.5, 9, z], femur, [
      B(id + '_low', [s * kx, ky, z], [
        C(mx(kx - 1, 2), ky - 1.5, z - 1, 2, 2, 2, 'spchitin2'),
        C(mx(kx - 1, 2), ky - 6.5, z - 1, 2, 5, 2, 'spleg'), C(mx(kx - 0.5, 1), 1.7, z - 0.5, 1, ky - 7.7, 1, 'spleg'), C(mx(kx - 0.5, 1), -0.3, z - 0.5, 1, 2, 1, 'spdark'),
        bristle(0.5, -4, -0.5), bristle(0.5, -8, -0.5), bristle(-0.5, -6, 0.5), bristle(-0.5, -10, 0.5), bristle(-0.5, -3, -1.5),
      ], [], [0, 0, s * -12])], [0, s * fan[i], 0]);
  };
  const jaw = B('jaw', [0, 7, -10.5], [
    ...sides((s, c) => [c(0.4, 3.5, -11.8, 2, 4, 2, 'spchitin2'), c(0.9, 1, -12, 1, 3, 1, 'spfang'), c(0.9, 0.2, -11.6, 1, 1, 1, 'spfang')]),
  ], [B('held', [0, 1.5, -12], [], [], [0, 70, 0])]);
  // the face: narrower than the body behind it, a plate on top, and the eyes: two big ones in front, two smaller each side above them and a pair on the brow
  const head = B('head', [0, 8, -8], [
    C(-2.5, 6.5, -11, 5, 4, 3, 'spchitin'), C(-2, 10.5, -10.5, 4, 1, 3, 'spchitin2'), C(-3, 6, -8, 6, 5, 1, 'spchitin'),
    ...sides((s, c) => [c(0.4, 8.3, -11.4, 2, 2, 1, 'speye'), c(2.5, 9, -10.8, 1, 1, 1, 'speye'), c(2.2, 10.2, -10.4, 1, 1, 1, 'speye'), c(0.4, 10.6, -11.1, 1, 1, 1, 'speye')]),
  ], [jaw, ...sides((s, c) => [B('stalk_pal_' + side(s), [s * 3, 6, -10.5], [c(2.4, 5.6, -13.5, 1, 1, 4, 'spchitin2'), c(2.4, 4.6, -15, 1, 2, 1, 'spdark')], [], [-12, s * 12, 0])]).map((b) => b)]);
  // the abdomen: an egg of four tiers on a short stalk, a pale hourglass on a cap over its middle, dark bands down the flanks and spinnerets behind
  const abdomen = B('tail1', [0, 10, 1.5], [
    C(-2, 8, 0, 4, 3, 3, 'spchitin2'),
    C(-4, 6.5, 3, 8, 9, 4, 'spchitin'), C(-6, 6, 7, 12, 11, 7, 'spchitin'), C(-5, 6.5, 14, 10, 9, 3, 'spchitin'), C(-3, 7.5, 17, 6, 6, 2, 'spchitin2'),
    C(-4, 17, 7.5, 8, 1, 6, 'spchitin2'),
    C(-2.5, 18, 8, 5, 1, 2, 'spmark'), C(-1, 18, 10, 2, 1, 1, 'spmark'), C(-2.5, 18, 11, 5, 1, 2, 'spmark'),
    ...[8, 10, 12].map((z) => C(-6.5, 8, z, 1, 7, 1, 'spdark')), ...[8, 10, 12].map((z) => C(5.5, 8, z, 1, 7, 1, 'spdark')),
    C(-4, 14.5, 17, 8, 1, 1, 'spmark'), C(-2.5, 13.5, 17, 5, 1, 1, 'spmark'), C(-1, 12.5, 17, 2, 1, 1, 'spmark'),
    C(-1.5, 8.5, 19, 3, 3, 2, 'spdark'), C(-1, 9, 21, 2, 2, 1, 'spdark'),
  ]);
  RF.specs = RF.specs || {};
  RF.specs.spider = {
    name: 'spider', kind: 'model', tex: [256, 256], tint: '#ffffff',
    mounts: {
      root: [
        // the cephalothorax: wide behind, tapering to the face, a raised carapace with a dark ridge
        B('body', [0, 9, 0], [
          C(-4, 6, -3, 8, 5, 5, 'spchitin'), C(-3, 6.5, -8, 6, 4, 5, 'spchitin'), C(-3.5, 11, -6, 7, 1, 8, 'spchitin2'), C(-2.5, 5, -7, 5, 1, 7, 'spdark'),
          C(-1, 12, -4, 2, 1, 5, 'spdark'), ...[-4.5, 3.5].map((x) => C(x, 8, -3, 1, 3, 4, 'spchitin2')), C(-2, 8, -8.4, 4, 2, 1, 'spmark'),
        ]),
        head, abdomen,
        ...[0, 1, 2, 3].flatMap((i) => [leg(-1, i), leg(1, i)]),
      ],
    },
  };
})();
