// Batch 4B (docs/art/canon/RECHECK.md "Safe to build"): Ranga's Tempest wolf and Tempest star wolf bodies, the daemons' claws, Gabiru's horns and dragon-like wings.
// Only confirmed rows are built: Ranga = jet-black fur with a purplish sheen, one gold horn on the forehead under/in a dark star mark, a pale silver-white spiky ruff round
// the neck and shoulders (star wolf: two horns, stronger claws); daemons = the race's claws, usually hidden (no colour in the sources: neutral dark grey); Gabiru = two
// horns (longer and scale covered as a Dragonewt) and dragon-like wings (wing colour is ours, the sources give none). Style guide: 4-shade ramps, light top left.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const ramps = {
    wjet: [0x5a4e78, 0x3b3254, 0x261f3b, 0x151124],
    wruff: [0xffffff, 0xe4e9f2, 0xbec6d6, 0x8e96ac],
    wgold: [0xfff0a8, 0xe9c552, 0xb98f28, 0x76551a],
    wstar: [0x8a6fd0, 0x5b45a0, 0x3c2c72, 0x241a48],
    wclaw: [0xf6f1e4, 0xd9d0bc, 0xa79d88, 0x6e6657],
    weye: [0xf1f4f8, 0xc9d0dc, 0x98a1b4, 0x5d6579],
    dclaw: [0x8a8499, 0x5f5972, 0x403b54, 0x282438],
    ghorn: [0xd8d0bc, 0xa79e88, 0x786f5c, 0x4a4338],
    gbone: [0x6b7c78, 0x4a5b58, 0x33423f, 0x202b29],
    gsail: [0x8fb0a6, 0x688a82, 0x4a6862, 0x31463f]
  };
  for (const [key, ramp] of Object.entries(ramps)) {
    RF.materials[key] = (x, y, w, h) => {
      const rim = (x === w - 1 && w > 1) || (y === h - 1 && h > 1);
      const i = rim ? 3 : x + y === 0 ? 0 : x + y < (w + h) * 0.45 ? 1 : 2;
      const c = ramp[i];
      return [0, 255, [c >> 16, (c >> 8) & 255, c & 255]];
    };
  }
  RF.materials.wstarflat = () => [0, 255, [0x6a, 0x52, 0xb8]];
  const B = (n, o, cubes, kids, r) => ({ n, o, cubes: cubes || [], kids: kids || [], r });
  const C = (x, y, z, w, h, d, mat) => ({ f: [x, y, z], s: [w, h, d], mat });

  // ---- Ranga: a wolf of ours, because the copy of Tensura's direwolf has neither the horn, the star mark nor the ruff ----
  const wolf = (name, horns) => {
    const star = [[16, 1], [17, 3], [18, 5], [19, 3], [20, 1]].map(([y, w]) => C(-w / 2, y, -17.4, w, 1, 1, 'wstarflat'));
    const hornCubes = (horns === 1 ? [0] : [-1.5, 1.5]).flatMap((x) => [C(x - 0.7, 21, -14.8, 1.4, 1.8, 1.4, 'wgold'), C(x - 0.5, 22.8, -15.1, 1, 1.8, 1, 'wgold'), C(x - 0.35, 24.6, -15.5, 0.7, 1.4, 0.7, 'wgold')]);
    const clawLen = horns === 1 ? 1.4 : 2.6;
    const leg = (n, x, z, thigh) => B(n, [x, 8.4, z], [C(x - 1.5, 0.8, z - 1.5, 3, 7.6, 3, 'wjet'), C(x - 1.8, 0, z - 3.6, 3.6, 1.6, 4.6, 'wjet'),
      ...(thigh ? [C(x - (x < 0 ? 2.2 : 1.8), 4.4, z - 2, 4, 4.6, 4, 'wjet')] : []),
      ...[-1.1, 0, 1.1].map((dx) => C(x + dx - 0.3, 0, z - 3.6 - clawLen + 0.5, 0.6, 0.8, clawLen, 'wclaw'))]);
    const spikes = [-4, -2.4, -0.8, 0.8, 2.4, 4].flatMap((x, i) => [C(x - 0.6, 17.4, -10.6 + (i % 2) * 1.2, 1.2, 2.6 + (i % 3), 1.2, 'wruff'), C(x - 0.6, 16.6, -6.4 + (i % 2) * 1.4, 1.2, 2.2 + ((i + 1) % 3), 1.2, 'wruff')]);
    const sideSpikes = [-1, 1].flatMap((s) => [[12.6, -10.4, 2.4], [10.4, -8, 2.8], [14.4, -6.6, 2.2]].map(([y, z, l]) => C(s > 0 ? 5 : -5 - l, y, z, l, 1.2, 1.2, 'wruff')));
    RF.specs[name] = {
      name, kind: 'model', tex: [128, 128], tint: '#ffffff', held: { x: 0, y: 1, z: -0.5, rot: 0 },
      mounts: {
        root: [
          B('body', [0, 12, 0], [C(-4, 8, -6, 8, 8, 14, 'wjet'), C(-4.6, 8.4, -9, 9.2, 8.4, 5, 'wjet'), C(-2.2, 12, -11, 4.4, 6, 4, 'wjet')]),
          B('ruff', [0, 12, -6], [C(-4.8, 11, -11.2, 9.6, 6.6, 2.6, 'wruff'), C(-5, 10.4, -8.6, 10, 5.4, 3, 'wruff'), ...spikes, ...sideSpikes]),
          B('head', [0, 16, -11], [C(-3, 14, -16.4, 6, 7, 6, 'wjet'), C(-2, 14, -21, 4, 3.2, 5, 'wjet'), C(-1.3, 15.6, -21.5, 2.6, 1.2, 0.6, 'wjet'),
            C(-3.6, 20.4, -13.6, 1.8, 3, 1.6, 'wjet'), C(1.8, 20.4, -13.6, 1.8, 3, 1.6, 'wjet'),
            C(-2.8, 15.9, -16.7, 1.2, 1, 0.4, 'weye'), C(1.6, 15.9, -16.7, 1.2, 1, 0.4, 'weye'), ...star, ...hornCubes], [
            B('jaw', [0, 14.6, -16], [C(-1.8, 12.8, -20.6, 3.6, 1.2, 4.6, 'wjet'), C(-1.5, 14, -20.4, 0.6, 0.7, 0.6, 'wruff'), C(0.9, 14, -20.4, 0.6, 0.7, 0.6, 'wruff')]),
            B('held', [0, 13.4, -21], [], [], [0, 90, 0])]),
          leg('leg_fl', 3, -6.2, false), leg('leg_fr', -3, -6.2, false), leg('leg_bl', 3, 5.2, true), leg('leg_br', -3, 5.2, true),
          B('tail1', [0, 15, 7.5], [C(-1.8, 12.2, 7, 3.6, 3.8, 6, 'wjet')], [
            B('tail2', [0, 14.6, 12.5], [C(-1.5, 11.4, 12, 3, 3.2, 6, 'wjet'), C(-1.1, 10.6, 17.6, 2.2, 2.6, 3.4, 'wruff')])], [-26, 0, 0])
        ]
      }
    };
  };
  wolf('wolf_tempest', 1);
  wolf('wolf_star', 2);
  // ---- the daemons' claws: three short talons at the fingertips of each hand, the race's own and usually hidden; three shapes ----
  const claws = (name, len, tilt, hook) => {
    const arm = (s) => {
      const x0 = s < 0 ? -8 : 4;
      const cubes = [0, 1, 2].flatMap((i) => {
        const x = x0 + 0.6 + i * 1.1;
        const out = [C(x, 12 - len, -2.2, 0.9, len, 0.9, 'dclaw'), C(x + 0.15, 12 - len - 0.9, -2.2 - tilt, 0.6, 2, 0.6, 'ghorn')];
        if (hook) out.push(C(x + 0.15, 12 - len - 1.6, -2.2 - tilt - 0.9, 0.5, 0.8, 0.5, 'ghorn'));
        return out;
      });
      return B(s < 0 ? 'claws_r_' + name : 'claws_l_' + name, [5 * s, 22, 0], cubes);
    };
    RF.specs[name] = { name, kind: 'piece', tex: [64, 64], mounts: { right_arm: [arm(-1)], left_arm: [arm(1)] } };
  };
  claws('daemon_claws', 3, 0.2, false);
  claws('daemon_claws_long', 5, 0.5, false);
  claws('daemon_claws_hooked', 3.6, 0.4, true);

  // ---- Gabiru: two horns on the back of the head (a Dragonewt's are bigger and scale covered), and dragon-like wings ----
  const horns = (name, segs) => {
    const side = (s) => {
      let y = 31.2;
      let z = 0.6;
      const cubes = segs.map(([w, h, d, dy, dz], i) => {
        const c = C(s * 2.6 - w / 2, y, z, w, h, d, i === 0 ? 'gbone' : 'ghorn');
        y += dy;
        z += dz;
        return c;
      });
      return B(s < 0 ? 'horn_r' : 'horn_l', [s * 2.6, 31, 1], cubes, [], [0, 0, 0]);
    };
    RF.specs[name] = { name, kind: 'piece', tex: [64, 64], mounts: { head: [side(-1), side(1)] } };
  };
  horns('gabiru_horns', [[2, 2, 2, 1.4, 0.8], [1.6, 1.6, 1.6, 1.2, 1.1]]);
  horns('gabiru_horns_long', [[2.4, 2.2, 2.4, 1.6, 0.9], [2, 2, 2, 1.5, 1.4], [1.6, 1.8, 1.8, 1.3, 1.6], [1.2, 1.6, 1.6, 1, 1.5], [0.8, 1.4, 1.4, 0.8, 1.3]]);
  horns('gabiru_horns_curved', [[2.2, 2, 2.2, 1.6, 0.4], [1.8, 1.8, 1.8, 1.7, 0.2], [1.4, 1.6, 1.6, 1.6, -0.3], [1, 1.4, 1.4, 1.3, -0.9], [0.7, 1.2, 1.2, 0.9, -1.1]]);

  const wings = (name, w) => {
    const bones = [-1, 1].map((s) => {
      const parts = [];
      for (let k = 0; k < w.reach; k++) {
        const x = s > 0 ? k + 2 : -k - 3;
        const z = 3 + k * w.depth;
        const top = Math.round(w.top - Math.abs(Math.floor(w.reach * 0.4) - k) * w.peak);
        const scallop = [0, 2, 3, 4, 3, 2, 0][k % 7];
        const bottom = Math.round(w.low + scallop + k * w.rise);
        const h = Math.max(1, top - bottom);
        const finger = k % 5 === 0;
        parts.push(C(x, bottom, z, 1, h, 1, finger ? 'gbone' : 'gsail'), C(x, bottom + h, z, 1, 1, 1, 'gbone'));
      }
      parts.push(C(s > 0 ? 1 : -3, 20, 2, 2, 5, 2, 'gbone'));
      parts.push(C(s > 0 ? w.reach + 1 : -w.reach - 2, w.top - 1, 3 + w.reach * w.depth, 1, 3, 1, 'gbone'));
      return B(s < 0 ? 'wing_r' : 'wing_l', [2 * s, 20, 3], parts, [], [0, s * w.turn, 0]);
    });
    RF.specs[name] = { name, kind: 'piece', tex: [128, 64], mounts: { body: bones } };
  };
  wings('gabiru_wings', { top: 32, low: 12, reach: 15, depth: 0.3, turn: 10, peak: 0.9, rise: 0.55 });
  wings('gabiru_wings_small', { top: 27, low: 15, reach: 9, depth: 0.4, turn: 36, peak: 0.8, rise: 0.4 });
  wings('gabiru_wings_swept', { top: 30, low: 9, reach: 17, depth: 0.55, turn: -12, peak: 0.5, rise: 0.7 });
})();
