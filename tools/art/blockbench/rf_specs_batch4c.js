// Batch 4C (docs/art/canon/RECHECK.md "Safe to build"): goblin ears (Rigurd, Gobta: pointed ears in Goblin and Hobgoblin), orc tusks (Geld and the orc line: tusks, no horns),
// harpy wings and talons (Frey: one pair of large feathered wings, white with a pale pink tint and gold at the tips; taloned feet). Pieces are one neutral grey ramp
// with the colour as the spec's tint (style guide rule 2), light from the top left, whole-pixel cubes.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const grey = [0xf0f0f0, 0xcdcdcd, 0x9b9b9b, 0x696969];
  const ramp = (pick) => (x, y, w, h) => {
    const c = grey[pick(x, y, w, h)];
    return [0, 255, [c >> 16, (c >> 8) & 255, c & 255]];
  };
  const edge = (x, y, w, h) => (x === w - 1 && w > 2) || (y === h - 1 && h > 2);
  RF.materials.c4light = ramp((x, y, w, h) => (x + y === 0 ? 0 : edge(x, y, w, h) ? 2 : 1));
  RF.materials.c4mid = ramp((x, y, w, h) => (x + y === 0 ? 1 : edge(x, y, w, h) ? 3 : 2));
  RF.materials.c4dark = ramp((x, y, w, h) => (x + y === 0 ? 2 : 3));
  RF.materials.c4tip = ramp((x, y, w, h) => (edge(x, y, w, h) ? 1 : 0));
  // the gold at the tips of a harpy's feathers: a real colour (the piece's tint is near white, so it stays gold)
  const gold = [0xfff0a0, 0xf2cf58, 0xcfa032, 0x8d6a1c];
  RF.materials.c4gold = (x, y, w, h) => {
    const c = gold[x + y === 0 ? 0 : edge(x, y, w, h) ? 3 : y < h / 2 ? 1 : 2];
    return [0, 255, [c >> 16, (c >> 8) & 255, c & 255]];
  };
  // feather ramps: white with a pale pink tint, a pink-grey shadow; a feather is 2 px wide so its left pixel is the lit one and its right the shaded one (a quill between them)
  const featherRamp = (cols) => (x, y, w, h) => {
    const i = y >= h - 1 && h > 3 ? 3 : x === 0 ? (y < 2 ? 0 : 1) : (y % 5 === 4 ? 3 : 2);
    const c = cols[i];
    return [0, 255, [c >> 16, (c >> 8) & 255, c & 255]];
  };
  RF.materials.c4fw = featherRamp([0xffffff, 0xfdf0f3, 0xf0d6de, 0xcfaeba]);
  RF.materials.c4fm = featherRamp([0xfdf0f3, 0xf0d6de, 0xdcb9c6, 0xb7919f]);
  RF.materials.c4fd = featherRamp([0xf0d6de, 0xdcb9c6, 0xc59dac, 0x9d7886]);  const B = (n, o, cubes, kids, r) => ({ n, o, cubes: cubes || [], kids: kids || [], r });
  const R = (n) => Math.max(1, Math.round(n));
  const C = (x, y, z, w, h, d, mat) => ({ f: [x, y, z], s: [R(w), R(h), R(d)], mat });

  // ---- goblin ears: pointed, sticking out of the sides of the head and tilted up; short, canon (medium) and long swept ones ----
  const ears = (name, segs, tilt) => {
    const side = (s) => {
      const cubes = segs.map(([len, h, d], i) => {
        const x0 = 4 + segs.slice(0, i).reduce((a, g) => a + g[0], 0);
        return C(s > 0 ? x0 : -x0 - len, 28 - h / 2, -d / 2, len, h, d, i === 0 ? 'c4mid' : i === segs.length - 1 ? 'c4tip' : 'c4light');
      });
      return B(s < 0 ? 'ear_r' : 'ear_l', [s * 4, 28, 0], cubes, [], [0, 0, s * -tilt]);
    };
    RF.specs[name] = { name, kind: 'piece', tex: [64, 32], tint: '#78a468', mounts: { head: [side(-1), side(1)] } };
  };
  ears('goblin_ears', [[2, 4, 2], [2, 3, 2], [2, 2, 1], [1, 1, 1]], 20);
  ears('goblin_ears_long', [[2, 4, 2], [2, 3, 2], [2, 3, 1], [2, 2, 1], [2, 2, 1], [1, 1, 1]], 32);
  ears('goblin_ears_short', [[2, 3, 2], [2, 2, 2], [1, 1, 1]], 6);

  // ---- orc tusks: two from the lower jaw, standing up past the lip; a short pair (canon), long ones and boar tusks that curve out ----
  const tusks = (name, parts) => {
    const side = (s) => {
      let y = 24.6;
      let x = 1.6;
      const cubes = parts.map(([w, h, d, dx], i) => {
        const c = C(s * x - (s > 0 ? 0 : R(w)) + (s > 0 ? 0 : 0), y, -5.9, w, h, Math.max(2, d), i === parts.length - 1 ? 'c4tip' : i === 0 ? 'c4dark' : i === 1 ? 'c4mid' : 'c4light');
        y += h;
        x += dx;
        return c;
      });
      return B(s < 0 ? 'tusk_r' : 'tusk_l', [s * 1.6, 24.2, -4.5], cubes);
    };
    RF.specs[name] = { name, kind: 'piece', tex: [32, 32], tint: '#ece4cc', mounts: { head: [side(-1), side(1)] } };
  };
  tusks('orc_tusks', [[1, 2, 2, 0], [1, 1, 2, 0], [1, 1, 2, 0]]);
  tusks('orc_tusks_long', [[1, 2, 2, 0], [1, 2, 2, 0], [1, 1, 2, 0.4], [1, 1, 2, 0.4]]);
  tusks('orc_tusks_boar', [[2, 1, 1, 0], [1, 1, 1, 1], [1, 1, 1, 1], [1, 1, 1, 0.5]]);

  // ---- harpy wings: one pair of large feathered wings, built like a bird's: a bone arm rising from the shoulder to the wrist, then three rows of feathers hanging from it, each
  //      a 2-px-wide blade in its own bone, longer and more fanned towards the tip; the outer primaries end in gold. Rows overlap front to back (coverts, secondaries,
  //      primaries). `lift` raises the whole wing, `drop` narrows the fan for the folded pair. ----
  const featherBone = (id, s, x, y, z, len, ang, mat, tip) => {
    const cubes = [C(s > 0 ? x : x - 2, y - len, z, 2, len, 1, mat)];
    if (tip) cubes.push(C(s > 0 ? x : x - 2, y - len - 4, z, 2, 4, 1, tip));
    return B(id, [x, y, z], cubes, [], [0, 0, s * ang]);
  };
  const harpyWings = (name, cfg) => {
    const bones = [-1, 1].map((s) => {
      const side = s < 0 ? 'r' : 'l';
      const kids = [];
      const n = cfg.cols;
      for (let i = 0; i < n; i++) {
        const t = i / (n - 1);
        const x = 3 + Math.round(t * cfg.span);
        const armY = cfg.y0 + Math.round(t * cfg.rise);
        const ang = cfg.fan0 + t * (cfg.fan1 - cfg.fan0);
        const len = Math.round(cfg.len0 + t * (cfg.len1 - cfg.len0));
        const outer = t > 0.3;
        kids.push(featherBone('fp_' + side + i, s, s * x, armY, 3.9, len, ang, 'c4fw', outer ? 'c4gold' : null));
        kids.push(featherBone('fs_' + side + i, s, s * x, armY, 2.9, Math.round(len * 0.78), ang * 0.8, 'c4fm', null));
        if (i < n - 2) kids.push(featherBone('fc_' + side + i, s, s * x, armY, 1.9, Math.round(len * 0.5), ang * 0.6, 'c4fd', null));
      }
      const arm = [];
      for (let i = 0; i <= cfg.span; i++) arm.push(C(s > 0 ? 2 + i : -3 - i, cfg.y0 + Math.round((i / cfg.span) * cfg.rise), 2, 1, 2, 3, 'c4fd'));
      return B('wing_' + side, [2 * s, cfg.y0, 3], arm, kids, [0, s * cfg.turn, s * cfg.lift]);
    });
    RF.specs[name] = { name, kind: 'piece', tex: [128, 128], tint: '#ffffff', mounts: { body: bones } };
  };
  harpyWings('harpy_wings', { y0: 22, cols: 9, span: 16, rise: 4, len0: 11, len1: 22, fan0: 8, fan1: 58, turn: 18, lift: 14 });
  harpyWings('harpy_wings_folded', { y0: 22, cols: 7, span: 8, rise: 3, len0: 10, len1: 15, fan0: 2, fan1: 10, turn: 6, lift: 0 });
  harpyWings('harpy_wings_raised', { y0: 22, cols: 9, span: 14, rise: 5, len0: 10, len1: 20, fan0: 6, fan1: 40, turn: 12, lift: 58 });
  // ---- harpy talons: three forward toes and a rear claw on each foot, in a pale horn colour; a long raptor pair and a hooked pair as alternatives ----
  const talons = (name, toes, rear, hook) => {
    const foot = (s) => {
      const x0 = s < 0 ? -3.9 : -0.1;
      const cubes = [];
      toes.forEach(([dx, len], i) => {
        cubes.push(C(x0 + 1.5 + dx, 0, -2 - len, 1, 1, len, 'c4mid'));
        cubes.push(C(x0 + 1.5 + dx, hook ? -0 : 0, -2 - len - 1, 1, 1, 1, 'c4tip'));
      });
      cubes.push(C(x0 + 1.5, 1, 2, 1, 1, rear, 'c4light'));
      cubes.push(C(x0 + 1.5, 0, 2 + rear, 1, 1, 1, 'c4dark'));
      return B(s < 0 ? 'talons_r' : 'talons_l', [s < 0 ? -1.9 : 1.9, 12, 0], cubes);
    };
    RF.specs[name] = { name, kind: 'piece', tex: [64, 32], tint: '#d9c9a8', mounts: { right_leg: [foot(-1)], left_leg: [foot(1)] } };
  };
  talons('harpy_talons', [[-1, 3], [0, 4], [1, 3]], 2);
  talons('harpy_talons_long', [[-1, 5], [0, 6], [1, 5]], 3);
  talons('harpy_talons_hooked', [[-1, 2], [0, 3], [1, 2]], 2, true);
})();
