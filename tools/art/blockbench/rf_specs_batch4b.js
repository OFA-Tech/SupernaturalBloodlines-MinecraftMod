// Batch 4B (docs/art/canon/RECHECK.md "Safe to build"): Ranga's Tempest wolf and Tempest star wolf bodies, the daemons' claws, Gabiru's horns and dragon-like wings.
// Only confirmed rows are built. Ranga: jet-black fur with a purplish sheen, one gold horn on the forehead in a dark star mark, a pale silver-white spiky ruff round the
// neck and shoulders (star wolf: two horns, stronger claws). Daemon: the race's claws, usually hidden. Gabiru: two horns (longer as a Dragonewt) and dragon-like wings.
// Style guide: 4-shade ramps, light from the top left, pieces in one neutral grey ramp with the colour as the spec's tint. Every cube size is a whole number of pixels: the
// game maps a cube's faces by its real size, the painted layout by its whole size, and a fractional size would sample the neighbour's pixels.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const rampMat = (ramp, pick) => (x, y, w, h, r) => {
    const c = ramp[pick(x, y, w, h, r)];
    return [0, 255, [c >> 16, (c >> 8) & 255, c & 255]];
  };
  const lit = (x, y, w, h) => (x + y) / Math.max(1, w + h - 2);
  const rim = (x, y, w, h) => (x === w - 1 && w > 2) || (y === h - 1 && h > 2);
  const ramps = {
    // jet-black fur: near-black base, dark violet only on the top-left highlights, short strokes
    wfur: [[0x43386a, 0x2a2340, 0x1a1626, 0x0e0c16], (x, y, w, h, r) => {
      const u = lit(x, y, w, h);
      const stroke = (x * 7 + y * 3 + (y >> 1) * 5) % 9 === 0;
      let i = u < 0.12 && w > 2 && h > 2 ? 0 : u < 0.3 ? 1 : 2;
      if (rim(x, y, w, h)) i = 3;
      else if (stroke && u > 0.3) i = Math.min(3, i + 1);
      else if (stroke && u < 0.2) i = Math.max(0, i - 1);
      else if (r() < 0.05) i = Math.max(0, i - 1);
      return i;
    }],
    wmuzzle: [[0x5b4f8c, 0x3f3664, 0x2b2448, 0x191428], (x, y, w, h) => (rim(x, y, w, h) ? 3 : lit(x, y, w, h) < 0.25 ? 0 : lit(x, y, w, h) < 0.55 ? 1 : 2)],
    wnose: [[0x2e2a40, 0x1a1726, 0x0f0d17, 0x07060c], (x, y, w, h) => (x + y === 0 ? 0 : rim(x, y, w, h) ? 3 : lit(x, y, w, h) < 0.4 ? 1 : 2)],
    wruff: [[0xffffff, 0xe6ebf4, 0xbfc7d8, 0x8a93aa], (x, y, w, h, r) => {
      const u = lit(x, y, w, h);
      let i = x + y === 0 ? 0 : u < 0.5 ? 1 : u < 0.9 ? 2 : 1;
      if (y >= h - 1 && h > 2) i = 3;
      else if (i === 1 && r() < 0.2) i = 0;
      return i;
    }],
    wivory: [[0xfaf6ea, 0xe0d8c2, 0xb0a68e, 0x786f5c], (x, y, w, h) => (x + y === 0 ? 0 : rim(x, y, w, h) ? 3 : lit(x, y, w, h) < 0.5 ? 1 : 2)],
    wgold: [[0xfff0b0, 0xebc85a, 0xb98f28, 0x76551a], (x, y, w, h) => (x + y === 0 ? 0 : rim(x, y, w, h) ? 3 : lit(x, y, w, h) < 0.45 ? 1 : 2)],
    wstarrim: [[0x7a65b8, 0x5f4f98, 0x44377a, 0x2e2456], (x, y) => (x + y === 0 ? 0 : 1)],
    wstarcore: [[0x2a2048, 0x1b1432, 0x120d24, 0x0a0716], (x, y) => (x + y === 0 ? 0 : 2)],
    weye: [[0xffffff, 0xdceaf8, 0xb0c8e6, 0x7790b8], (x, y, w) => (x === 0 ? 0 : x === w - 1 ? 2 : 1)],
    // the neutral grey ramp of every tinted piece
    gdark: [[0xf0f0f0, 0xcdcdcd, 0x9b9b9b, 0x696969], (x, y, w, h) => (x + y === 0 ? 2 : 3)],
    gmid: [[0xf0f0f0, 0xcdcdcd, 0x9b9b9b, 0x696969], (x, y, w, h) => (x + y === 0 ? 1 : y === h - 1 && h > 1 ? 3 : 2)],
    glight: [[0xf0f0f0, 0xcdcdcd, 0x9b9b9b, 0x696969], (x, y, w, h) => (x + y === 0 ? 0 : y === h - 1 && h > 1 ? 2 : 1)],
    gtip: [[0xf0f0f0, 0xcdcdcd, 0x9b9b9b, 0x696969], (x, y, w, h) => (y === h - 1 && h > 1 ? 1 : 0)]
  };
  for (const [key, [ramp, pick]] of Object.entries(ramps)) RF.materials[key] = rampMat(ramp, pick);
  const B = (n, o, cubes, kids, r) => ({ n, o, cubes: cubes || [], kids: kids || [], r });
  const R = (n) => Math.max(1, Math.round(n));
  const C = (x, y, z, w, h, d, mat) => ({ f: [x, y, z], s: [R(w), R(h), R(d)], mat });
  // a cube written for the creature's left (x > 0), mirrored for its right when s < 0
  const M = (s, x, y, z, w, h, d, mat) => C(s < 0 ? -x - R(w) : x, y, z, w, h, d, mat);
  const sides = (fn) => [-1, 1].flatMap(fn);

  // ---- Ranga: a wolf of ours, because the copy of Tensura's direwolf has neither the horn, the star mark nor the ruff ----
  // a tuft of the ruff: three tapering cubes swept back and down from where it grows (dx drifts it outwards)
  let jitter = 0;
  const tuft = (x, y, z, dx) => {
    jitter += 0.011;
    const j = jitter % 0.09;
    return [C(x - 1, y - 1.2, z + j, 2, 2, 3, 'wruff'), C(x - 0.5 + dx, y - 2.2, z + 2.6 + j, 1, 2, 2, 'wruff'), C(x - 0.5 + dx * 2, y - 3.0, z + 4.4 + j, 1, 1, 2, 'wruff')];
  };
  const wolf = (name, horns) => {
    jitter = 0;
    const clawLen = horns === 1 ? 1 : 3;
    // the dark star mark: a rim of lighter violet round a dark core, five pixels across, on the forehead between the eyes
    const star = [[0, 0, 'rim'], [-1, 1, 'rim'], [0, 1, 'core'], [1, 1, 'rim'], [-2, 2, 'rim'], [-1, 2, 'core'], [0, 2, 'core'], [1, 2, 'core'], [2, 2, 'rim'], [-1, 3, 'rim'], [0, 3, 'core'], [1, 3, 'rim'], [0, 4, 'rim']]
      .map(([x, row, kind]) => C(x - 0.5, 21.2 + row, -17.5, 1, 1, 1, kind === 'rim' ? 'wstarrim' : 'wstarcore'));
    // the horn(s) rise out of the star's centre, forward and up, in three tapering steps; the star wolf has a pair side by side
    const horn = (cx, lean, wide) => [C(cx - wide / 2, 22.9, -18.0, wide, 2, 2, 'wgold'), C(cx - 0.5 + lean * 0.4, 24.7, -19.0, 1, 2, 2, 'wgold'), C(cx - 0.5 + lean * 0.8, 26.5, -20.0, 1, 2, 2, 'wgold')];
    const hornCubes = horns === 1 ? horn(0, 0, 2) : [...horn(-1.3, -1, 1), ...horn(1.3, 1, 1)];
    const frontLeg = (s) => {
      const x = s * 3.1;
      const id = 'leg_f' + (s < 0 ? 'r' : 'l');
      return B(id, [x, 13.4, -6.4], [C(x - 1.5, 7.2, -7.9, 3, 6, 3, 'wfur'), C(x - 2, 11.4, -8.1, 4, 3, 3, 'wfur')], [
        B(id + '_low', [x, 7.4, -6.4], [C(x - 1, 1.4, -7.6, 2, 6, 2, 'wfur'), C(x - 1.5, 0, -9.4, 3, 2, 4, 'wfur'),
          ...[-1, 0, 1].map((dx) => C(x + dx - 0.5, 0, -9.4 - clawLen + 0.5, 1, 1, clawLen, 'wivory'))])]);
    };
    const hindLeg = (s) => {
      const x = s * 3.4;
      const id = 'leg_b' + (s < 0 ? 'r' : 'l');
      return B(id, [x, 14.6, 6.8], [C(x - 2, 8.4, 4.6, 4, 6, 5, 'wfur')], [
        B(id + '_low', [x, 8.8, 7.4], [C(x - 1, 1.4, 6.5, 2, 7, 2, 'wfur'), C(x - 1.5, 0, 3.8, 3, 2, 5, 'wfur'),
          ...[-1, 0, 1].map((dx) => C(x + dx - 0.5, 0, 3.8 - clawLen + 0.5, 1, 1, clawLen, 'wivory'))], [], [-22, 0, 0])], [12, 0, 0]);
    };
    // the mane: rows of tufts, the cheeks, the neck, the shoulders and a bib on the chest
    const cheek = sides((s) => [[3.9, 19.2], [3.9, 17.4], [3.4, 16.0]].flatMap(([x, y]) => tuft(s * x, y, -14.0, s * 0.4)));
    const neckRuff = [
      ...[[0, 22.1], [-1.9, 21.8], [1.9, 21.8], [-3.2, 20.4], [3.2, 20.4], [-3.5, 18.5], [3.5, 18.5], [-3.4, 16.6], [3.4, 16.6]].flatMap(([x, y]) => tuft(x, y, -11.0, Math.sign(x) * 0.5)),];
    const shoulder = [
      ...[[0, 18.0], [-1.8, 17.8], [1.8, 17.8], [-3.4, 17.2], [3.4, 17.2], [-4.4, 15.4], [4.4, 15.4], [-4.5, 13.0], [4.5, 13.0]].flatMap(([x, y]) => tuft(x, y, -5.4, Math.sign(x) * 0.5)),];
    const bib = [-2.6, 0, 2.6].flatMap((x) => [C(x - 1, 12.2, -10.9, 2, 3, 2, 'wruff'), C(x - 1, 10.0, -10.5, 2, 2, 2, 'wruff'), C(x - 0.5, 8.6, -10.1, 1, 2, 1, 'wruff')]);
    RF.specs[name] = {
      name, kind: 'model', tex: [256, 128], tint: '#ffffff', held: { x: 0, y: 1, z: -0.5, rot: 0 },
      mounts: {
        root: [
          // deep chest, tucked waist, narrow hips; the pale ruff on the shoulders and the bib hang off the chest
          B('body', [0, 13, 0], [C(-4, 8.6, -9.4, 8, 8, 8, 'wfur'), C(-3, 9.8, -1.4, 6, 5, 5, 'wfur'), C(-3.5, 9.2, 3.6, 7, 6, 6, 'wfur'), ...shoulder, ...bib]),
          // the strike: the whole neck and head lunge from the chest; the howl lifts the head
          B('strike', [0, 15, -7], [], [
            B('howl', [0, 16, -9], [], [
              B('neck', [0, 18, -10.5], [C(-3, 14.6, -11.6, 6, 5, 5, 'wfur'), C(-2.5, 17.6, -13.2, 5, 4, 4, 'wfur'), ...neckRuff], [
                B('head', [0, 20, -12], [
                  C(-3.5, 16.8, -17, 7, 6, 7, 'wfur'), C(-3, 22.6, -17, 6, 4, 7, 'wfur'),
                  C(-2, 17.4, -22, 4, 3, 5, 'wmuzzle'), C(-1.5, 20.4, -22, 3, 1, 5, 'wmuzzle'), C(-1.5, 18.9, -24, 3, 2, 2, 'wnose'),
                  C(-2.5, 17.0, -21.5, 5, 1, 4, 'wnose'),
                  ...sides((s) => [M(s, 1.5, 21.4, -17.5, 2, 2, 1, 'weye'), M(s, 1.4, 23.4, -17.6, 2, 1, 2, 'wfur')]),
                  ...star, ...hornCubes, ...cheek], [
                  B('howl_jaw', [0, 17.5, -16.4], [C(-1.5, 15.8, -22, 3, 2, 6, 'wfur'), C(-1, 15.4, -21, 2, 1, 4, 'wmuzzle'),
                    ...sides((s) => [M(s, 1.0, 17.3, -21.6, 1, 1, 1, 'wivory'), M(s, 1.0, 17.3, -19.6, 1, 1, 1, 'wivory')])], [
                    B('held', [0, 16.6, -20.6], [], [], [0, 55, 0])]),
                  ...sides((s) => [B(s < 0 ? 'ear_r' : 'ear_l', [s * 2.6, 25.2, -12.4], [M(s, 1.4, 25.0, -12.8, 2, 3, 2, 'wfur'), M(s, 1.9, 28.0, -12.5, 1, 2, 1, 'wfur')])])])])])]),
          frontLeg(-1), frontLeg(1), hindLeg(-1), hindLeg(1),
          // the tail hangs and curves down, bushy in the middle
          B('tail1', [0, 14.6, 9.2], [C(-1.5, 12.4, 9.2, 3, 3, 4, 'wfur')], [
            B('tail2', [0, 14.0, 13.4], [C(-2, 11.4, 13.2, 4, 5, 5, 'wfur')], [
              B('tail3', [0, 13.8, 17.8], [C(-1.5, 11.8, 17.6, 3, 3, 3, 'wfur'), C(-1, 11.0, 20.2, 2, 2, 2, 'wfur')], [], [16, 0, 0])], [18, 0, 0])], [22, 0, 0])
        ]
      }
    };
  };
  wolf('wolf_tempest', 1);
  wolf('wolf_star', 2);

  // ---- the daemons' claws: three short talons at the fingertips of each hand, the race's own and usually hidden; three shapes (a grey ramp, tinted) ----
  const claws = (name, len, tilt, hook) => {
    const arm = (s) => {
      const x0 = s < 0 ? -8 : 4;
      const cubes = [0, 1, 2].flatMap((i) => {
        const x = x0 + 0.6 + i * 1.1;
        const out = [C(x, 12 - len, -2.2, 1, len, 1, 'gdark'), C(x, 12 - len - 2, -2.2 - tilt, 1, 2, 1, 'gtip')];
        if (hook) out.push(C(x, 12 - len - 3, -2.2 - tilt - 1, 1, 1, 1, 'gtip'));
        return out;
      });
      return B(s < 0 ? 'claws_r_' + name : 'claws_l_' + name, [5 * s, 22, 0], cubes);
    };
    RF.specs[name] = { name, kind: 'piece', tex: [64, 64], tint: '#766e8c', mounts: { right_arm: [arm(-1)], left_arm: [arm(1)] } };
  };
  claws('daemon_claws', 3, 0.2, false);
  claws('daemon_claws_long', 5, 0.5, false);
  claws('daemon_claws_hooked', 4, 0.4, true);

  // ---- Gabiru: two horns on the back of the head, dark at the root to pale at the tip, one grey ramp with the bone colour as the tint ----
  const horns = (name, segs) => {
    const shade = (i) => ['gtip', 'glight', 'gmid', 'gdark'][Math.round(3 * (1 - i / Math.max(1, segs.length - 1)))];
    const side = (s) => {
      let y = 31.2;
      let z = 0.6;
      const cubes = segs.map(([w, h, d, dy, dz], i) => {
        const c = C(s * 2.6 - R(w) / 2, y, z, w, h, d, shade(i));
        y += dy;
        z += dz;
        return c;
      });
      return B(s < 0 ? 'horn_r' : 'horn_l', [s * 2.6, 31, 1], cubes, [], [0, 0, 0]);
    };
    RF.specs[name] = { name, kind: 'piece', tex: [64, 64], tint: '#e6dcc8', mounts: { head: [side(-1), side(1)] } };
  };
  horns('gabiru_horns', [[2, 2, 2, 1.4, 0.8], [1, 2, 1, 1.2, 1.1]]);
  horns('gabiru_horns_long', [[2, 2, 2, 1.6, 0.9], [2, 2, 2, 1.5, 1.4], [2, 2, 2, 1.3, 1.6], [1, 2, 1, 1, 1.5], [1, 1, 1, 0.8, 1.3]]);
  horns('gabiru_horns_curved', [[2, 2, 2, 1.6, 0.4], [2, 2, 2, 1.7, 0.2], [1, 2, 2, 1.6, -0.3], [1, 1, 1, 1.3, -0.9], [1, 1, 1, 0.9, -1.1]]);

  // ---- Gabiru's wings: dragon-like, built like a bat's: a dark arm spar up to the wrist, finger ribs fanning down and out from it, a membrane between them with a scalloped
  //      lower edge, the whole sheet swept back so it has depth from the side ----
  const interp = (pts, u) => {
    for (let i = 0; i + 1 < pts.length; i++) {
      const [u0, v0] = pts[i];
      const [u1, v1] = pts[i + 1];
      if (u >= u0 && u <= u1) return u1 === u0 ? v1 : v0 + ((v1 - v0) * (u - u0)) / (u1 - u0);
    }
    return pts[pts.length - 1][1];
  };
  const wing = (name, cfg) => {
    const k = cfg.k;
    const P = (pts) => pts.map(([u, v]) => [Math.round(u * k), Math.round(v * k)]);
    const topPts = P([[0, 2], [6, 13], [15, 9]]);
    const wrist = topPts[1];
    const tips = P([[15, 9], [14, 1], [10, -8], [5, -12]]);
    const base = P([[0, -6]])[0];
    const lower = [base, ...[...tips].sort((a, b) => a[0] - b[0])];
    const W = tips[0][0];
    const bottomAt = (u) => {
      for (let i = 0; i + 1 < lower.length; i++) {
        const [u0, v0] = lower[i];
        const [u1, v1] = lower[i + 1];
        if (u >= u0 && u <= u1) {
          const t = u1 === u0 ? 0 : (u - u0) / (u1 - u0);
          return v0 + (v1 - v0) * t + (i === 0 ? 0 : Math.max(1, Math.round(2.4 * k)) * Math.sin(Math.PI * t));
        }
      }
      return lower[lower.length - 1][1];
    };
    const bones = [-1, 1].map((s) => {
      const cubes = [];
      const xOf = (u) => (s > 0 ? 2 + u : -3 - u);
      const zOf = (u) => 3 + u * cfg.slope;
      for (let u = 0; u <= W; u++) {
        const top = Math.round(interp(topPts, u));
        const bot = Math.round(bottomAt(u));
        if (top - bot >= 1) cubes.push(C(xOf(u), 20 + bot, zOf(u), 1, top - bot, 1, 'glight'));
        cubes.push(C(xOf(u), 20 + top - 1, zOf(u) - 0.3, 1, 1, 1, 'gdark'));
      }
      for (const [tu, tv] of tips) {
        const n = Math.max(Math.abs(tu - wrist[0]), Math.abs(tv - wrist[1]));
        for (let i = 0; i <= n; i++) {
          const u = Math.round(wrist[0] + ((tu - wrist[0]) * i) / n);
          const v = Math.round(wrist[1] + ((tv - wrist[1]) * i) / n);
          cubes.push(C(xOf(u), 20 + v - 0.5, zOf(u) - 0.3, 1, 1, 1, 'gdark'));
        }
      }
      cubes.push(C(s > 0 ? 1 : -3, 19, 2, 2, 5, 2, 'gdark'));
      return B(s < 0 ? 'wing_r' : 'wing_l', [2 * s, 20, 3], cubes, [], [0, s * (cfg.turn || 0), 0]);
    });
    RF.specs[name] = { name, kind: 'piece', tex: [128, 128], tint: '#80aaa0', mounts: { body: bones } };
  };
  wing('gabiru_wings', { k: 1, slope: 0.5 });
  wing('gabiru_wings_small', { k: 0.55, slope: 0.5 });
  wing('gabiru_wings_swept', { k: 1, slope: 1.0, turn: -6 });
})();
