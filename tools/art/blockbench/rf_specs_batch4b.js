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
    wmuzzle: [[0x6d6299, 0x514878, 0x3a3258, 0x252040], (x, y, w, h) => (rim(x, y, w, h) ? 3 : lit(x, y, w, h) < 0.25 ? 0 : lit(x, y, w, h) < 0.55 ? 1 : 2)],
    wnose: [[0x2e2a40, 0x1a1726, 0x0f0d17, 0x07060c], (x, y, w, h) => (x + y === 0 ? 0 : rim(x, y, w, h) ? 3 : lit(x, y, w, h) < 0.4 ? 1 : 2)],
    wruff: [[0xffffff, 0xe6ebf4, 0xbfc7d8, 0x8a93aa], (x, y, w, h, r) => {
      const u = lit(x, y, w, h);
      let i = x + y === 0 ? 0 : u < 0.5 ? 1 : u < 0.9 ? 2 : 1;
      if (y >= h - 1 && h > 2) i = 3;
      else if (i === 1 && r() < 0.2) i = 0;
      return i;
    }],
    wruff2: [[0xe6ebf4, 0xc7cedd, 0xa1a9bf, 0x7a8299], (x, y, w, h, r) => { const u = lit(x, y, w, h); let i = x + y === 0 ? 0 : u < 0.5 ? 1 : u < 0.9 ? 2 : 1; if (y >= h - 1 && h > 2) i = 3; else if (i === 1 && r() < 0.2) i = 0; return i; }],
    wruff3: [[0xc7cedd, 0xa1a9bf, 0x7a8299, 0x555c72], (x, y, w, h, r) => { const u = lit(x, y, w, h); let i = x + y === 0 ? 0 : u < 0.5 ? 1 : u < 0.9 ? 2 : 1; if (y >= h - 1 && h > 2) i = 3; else if (i === 1 && r() < 0.2) i = 0; return i; }],
    wivory: [[0xfaf6ea, 0xe0d8c2, 0xb0a68e, 0x786f5c], (x, y, w, h) => (x + y === 0 ? 0 : rim(x, y, w, h) ? 3 : lit(x, y, w, h) < 0.5 ? 1 : 2)],
    wgold: [[0xfff0b0, 0xebc85a, 0xb98f28, 0x76551a], (x, y, w, h) => (y >= h - 1 ? 2 : x === 0 ? 1 : 0)],
    wstarrim: [[0x7a65b8, 0x5f4f98, 0x44377a, 0x2e2456], (x, y) => (x + y === 0 ? 0 : 1)],
    wstarcore: [[0x2a2048, 0x1b1432, 0x120d24, 0x0a0716], (x, y) => (x + y === 0 ? 0 : 2)],
    weye: [[0xffffff, 0xcfe6ff, 0x9cc4f0, 0x5f8cc4], (x, y, w, h) => (y === h - 1 ? 1 : 0)],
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
  // a tuft of the mane: three overlapping slabs swept down and back, each row of the mane in its own shade (pale at the front, darker behind and under)
  const tuft = (x, y, z, dx, mat) => {
    // every tuft sweeps back and down at the same angle (about 27 degrees off the vertical), four overlapping shingles from a dark root to a pale tip
    const root = mat === 'wruff' ? 'wruff2' : 'wruff3';
    const mid = mat === 'wruff3' ? 'wruff3' : mat === 'wruff2' ? 'wruff2' : 'wruff';
    const tip = mat === 'wruff3' ? 'wruff2' : 'wruff';
    return [C(x - 2, y - 2, z, 4, 2, 3, root), C(x - 2 + dx * 0.4, y - 4, z + 1, 4, 2, 3, mid), C(x - 1.5 + dx * 0.8, y - 6, z + 2, 3, 2, 3, mid), C(x - 1 + dx * 1.2, y - 8, z + 3, 2, 2, 3, tip)];
  };
  // move a bone, its cubes and everything under it
  const shift = (bone, dy, dz) => {
    bone.o = [bone.o[0], bone.o[1] + dy, bone.o[2] + dz];
    bone.cubes.forEach((cu) => { cu.f = [cu.f[0], cu.f[1] + dy, cu.f[2] + dz]; });
    bone.kids.forEach((k) => shift(k, dy, dz));
    return bone;
  };
  const wolf = (name, horns) => {
    const clawLen = horns === 1 ? 1 : 3;
    // the dark star mark on the forehead: a diamond of a violet rim round a near-black core, five wide at its middle
    const widths = [1, 3, 5, 3, 1];
    const star = widths.flatMap((w, j) => Array.from({ length: w }, (_, i) => i - (w - 1) / 2).map((x) => {
      const core = (j === 1 || j === 3) ? x === 0 : j === 2 ? Math.abs(x) <= 1 : false;
      return C(x - 0.5, 20 + j, -17.5, 1, 1, 1, core ? 'wstarcore' : 'wstarrim');
    }));
    // the horn(s) grow out of the star as one swept shape: 3-wide base tapering to 2 then 1 px, leaning back 25° so the front shows a tip not a column
    const horn = (cx, spread) => B(horns === 1 ? 'horn' : cx < 0 ? 'horn_r' : 'horn_l', [cx, 24, -16.5], [
      C(cx - 1.5, 23, -17.8, 3, 2, 2, 'wgold'),
      C(cx - 1, 25, -17.5, 2, 2, 1, 'wgold'),
      C(cx - 0.5, 27, -17.2, 1, 3, 1, 'wgold')
    ], [], [-25, 0, spread]);
    const hornBones = horns === 1 ? [horn(0, 0)] : [horn(-1.2, 8), horn(1.2, -8)];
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
    // the mane in rows: cheeks, the nape, the withers, and a bib hanging from the chest; every row a shade darker than the one in front
    const cheek = sides((s) => tuft(s * 4.6, 22, -15, s * 0.6, 'wruff'));
    const nape = [-3.6, 0, 3.6].flatMap((x) => tuft(x, 24, -11.5, Math.sign(x) * 0.5, 'wruff'));
    const neckRow = [-4, 0, 4].flatMap((x) => tuft(x, 22, -7, Math.sign(x) * 0.6, 'wruff2'));
    const withers = [-4.4, -1.5, 1.5, 4.4].flatMap((x) => tuft(x, 19.5, -2.5, Math.sign(x) * 0.5, 'wruff3'));
    const bib = [-2.6, 0, 2.6].flatMap((x) => [C(x - 1.5, 11.5, -11.4, 3, 4, 2, 'wruff'), C(x - 1, 9, -11, 2, 3, 2, 'wruff2'), C(x - 0.5, 7.4, -10.6, 1, 2, 2, 'wruff3')]);
    RF.specs[name] = {
      name, kind: 'model', tex: [256, 128], tint: '#ffffff', held: { x: 0, y: 1, z: -0.5, rot: 0 },
      mounts: {
        root: [
          // deep chest, tucked waist, narrow hips; the mane sits on the shoulders, the bib hangs from the chest
          B('body', [0, 13, 0], [C(-4, 8.6, -9.4, 8, 8, 8, 'wfur'), C(-3, 9.8, -1.4, 6, 5, 5, 'wfur'), C(-3.5, 9.2, 3.6, 7, 6, 6, 'wfur'), ...withers, ...bib]),
          // the strike: the whole neck and head lunge from the chest; the howl lifts the head
          shift(B('strike', [0, 15, -7], [], [
            B('howl', [0, 16, -9], [], [
              B('neck', [0, 18, -10.5], [C(-3, 14.6, -11.6, 6, 5, 5, 'wfur'), C(-2.5, 17.6, -13.2, 5, 4, 4, 'wfur'), ...neckRow], [
                B('head', [0, 20, -12], [
                  // narrower skull with cheek fur planes; lighter muzzle bridge down the centre so the face is not a flat dark block
                  C(-2.5, 17.5, -17, 5, 8, 6, 'wfur'),
                  C(-3.5, 19, -16.9, 7, 5, 6, 'wfur'),
                  ...sides((s) => [M(s, 2.6, 18.3, -16.6, 2, 2, 4, 'wfur'),
                    M(s, 3.5, 17.5, -15.8, 2, 2, 3, 'wruff2'), M(s, 4.8, 17, -15.3, 2, 1, 2, 'wruff')]),
                  // lighter muzzle bridge: one shade up from wmuzzle so the nose bridge reads as a plane
                  C(-0.5, 18, -20, 1, 3, 3, 'wruff2'),
                  C(-2, 17.5, -20, 4, 3, 3, 'wmuzzle'), C(-1.5, 17.8, -22, 3, 2, 2, 'wmuzzle'), C(-1, 18.8, -23, 2, 1, 1, 'wnose'),
                  // bright almond eyes: 2×1 pale gold under a 1-px brow shadow, lifted one pixel above the ruff
                  ...sides((s) => [M(s, 1.5, 20.2, -17.6, 2, 1, 1, 'weye'), M(s, 1.5, 20.8, -17.6, 2, 1, 1, 'wfur')]),
                  ...star, ...cheek, ...nape], [
                  ...hornBones,
                  ...sides(s => [B('brow_' + (s < 0 ? 'r' : 'l'), [s * 2, 21.2, -17.9],
                    [M(s, 1.5, 21.7, -18, 3, 1, 2, 'wfur')], [], [0, 0, -s * 12])]),
                  B('howl_jaw', [0, 17.5, -16.4], [C(-1.5, 16.5, -21.5, 3, 1, 5, 'wmuzzle'),
                    ...sides((s) => [M(s, 1.0, 17.0, -21.2, 1, 1, 1, 'wivory'), M(s, 1.0, 17.0, -19.2, 1, 1, 1, 'wivory')])], [
                    B('held', [0, 16.6, -20.6], [], [], [0, 55, 0])]),
                  ...sides((s) => [B(s < 0 ? 'ear_r' : 'ear_l', [s * 2.6, 25.5, -13], [M(s, 1.4, 25.5, -13.6, 2, 3, 2, 'wfur'), M(s, 1.9, 28.5, -13.2, 1, 2, 1, 'wfur')])])])])])]), -4.5, -1.5),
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

  // ---- Gabiru's wings: dragon-like, built like a bat's (RF.batWing): a dark arm spar, finger ribs and one membrane plate swept back, in one grey ramp with a tint ----
  const grey = [0xf0f0f0, 0xcdcdcd, 0x9b9b9b, 0x696969];
  const wing = (name, cfg) => {
    RF.specs[name] = { name, kind: 'piece', tex: [128, 128], tint: '#80aaa0', mounts: { body: RF.batWing({ id: 'gw_' + name, ramp: grey, arm: 'gdark', rib: 'gdark', ...cfg }) } };
  };
  wing('gabiru_wings', { k: 1, turn: 26 });
  wing('gabiru_wings_small', { k: 0.55, turn: 38 });
  wing('gabiru_wings_swept', { k: 1, turn: 50 });})();
