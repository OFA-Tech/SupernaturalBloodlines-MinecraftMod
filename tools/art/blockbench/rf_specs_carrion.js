// Carrion Beastfolk Royal Beast Form (docs/art/canon/carrion-beastfolk.md owner-supplied references 2026-12-12):
// eagle wings (dark brown-black flight feathers, white/cream coverts), tiger-stripe face marks, white fur ruff,
// gold circlet with gem (optional). Body stays humanoid; no ears, no tail, no hair, no mane.
// Wings follow the 4C harpy fix discipline: two-segment arm, coverts, overlapping primaries/secondaries painted
// as shingles on one plate per wing, but with real cube depth from the side (not a flat fan).
// Face marks are FACE_PAINTED (no geometry); fur ruff mounts on the body; circlet mounts on the head.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const B = (n, o, cubes, kids, r) => ({ n, o, cubes: cubes || [], kids: kids || [], r });
  const R = (n) => Math.max(1, Math.round(n));
  const C = (x, y, z, w, h, d, mat) => ({ f: [x, y, z], s: [R(w), R(h), R(d)], mat });

  // ---- Eagle wings: dark brown-black flight feathers with white/cream coverts along the top edge ----
  // Four-shade ramp lit from top-left: highlight=#e8dcc8 (cream covert), light=#8b7355 (warm mid-brown),
  // base=#4a3728 (dark brown flight feather), shade=#1a1210 (near-black quill/edge). No pure black.
  const FEATHER = [0xe8dcc8, 0x8b7355, 0x4a3728, 0x1a1210];
  const buildGrid = (cfg) => {
    const grid = Array.from({ length: cfg.W }, () => Array(cfg.H).fill(null));
    const feather = (x0, y0, ang, len, wd, baseIdx, isCovert) => {
      const ca = Math.cos((ang * Math.PI) / 180), sa = Math.sin((ang * Math.PI) / 180);
      for (let t = 0; t <= len; t += 0.5) {
        for (let k = -((wd - 1) >> 1); k <= wd >> 1; k++) {
          const ox = -sa * k, oy = ca * k;
          const px = Math.round(x0 + ca * t + ox), py = Math.round(y0 + sa * t + oy);
          const row = cfg.vtop - py;
          if (px < 0 || px >= cfg.W || row < 0 || row >= cfg.H) continue;
          const dark = ox * -1 + oy * 1 < -0.01 ? 1 : 0;
          // coverts use indices 0-1 (cream/light); flight feathers use 1-3 (mid/dark/shade)
          const i = isCovert ? Math.min(1, baseIdx + dark) : Math.min(3, baseIdx + dark + (t > len - 1 ? 1 : 0));
          grid[px][row] = { i };
        }
      }
    };
    const [sh, el, wr] = cfg.arm;
    const along = (a, b, t) => [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t];
    // flight feathers behind, then shorter rows over them
    cfg.prim.forEach(([ang, len], i) => feather(wr[0], wr[1], ang, len, 3, 2, false));
    for (let i = 0; i < cfg.sec; i++) {
      const p = along(el, wr, i / (cfg.sec - 1));
      feather(p[0], p[1], cfg.secAngle - i * 2, cfg.secLen - i, 3, 2, false);
    }
    for (let i = 0; i < 3; i++) {
      const p = along(sh, el, (i + 0.5) / 3);
      feather(p[0], p[1], cfg.secAngle + 8, cfg.tertLen, 3, 2, false);
    }
    // coverts along the arm: cream/white, shorter
    for (let i = 0; i < cfg.cov; i++) {
      const p = i < cfg.cov / 2 ? along(sh, el, (i + 0.5) / (cfg.cov / 2)) : along(el, wr, (i - cfg.cov / 2 + 0.5) / (cfg.cov / 2));
      feather(p[0], p[1] - 1, cfg.secAngle, cfg.covLen, 3, 0, true);
    }
    return grid;
  };
  const eagleWings = (name, cfg) => {
    const grid = buildGrid(cfg);
    const make = (flip) => (x, y, w, h, r, face) => {
      if (face !== 'front' && face !== 'back') return [0, 0, [0, 0, 0]];
      const u = (face === 'back') !== flip ? w - 1 - x : x;
      const px = grid[u] && grid[u][y];
      if (!px) return [0, 0, [0, 0, 0]];
      const col = FEATHER[px.i];
      return [0, 255, [col >> 16, (col >> 8) & 255, col & 255]];
    };
    RF.materials['ew_' + name + '_l'] = make(false);
    RF.materials['ew_' + name + '_r'] = make(true);
    // arm material: dark brown bone
    RF.materials.ew_arm = (x, y, w, h) => {
      const c = [0x6b5540, 0x4a3728, 0x2d1f18, 0x1a1210];
      const edge = x === 0 || y === 0 || x === w - 1 || y === h - 1;
      const i = edge ? 3 : (x + y) % 3 === 0 ? 0 : 1;
      const v = c[i];
      return [0, 255, [v >> 16, (v >> 8) & 255, v & 255]];
    };
    const bones = [-1, 1].map((s) => {
      const side = s < 0 ? 'r' : 'l';
      const xOf = (u) => (s > 0 ? 2 + u : -3 - u);
      const cubes = [{ f: [s > 0 ? 2 : -2 - cfg.W, cfg.y0 + cfg.vtop - cfg.H + 1, 3], s: [cfg.W, cfg.H, 1], mat: 'ew_' + name + (s > 0 ? '_l' : '_r') }];
      const [sh, el, wr] = cfg.arm;
      const seg = (a, b) => {
        const n = Math.max(Math.abs(b[0] - a[0]), Math.abs(b[1] - a[1]));
        for (let i = 0; i <= n; i++) {
          const p = n === 0 ? a : [Math.round(a[0] + ((b[0] - a[0]) * i) / n), Math.round(a[1] + ((b[1] - a[1]) * i) / n)];
          cubes.push({ f: [xOf(p[0]), cfg.y0 + p[1] - 1, 2], s: [1, 2, 2], mat: 'ew_arm' });
        }
      };
      seg(sh, el);
      seg(el, wr);
      return B('wing_' + side, [2 * s, cfg.y0, 3], cubes, [], [0, s * cfg.turn, s * cfg.lift]);
    });
    RF.specs[name] = { name, kind: 'piece', tex: [128, 128], tint: '#ffffff', mounts: { body: bones } };
  };
  // spread: large eagle wings, arms held back ~20° and slightly raised
  const spread = { W: 30, H: 20, vtop: 10, y0: 22, arm: [[0, 1], [6, 7], [13, 5]], prim: [[10, 19], [-2, 20], [-14, 20], [-26, 19], [-38, 17], [-50, 15], [-62, 13]], sec: 7, secAngle: -76, secLen: 12, tertLen: 7, cov: 10, covLen: 5, turn: 20, lift: 8 };
  eagleWings('carrion_wings', spread);
  eagleWings('carrion_wings_folded', { W: 13, H: 22, vtop: 3, y0: 22, arm: [[0, 1], [2, -2], [4, -7]], prim: [[-78, 15], [-84, 16], [-90, 16], [-96, 15], [-102, 14], [-108, 12], [-114, 10]], sec: 6, secAngle: -86, secLen: 12, tertLen: 7, cov: 8, covLen: 5, turn: 4, lift: 0 });
  eagleWings('carrion_wings_raised', { ...spread, turn: 12, lift: 50 });

  // ---- Fur ruff: white fur over shoulders and upper arms ----
  // A collar of fur cubes wrapping around the neck/shoulders area. Mounted on the body.
  // White fur ramp: highlight=#ffffff, light=#e8e4dc, base=#d0c8bc, shade=#b0a898
  const FUR = [0xffffff, 0xe8e4dc, 0xd0c8bc, 0xb0a898];
  RF.materials.carrion_fur = (x, y, w, h, r) => {
    const edge = x === 0 || y === 0 || x === w - 1 || y === h - 1;
    const noise = ((x * 7 + y * 13) % 11) < 4;
    const i = edge ? 3 : noise ? 2 : (x + y) % 5 === 0 ? 0 : 1;
    const c = FUR[i];
    return [0, 255, [c >> 16, (c >> 8) & 255, c & 255]];
  };
  // The ruff wraps around the upper body: front, sides and back of the shoulders.
  // Built as a ring of small cubes at shoulder height, wider at the front and narrower at the back.
  const ruffCubes = [];
  // front arc: wider, more prominent
  for (let x = -5; x <= 5; x++) {
    const depth = Math.abs(x) <= 2 ? 3 : 2;
    const h = Math.abs(x) <= 2 ? 3 : 2;
    ruffCubes.push(C(x, 20, -4 - depth / 2, 1, h, depth, 'carrion_fur'));
  }
  // sides
  for (let z = -3; z <= 2; z++) {
    ruffCubes.push(C(-6, 20, z, 1, 2, 1, 'carrion_fur'));
    ruffCubes.push(C(5, 20, z, 1, 2, 1, 'carrion_fur'));
  }
  // back arc: thinner
  for (let x = -4; x <= 4; x++) {
    ruffCubes.push(C(x, 20, 3, 1, 2, 1, 'carrion_fur'));
  }
  // upper arm tufts
  for (let y = 18; y <= 20; y++) {
    ruffCubes.push(C(-6, y, -1, 1, 1, 2, 'carrion_fur'));
    ruffCubes.push(C(5, y, -1, 1, 1, 2, 'carrion_fur'));
  }
  RF.specs.carrion_ruff = { name: 'carrion_ruff', kind: 'piece', tex: [64, 32], tint: '#ffffff', mounts: { body: [B('ruff', [0, 0, 0], ruffCubes)] } };
  // alternative: smaller ruff (just the front collar)
  const ruffSmallCubes = [];
  for (let x = -4; x <= 4; x++) {
    const depth = Math.abs(x) <= 2 ? 2 : 1;
    ruffSmallCubes.push(C(x, 20, -4 - depth / 2, 1, 2, depth, 'carrion_fur'));
  }
  RF.specs.carrion_ruff_small = { name: 'carrion_ruff_small', kind: 'piece', tex: [64, 32], tint: '#ffffff', mounts: { body: [B('ruff', [0, 0, 0], ruffSmallCubes)] } };
  // alternative: none is handled by the gallery's None tile

  // ---- Gold circlet with gem ----
  // A thin gold band around the forehead with a small gem at the centre. Mounted on the head, onTop.
  // Gold ramp: highlight=#fff4b0, light=#e8c840, base=#c8a020, shade=#8a6810
  const GOLD = [0xfff4b0, 0xe8c840, 0xc8a020, 0x8a6810];
  RF.materials.carrion_gold = (x, y, w, h) => {
    const edge = x === 0 || y === 0 || x === w - 1 || y === h - 1;
    const i = edge ? 3 : (x + y) % 4 === 0 ? 0 : (x + y) % 3 === 0 ? 1 : 2;
    const c = GOLD[i];
    return [0, 255, [c >> 16, (c >> 8) & 255, c & 255]];
  };
  // Gem: small red stone at the centre front
  RF.materials.carrion_gem = (x, y, w, h) => {
    const cx = (w - 1) / 2, cy = (h - 1) / 2;
    const d = Math.hypot(x - cx, y - cy) / Math.max(1, Math.hypot(cx, cy));
    // red gem: highlight=#ff8080, base=#cc2020, shade=#801010
    const c = d < 0.3 ? [0xff, 0x80, 0x80] : d < 0.6 ? [0xcc, 0x20, 0x20] : [0x80, 0x10, 0x10];
    return [0, 255, c];
  };
  const circletCubes = [];
  // band across the forehead
  for (let x = -4; x <= 4; x++) {
    circletCubes.push(C(x, 28, -5, 1, 1, 1, 'carrion_gold'));
  }
  // sides wrapping back
  for (let z = -4; z <= 3; z++) {
    circletCubes.push(C(-5, 28, z, 1, 1, 1, 'carrion_gold'));
    circletCubes.push(C(4, 28, z, 1, 1, 1, 'carrion_gold'));
  }
  // back
  for (let x = -4; x <= 3; x++) {
    circletCubes.push(C(x, 28, 4, 1, 1, 1, 'carrion_gold'));
  }
  // gem at centre front
  circletCubes.push(C(-1, 28, -6, 2, 2, 1, 'carrion_gem'));
  RF.specs.carrion_circlet = { name: 'carrion_circlet', kind: 'piece', tex: [32, 32], tint: '#ffffff', mounts: { head: [B('circlet', [0, 0, 0], circletCubes)] } };
  // alternative: plain band without gem
  const bandCubes = [];
  for (let x = -4; x <= 4; x++) bandCubes.push(C(x, 28, -5, 1, 1, 1, 'carrion_gold'));
  for (let z = -4; z <= 3; z++) { bandCubes.push(C(-5, 28, z, 1, 1, 1, 'carrion_gold')); bandCubes.push(C(4, 28, z, 1, 1, 1, 'carrion_gold')); }
  for (let x = -4; x <= 3; x++) bandCubes.push(C(x, 28, 4, 1, 1, 1, 'carrion_gold'));
  RF.specs.carrion_band = { name: 'carrion_band', kind: 'piece', tex: [32, 32], tint: '#ffffff', mounts: { head: [B('band', [0, 0, 0], bandCubes)] } };
})();