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
  RF.materials.c4fd = (x, y, w, h) => { const c = [0xe6c8d2, 0xcba3b2, 0xa77c8c][x + y === 0 ? 0 : edge(x, y, w, h) ? 2 : 1]; return [0, 255, [c >> 16, (c >> 8) & 255, c & 255]]; };
  RF.materials.c4tip = ramp((x, y, w, h) => (edge(x, y, w, h) ? 1 : 0));
  // the gold at the tips of a harpy's feathers: a real colour (the piece's tint is near white, so it stays gold)
  const gold = [0xfff0a0, 0xf2cf58, 0xcfa032, 0x8d6a1c];
  RF.materials.c4gold = (x, y, w, h) => {
    const c = gold[x + y === 0 ? 0 : edge(x, y, w, h) ? 3 : y < h / 2 ? 1 : 2];
    return [0, 255, [c >> 16, (c >> 8) & 255, c & 255]];
  };
  const B = (n, o, cubes, kids, r) => ({ n, o, cubes: cubes || [], kids: kids || [], r });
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
  ears('goblin_ears_long', [[2, 4, 2], [2, 3, 2], [2, 3, 1], [2, 2, 1], [1, 1, 1]], 27);
  ears('goblin_ears_short', [[2, 3, 2], [2, 2, 2], [1, 1, 1]], 6);

  // ---- orc tusks: two from the lower jaw, standing up past the lip; a short pair (canon), long ones and boar tusks that curve out ----
  const tusks = (name, parts) => {
    // rooted at the mouth corners (x about 1 to 3 from the middle), each standing up and a little outward in front of the lip: a 2-px base tapering to a 1-px tip, 2 px deep so
    // it stands out of the face from the side; the base is the darkest shade, the tip the lightest
    const side = (s) => {
      let y = 24.0;
      let x = 0.8;
      const cubes = parts.map(([w, h, d, dx], i) => {
        const mat = i === 0 ? 'c4dark' : i === parts.length - 1 ? 'c4tip' : i === 1 ? 'c4mid' : 'c4light';
        const c = C(s * x - (s > 0 ? 0 : R(w)), y, -5.9, w, h, Math.max(2, d), mat);
        y += h;
        x += dx;
        return c;
      });
      return B(s < 0 ? 'tusk_r' : 'tusk_l', [s * 1.6, 24.2, -4.5], cubes);
    };
    RF.specs[name] = { name, kind: 'piece', tex: [32, 32], tint: '#ece4cc', mounts: { head: [side(-1), side(1)] } };
  };
  tusks('orc_tusks', [[2, 1, 2, 0.5], [1, 2, 2, 0.5], [1, 1, 2, 0]]);
  tusks('orc_tusks_long', [[2, 1, 2, 0.5], [1, 2, 2, 0.3], [1, 2, 2, 0.3], [1, 2, 2, 0.3], [1, 1, 2, 0]]);
  tusks('orc_tusks_boar', [[2, 1, 2, 0.5], [2, 1, 2, 0.6], [1, 1, 2, 0.8], [1, 1, 2, 0.8], [1, 1, 2, 0]]);
  // ---- harpy wings: one pair of large feathered wings, built like a bird's. The wing is one flat plate whose silhouette and feathers are painted in the texture (overlapping
  //      like shingles: a row of coverts along the arm, short tertials on the upper arm, secondaries hanging from the forearm, seven long primaries fanning from the wrist), with a
  //      real two-segment arm (shoulder, elbow, wrist) of cubes in front. White to pale pink in four shades lit from the top left; the outer primaries end in 3 px of gold.
  //      Painted, so the Colour row is hidden for them (PieceNames.PAINTED_PIECES). ----
  const FEATHER = [0xffffff, 0xfdeef2, 0xecd0da, 0xc7a3b2];
  const GOLD = [0xfff0a0, 0xf2cf58, 0xcfa032, 0x8d6a1c];
  const buildGrid = (cfg) => {
    const grid = Array.from({ length: cfg.W }, () => Array(cfg.H).fill(null));
    const feather = (x0, y0, ang, len, wd, base, goldLen) => {
      const ca = Math.cos((ang * Math.PI) / 180), sa = Math.sin((ang * Math.PI) / 180);
      for (let t = 0; t <= len; t += 0.5) {
        for (let k = -((wd - 1) >> 1); k <= wd >> 1; k++) {
          const ox = -sa * k, oy = ca * k;
          const px = Math.round(x0 + ca * t + ox), py = Math.round(y0 + sa * t + oy), row = cfg.vtop - py;
          if (px < 0 || px >= cfg.W || row < 0 || row >= cfg.H) continue;
          const dark = ox * -1 + oy * 1 < -0.01 ? 1 : 0;
          grid[px][row] = { i: Math.min(3, base + dark + (t > len - 1 ? 1 : 0)), gold: t > len - goldLen };
        }
      }
    };
    const [sh, el, wr] = cfg.arm;
    const along = (a, b, t) => [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t];
    // flight feathers behind, then the shorter rows over them
    cfg.prim.forEach(([ang, len], i) => {
      feather(wr[0], wr[1], ang, len - 2, 5, i % 2, i < 4 ? 2 : 0);
      feather(wr[0], wr[1], ang, len, 2, i % 2, i < 4 ? 3 : 0);
    });
    for (let i = 0; i < cfg.sec; i++) {
      const p = along(el, wr, i / (cfg.sec - 1));
      feather(p[0], p[1], cfg.secAngle - i * 2, cfg.secLen - i, 3, 1 + (i % 2), 0);
    }
    for (let i = 0; i < 3; i++) {
      const p = along(sh, el, (i + 0.5) / 3);
      feather(p[0], p[1], cfg.secAngle + 8, cfg.tertLen, 3, 2, 0);
    }
    for (let i = 0; i < cfg.cov; i++) {
      const p = i < cfg.cov / 2 ? along(sh, el, (i + 0.5) / (cfg.cov / 2)) : along(el, wr, (i - cfg.cov / 2 + 0.5) / (cfg.cov / 2));
      feather(p[0], p[1] - 1, cfg.secAngle, cfg.covLen, 3, 0, 0);
    }
    return grid;
  };
  const harpyWings = (name, cfg) => {
    const grid = buildGrid(cfg);
    const make = (flip) => (x, y, w, h, r, face) => {
      if (face !== 'front' && face !== 'back') return [0, 0, [0, 0, 0]];
      const u = (face === 'back') !== flip ? w - 1 - x : x;
      const px = grid[u] && grid[u][y];
      if (!px) return [0, 0, [0, 0, 0]];
      const col = px.gold ? GOLD[px.i] : FEATHER[px.i];
      return [0, 255, [col >> 16, (col >> 8) & 255, col & 255]];
    };
    RF.materials['hw_' + name + '_l'] = make(false);
    RF.materials['hw_' + name + '_r'] = make(true);
    const bones = [-1, 1].map((s) => {
      const side = s < 0 ? 'r' : 'l';
      const xOf = (u) => (s > 0 ? 2 + u : -3 - u);
      const cubes = [{ f: [s > 0 ? 2 : -2 - cfg.W, cfg.y0 + cfg.vtop - cfg.H + 1, 3], s: [cfg.W, cfg.H, 1], mat: 'hw_' + name + (s > 0 ? '_l' : '_r') }];
      const [sh, el, wr] = cfg.arm;
      const seg = (a, b) => {
        const n = Math.max(Math.abs(b[0] - a[0]), Math.abs(b[1] - a[1]));
        for (let i = 0; i <= n; i++) {
          const p = n === 0 ? a : [Math.round(a[0] + ((b[0] - a[0]) * i) / n), Math.round(a[1] + ((b[1] - a[1]) * i) / n)];
          cubes.push({ f: [xOf(p[0]), cfg.y0 + p[1] - 1, 2], s: [1, 2, 2], mat: 'c4fd' });
        }
      };
      seg(sh, el);
      seg(el, wr);
      // Stagger the overlapping coverts in depth, leaving the painted flight tips exposed.
      const coverts = [];
      for (let i = 0; i < cfg.cov; i++) {
        const t = (i + 0.5) / cfg.cov;
        const x = 2 + wr[0] * t, y = cfg.y0 + (t < 0.5 ? sh[1] + (el[1] - sh[1]) * 2 * t : el[1] + (wr[1] - el[1]) * (2 * t - 1));
        const length = cfg.covLen + i % 3;
        const z = 2.4 + (i % 2) * 0.3;
        coverts.push(B('covert_' + side + i, [s * x, y, 3], [
          C(s * x - 1, y - length, z, 2, length, 2, 'hw_' + name + (s > 0 ? '_l' : '_r')),
          C(s * x - 0.5, y - length - 1, z + 0.1, 1, 2, 2, 'hw_' + name + (s > 0 ? '_l' : '_r'))
        ], [], [0, 0, -s * (10 + t * 24)]));
      }
      return B('wing_' + side, [2 * s, cfg.y0, 3], cubes, coverts, [0, s * cfg.turn, s * cfg.lift]);
    });
    RF.specs[name] = { name, kind: 'piece', tex: [128, 128], tint: '#ffffff', mounts: { body: bones } };
  };
  const spread = { W: 29, H: 18, vtop: 9, y0: 22, arm: [[0, 1], [5, 6], [11, 5]], prim: [[12, 17], [-1, 18], [-14, 18], [-27, 17], [-40, 15], [-53, 13], [-66, 11]], sec: 6, secAngle: -78, secLen: 10, tertLen: 6, cov: 8, covLen: 4, turn: 22, lift: 6 };
  harpyWings('harpy_wings', spread);
  harpyWings('harpy_wings_folded', { W: 12, H: 20, vtop: 3, y0: 22, arm: [[0, 1], [2, -2], [4, -6]], prim: [[-80, 13], [-86, 14], [-92, 14], [-98, 13], [-104, 12], [-110, 10], [-116, 8]], sec: 5, secAngle: -88, secLen: 10, tertLen: 6, cov: 6, covLen: 4, turn: 4, lift: 0 });
  harpyWings('harpy_wings_raised', { ...spread, turn: 10, lift: -62 });
  // ---- harpy talons: three forward toes and a rear claw on each foot, in a pale horn colour; a long raptor pair and a hooked pair as alternatives ----
  const talons = (name, toes, rear, hook) => {
    const foot = (s) => {
      const x0 = s < 0 ? -3.9 : -0.1;
      const cubes = [];
      toes.forEach(([dx, len], i) => {
        cubes.push(C(x0 + 1.5 + dx, 0, -3, 1, 1, 1, 'c4dark'));
        cubes.push(C(x0 + 1.5 + dx, 0, -3 - len, 1, 1, len, 'c4mid'));
        cubes.push(C(x0 + 1.5 + dx, hook ? -0 : 0, -4 - len, 1, 1, 1, 'c4tip'));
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
