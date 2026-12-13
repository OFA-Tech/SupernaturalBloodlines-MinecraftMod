// Carrion Beastfolk Royal Beast Form (docs/art/canon/carrion-beastfolk.md owner-supplied references 2026-12-12):
// eagle wings (dark brown-black flight feathers, white/cream coverts along the top edge), tiger-stripe face marks, white fur ruff over the
// shoulders and upper arms, gold circlet with a gem. Body stays humanoid; no ears, no tail, no hair, no mane.
// Wings: painted in real colours (PieceNames.PAINTED_PIECES), a flight-feather plate between two covert plates so the leading edge has depth from the side.
// Ruff and band: grey ramps with their colour in the tint. Circlet: painted (gold and a red gem). Face marks are FaceMask (no geometry).
// Build without the app: node tools/art/blockbench/rf_offline.js carrion_wings carrion_wings_folded carrion_wings_raised carrion_ruff carrion_ruff_small carrion_circlet carrion_band
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const B = (n, o, cubes, kids, r) => ({ n, o, cubes: cubes || [], kids: kids || [], r });
  const R = (n) => Math.max(1, Math.round(n));
  const C = (x, y, z, w, h, d, mat) => ({ f: [x, y, z], s: [R(w), R(h), R(d)], mat });
  const rgb = (c) => [c >> 16, (c >> 8) & 255, c & 255];

  // ---- Eagle wings ----
  // four-shade ramps lit from the top left (highlight, light, base, shade), no pure black
  const COVERT = [0xf6f0e2, 0xe4d9bf, 0xc7b794, 0x8f7c5c];
  const FLIGHT = [0x7c5c40, 0x56412e, 0x3a2a1e, 0x1f1711];
  // a polyline [[u, row], ...] read at column u
  const at = (pts, u) => {
    for (let i = 0; i + 1 < pts.length; i++) {
      const [u0, v0] = pts[i], [u1, v1] = pts[i + 1];
      if (u >= u0 && u <= u1) return u1 === u0 ? v1 : v0 + ((v1 - v0) * (u - u0)) / (u1 - u0);
    }
    return pts[pts.length - 1][1];
  };
  // grid[u][row] = colour, or null: coverts in two shingled rows under the arm, then flight feathers three pixels wide (a dark edge, a lit shaft, the vane),
  // pointed tips on the trailing edge, and from cfg.finger on the primaries' tips slotted apart as an eagle's are
  const buildGrid = (cfg, covertsOnly) => {
    const grid = Array.from({ length: cfg.W }, () => Array(cfg.H).fill(null));
    for (let u = 0; u < cfg.W; u++) {
      const top = Math.round(at(cfg.top, u)), bottom = Math.round(at(cfg.bottom, u)), cov = cfg.cov;
      for (let row = top; row <= Math.min(cfg.H - 1, bottom); row++) {
        const d = row - top;
        if (d < cov) {
          const band = d < cov / 2 ? 0 : 1;
          const bandEnd = band === 0 ? Math.ceil(cov / 2) - 1 : cov - 1;
          const x = (u + band * 2) % 3;
          const tip = d === bandEnd;
          if (tip && x !== 1 && band === 1 && row < bottom) {
            grid[u][row] = covertsOnly ? null : FLIGHT[1];
            continue;
          }
          grid[u][row] = COVERT[tip ? (x === 1 ? 2 : 3) : d === 0 || (band === 1 && d === Math.ceil(cov / 2)) ? (x === 2 ? 1 : 0) : x === 0 ? 2 : 1];
          continue;
        }
        if (covertsOnly) continue;
        const slant = u <= cfg.wrist ? cfg.slant0 : cfg.slant0 + ((cfg.slant1 - cfg.slant0) * (u - cfg.wrist)) / Math.max(1, cfg.W - 1 - cfg.wrist);
        const s = Math.round(u + (d - cov) * slant);
        const x = ((s % 3) + 3) % 3;
        const fromTip = bottom - row;
        if (fromTip === 0 && x !== 1) continue; // pointed tips
        if (u >= cfg.finger && x === 0 && fromTip < 4) continue; // the slotted primaries
        const deep = fromTip < 3 ? 1 : 0;
        grid[u][row] = FLIGHT[Math.min(3, (x === 0 ? 3 : x === 1 ? (d - cov < 2 ? 0 : 1) : 2) + (x === 0 ? 0 : deep))];
      }
    }
    return grid;
  };
  const plateMat = (grid) => (flip) => (x, y, w, h, r, face) => {
    if (face !== 'front' && face !== 'back') return [0, 0, [0, 0, 0]];
    const u = (face === 'back') !== flip ? w - 1 - x : x;
    const c = grid[u] && grid[u][y];
    return c == null ? [0, 0, [0, 0, 0]] : [0, 255, rgb(c)];
  };
  RF.materials.ew_arm = (x, y, w, h) => {
    const c = [0x6b5540, 0x4a3728, 0x2d1f18, 0x1a1210];
    const edge = x === 0 || y === 0 || x === w - 1 || y === h - 1;
    return [0, 255, rgb(c[edge ? 3 : (x + y) % 3 === 0 ? 0 : 1])];
  };
  const eagleWings = (name, cfg) => {
    const flight = plateMat(buildGrid(cfg, false));
    const coverts = plateMat(buildGrid(cfg, true));
    RF.materials['ew_' + name + '_l'] = flight(false);
    RF.materials['ew_' + name + '_r'] = flight(true);
    RF.materials['ewc_' + name + '_l'] = coverts(false);
    RF.materials['ewc_' + name + '_r'] = coverts(true);
    let hc = 0;
    for (let u = 0; u < cfg.W; u++) hc = Math.max(hc, Math.round(at(cfg.top, u)) + cfg.cov);
    const bones = [-1, 1].map((s) => {
      const side = s < 0 ? 'r' : 'l';
      const x0 = s > 0 ? 2 : -2 - cfg.W;
      const xOf = (u) => (s > 0 ? 2 + u : -3 - u);
      const mat = (k) => k + name + (s > 0 ? '_l' : '_r');
      const cubes = [
        { f: [x0, cfg.y0 + cfg.vtop - cfg.H + 1, 3], s: [cfg.W, cfg.H, 1], mat: mat('ew_') },
        { f: [x0, cfg.y0 + cfg.vtop - hc + 1, 2], s: [cfg.W, hc, 1], mat: mat('ewc_') },
        { f: [x0, cfg.y0 + cfg.vtop - hc + 1, 4], s: [cfg.W, hc, 1], mat: mat('ewc_') },
      ];
      const seg = (a, b) => {
        const n = Math.max(Math.abs(b[0] - a[0]), Math.abs(b[1] - a[1]));
        for (let i = 0; i <= n; i++) {
          const p = n === 0 ? a : [Math.round(a[0] + ((b[0] - a[0]) * i) / n), Math.round(a[1] + ((b[1] - a[1]) * i) / n)];
          cubes.push({ f: [xOf(p[0]), cfg.y0 + p[1] - 1, 1.5], s: [1, 2, 4], mat: 'ew_arm' }); // round the three plates, no face shared with them
        }
      };
      const [sh, el, wr] = cfg.arm;
      seg(sh, el);
      seg(el, wr);
      return B('wing_' + side, [2 * s, cfg.y0, 3], cubes, [], [0, s * cfg.turn, s * cfg.lift]);
    });
    RF.specs[name] = { name, kind: 'piece', tex: [128, 128], tint: '#ffffff', mounts: { body: bones } };
  };
  // the arm's points are [u, up from y0]; on the plate a point is at row vtop - up, so top runs along the arm and on to the wing tip
  const spread = { W: 30, H: 20, vtop: 10, y0: 22, arm: [[0, 1], [6, 7], [13, 5]], top: [[0, 9], [6, 3], [13, 5], [29, 8]],
    bottom: [[0, 16], [3, 18], [13, 19], [21, 19], [26, 16], [29, 12]], cov: 5, wrist: 13, slant0: 0, slant1: 0.7, finger: 19, turn: 20, lift: 8 };
  eagleWings('carrion_wings', spread);
  // folded: swept back along the back, the tips down by the calves
  eagleWings('carrion_wings_folded', { W: 10, H: 22, vtop: 3, y0: 22, arm: [[0, 1], [2, -2], [4, -7]], top: [[0, 2], [2, 5], [4, 10], [9, 11]],
    bottom: [[0, 16], [2, 20], [5, 21], [9, 18]], cov: 4, wrist: 4, slant0: 0, slant1: -0.2, finger: 99, turn: 55, lift: 0 });
  eagleWings('carrion_wings_raised', { ...spread, turn: 12, lift: 50 });

  // ---- Fur ruff: white fur over the shoulders and upper arms ----
  // grey ramp (the tint is the warm white): light on top, strands down the sides, the tufts darker towards their tips
  // written as grey rgb so the face light is not baked in on top of the world's own shading (white fur would read grey)
  const g3 = (v) => { const g = Math.max(0, Math.min(255, Math.round(v))); return [0, 255, [g, g, g]]; };
  RF.materials.carrion_fur = (x, y, w, h, r, face) => {
    if (face === 'top') return g3(255 - ((x * 5 + y * 3) % 7 === 0 ? 10 : 0) - r() * 4);
    if (face === 'bottom') return g3(196);
    const strand = (x + (y >> 1)) % 3 === 0 ? 14 : 0;
    return g3((face === 'front' ? 255 : 236) - (y / Math.max(1, h)) * 34 - strand - r() * 4);
  };
  RF.materials.carrion_tuft = (x, y, w, h, r, face) => (face === 'top' ? g3(252) : g3((face === 'front' ? 250 : 232) - (y / Math.max(1, h)) * 48 - (x % 2) * 8 - r() * 4));
  // a fringe of tufts one pixel apart, hanging from y; lengths cycle so the edge is ragged, not a ruler line
  const LENGTHS = [2, 3, 1, 3, 2, 1, 3];
  const fringeX = (x0, x1, y, z, k) => { const out = []; for (let x = x0; x <= x1; x++) { const h = LENGTHS[(x - x0 + k) % LENGTHS.length]; out.push(C(x, y - h, z, 1, h, 1, 'carrion_tuft')); } return out; };
  const fringeZ = (x, y, z0, z1, k) => { const out = []; for (let z = z0; z <= z1; z++) { const h = LENGTHS[(z - z0 + k) % LENGTHS.length]; out.push(C(x, y - h, z, 1, h, 1, 'carrion_tuft')); } return out; };
  // collar: a full bib on the chest, a thinner band round the back of the neck and a layer over the shoulder tops
  const collar = (full) => [
    C(-5, 19, -4, 10, 5, 2, 'carrion_fur'),
    C(-3, 18, -5, 6, 4, 1, 'carrion_fur'),
    C(-5, 20, 2, 10, 4, 2, 'carrion_fur'),
    full ? C(-8, 24, -3, 16, 2, 6, 'carrion_fur') : C(-6, 24, -3, 12, 1, 6, 'carrion_fur'),
    ...fringeX(-5, 4, 19, -4, 0),
    ...fringeX(-3, 2, 18, -5, 3),
    ...fringeX(-5, 4, 20, 3, 5),
  ];
  // an upper arm wrapped in fur, a pixel proud of the arm all round, ragged at the elbow end
  const cap = (left) => {
    const x0 = left ? 3 : -9;
    return [
      C(x0, 19, -3, 6, 6, 6, 'carrion_fur'),
      C(x0 + 1, 25, -2, 4, 1, 4, 'carrion_fur'),
      ...fringeX(x0, x0 + 5, 19, -3, left ? 1 : 4),
      ...fringeX(x0, x0 + 5, 19, 2, left ? 6 : 2),
      ...fringeZ(left ? x0 + 5 : x0, 19, -2, 1, 3),
    ];
  };
  RF.specs.carrion_ruff = { name: 'carrion_ruff', kind: 'piece', tex: [128, 64], tint: '#fbf8f1',
    mounts: { body: [B('ruff', [0, 0, 0], collar(true))], right_arm: [B('ruff_r', [-5, 22, 0], cap(false))], left_arm: [B('ruff_l', [5, 22, 0], cap(true))] } };
  // alternative: the collar alone, no arms
  RF.specs.carrion_ruff_small = { name: 'carrion_ruff_small', kind: 'piece', tex: [128, 64], tint: '#fbf8f1', mounts: { body: [B('ruff', [0, 0, 0], collar(false))] } };

  // ---- Gold circlet with a gem (painted) and a plain band (grey ramp, gold tint) ----
  const GOLD = [0xfff4b0, 0xe8c840, 0xc8a020, 0x8a6810];
  // the ring is one-pixel cubes, so the ramp goes by face: lit top, front, sides, the shade underneath and behind
  RF.materials.carrion_gold = (x, y, w, h, r, face) => [0, 255, rgb(GOLD[{ top: 0, front: 1, left: 2, right: 2 }[face] ?? 3])];
  RF.materials.carrion_gold_grey = (x, y, w, h, r, face) => [face === 'top' ? 250 : face === 'bottom' ? 150 : (x + y) % 4 === 0 ? 255 : 214, 255];
  // a 2 by 2 stone lit from the top left: a glint, two of the main red, the shade
  RF.materials.carrion_gem = (x, y) => [0, 255, x + y === 0 ? [0xff, 0x8c, 0x8c] : x + y === 1 ? [0xd8, 0x20, 0x2e] : [0x8a, 0x10, 0x1c]];
  const ring = (mat) => {
    const out = [];
    for (let x = -4; x <= 4; x++) out.push(C(x, 29, -5, 1, 1, 1, mat));
    for (let z = -4; z <= 3; z++) { out.push(C(-5, 29, z, 1, 1, 1, mat)); out.push(C(4, 29, z, 1, 1, 1, mat)); }
    for (let x = -4; x <= 3; x++) out.push(C(x, 29, 4, 1, 1, 1, mat));
    return out;
  };
  RF.specs.carrion_circlet = { name: 'carrion_circlet', kind: 'piece', tex: [32, 32], tint: '#ffffff', mounts: { head: [B('circlet', [0, 0, 0], [...ring('carrion_gold'), C(-1, 29, -6, 2, 2, 1, 'carrion_gem')])] } };
  RF.specs.carrion_band = { name: 'carrion_band', kind: 'piece', tex: [32, 32], tint: '#e0b43c', mounts: { head: [B('band', [0, 0, 0], ring('carrion_gold_grey'))] } };
})();
