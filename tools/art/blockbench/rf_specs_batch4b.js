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
    wmuzzle: [[0x8f86bf, 0x6d6299, 0x514878, 0x3a3258], (x, y, w, h) => (rim(x, y, w, h) ? 3 : lit(x, y, w, h) < 0.25 ? 0 : lit(x, y, w, h) < 0.55 ? 1 : 2)],
    wbridge: [[0xb3aadb, 0x948bc4, 0x7369a3, 0x514878], (x, y, w, h) => (x + y === 0 ? 0 : rim(x, y, w, h) ? 2 : 1)],
    // the cheek planes catch the purplish sheen of the coat
    wcheek: [[0x5d4f94, 0x463a72, 0x2e2650, 0x1a1626], (x, y, w, h) => (x + y === 0 ? 0 : rim(x, y, w, h) ? 3 : lit(x, y, w, h) < 0.45 ? 1 : 2)],
    wbrow: [[0x1b1432, 0x120d24, 0x0a0716, 0x05040c], (x, y) => (x + y === 0 ? 0 : 1)],
    // the horn: bright gold on the faces that face forward and up, a warm mid gold on the sides, the darkest only on the lower edge
    whorn: [[0xfff3c0, 0xf5d670, 0xd9a93c, 0xa47a22], (x, y, w, h) => (y >= h - 1 && h > 1 ? 2 : x + y === 0 ? 0 : x === w - 1 && w > 1 ? 2 : 1)],
    whorntip: [[0xfffbe6, 0xfff3c0, 0xf5d670, 0xd9a93c], (x, y) => (x + y === 0 ? 0 : 1)],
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
    weye: [[0xffffff, 0xbfe6ff, 0x8cc8f5, 0x5f8cc4], (x) => (x === 0 ? 0 : 1)],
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
    // the dark star mark on the forehead, between and above the eyes: a small diamond, a violet rim round a near-black core
    const widths = [1, 3, 1];
    const star = widths.flatMap((w, j) => Array.from({ length: w }, (_, i) => i - (w - 1) / 2).map((x) => {
      const core = j === 1 && x === 0;
      return C(x - 0.5, 22.5 + j, -17.4, 1, 1, 1, core ? 'wstarcore' : 'wstarrim');
    }));
    // each horn is one tapered shape rooted in the star, sweeping up and back (3 → 2 → 1 → 1 wide); the star wolf's two lean apart in a V with a gap between their roots
    const horn = (cx, lean) => {
      const segs = [[3, 2, 2, 0, 25.3, -17.4], [2, 2, 2, lean * 0.7, 26.9, -16.5], [1, 2, 2, lean * 1.3, 28.4, -15.3], [1, 1, 2, lean * 1.7, 29.8, -13.9]];
      return B(horns === 1 ? 'horn' : cx < 0 ? 'horn_r' : 'horn_l', [cx, 25.5, -16.5],
        segs.map(([w, h, d, dx, y, z], i) => C(cx + dx - (horns === 1 ? w : Math.min(w, 2)) / 2, y, z, horns === 1 ? w : Math.min(w, 2), h, d, i === 3 ? 'whorntip' : 'whorn')));
    };
    const hornBones = horns === 1 ? [horn(0, 0)] : [horn(-1.6, -1), horn(1.6, 1)];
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
                  // a narrow skull (6 wide), the sheen-lit cheek planes turned out from it, a pale violet muzzle with a lighter bridge
                  C(-3, 17.5, -17, 6, 8, 6, 'wfur'),
                  ...sides((s) => [M(s, 3.5, 17.5, -15.8, 2, 2, 3, 'wruff2'), M(s, 4.8, 17, -15.3, 2, 1, 2, 'wruff')]),
                  C(-2, 17.5, -20, 4, 3, 3, 'wmuzzle'), C(-1.5, 17.8, -22, 3, 2, 2, 'wmuzzle'), C(-1, 18.8, -23, 2, 1, 1, 'wnose'),
                  C(-0.5, 19.6, -21.6, 1, 1, 2, 'wbridge'), C(-1, 20.5, -19.8, 2, 1, 3, 'wbridge'),
                  // bright almond eyes in a dark brow band, as the stage 6 wolves: 2x1 with the inner end lit and one more pixel at the outer top, proud of the face
                  ...sides((s) => [M(s, 1, 20.8, -17.4, 2, 1, 1, 'weye'), M(s, 1, 21.8, -17.3, 2, 1, 1, 'wbrow')]),
                  ...star, ...cheek, ...nape], [
                  ...hornBones,
                  ...sides((s) => [B('cheek_' + (s < 0 ? 'r' : 'l'), [s * 3, 18.5, -15], [M(s, 3, 17.5, -16.6, 2, 2, 3, 'wcheek')], [], [0, -s * 18, 0])]),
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
