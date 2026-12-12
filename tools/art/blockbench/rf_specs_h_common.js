// Shared helpers of the Horizons bodies (chimera, phoenix, treant, golem, automaton, spider). Load after rf_lib.js and before the body files.
// A body's colours are painted in real four-shade ramps (light from the top left: the top face and the top-left edge catch it, the bottom and the right edge are in
// shade), the way the storm drake is; a race's `tint` in looks.json then only nudges them. Every cube size is a whole number of pixels: the game maps a cube's faces by
// its real size, the painted layout by its whole size, so a fractional size would sample its neighbour's pixels.
(function () {
  const RF = window.RF;
  const H = (RF.H = RF.H || {});
  const FACE = { top: 0.1, front: 1.0, right: 1.0, left: 1.5, back: 1.8, bottom: 2.6 };
  const clampI = (v) => Math.max(0, Math.min(3, Math.round(v)));
  // a ramp is [highlight, light, base, shade] as 0xrrggbb; a pattern returns a shift of the shade index at a pixel (negative = lighter)
  H.paint = (name, ramp, pat) => {
    RF.materials[name] = (x, y, w, h, r, face) => {
      let i = (FACE[face] === undefined ? 1 : FACE[face]) + (pat ? pat(x, y, w, h, r, face) : 0);
      if (w > 2 && h > 2) {
        if (x === 0 || y === 0) i -= 0.6;
        if (x === w - 1 || y === h - 1) i += 0.9;
      }
      const c = ramp[clampI(i)];
      return [0, 255, [c >> 16, (c >> 8) & 255, c & 255]];
    };
  };
  H.pat = {
    plain: () => 0,
    fur: (x, y, w, h, r) => (((x * 5 + y * 3) % 7 === 0 ? -0.9 : 0) + ((x * 3 + (y >> 1) * 5) % 11 === 0 ? 0.9 : 0) + (y > h * 0.75 ? 0.4 : 0)),
    scale: (x, y) => ((x + (y & 1)) % 3 === 2 ? 0.8 : 0) + (y % 3 === 0 ? -0.5 : 0),
    bark: (x, y) => (x % 3 === 0 ? 0.8 : 0) + ((x * 7 + y * 3) % 17 === 0 ? 1.1 : 0) - (x % 5 === 2 ? 0.6 : 0),
    stone: (x, y, w, h) => (y % 6 === 5 || (x + ((y / 6) | 0) * 3) % 7 === 6 ? 0.9 : 0) + ((x * 3 + y * 5) % 13 === 0 ? -0.8 : 0),
    metal: (x, y, w, h) => (y % 5 === 4 || x % 7 === 6 ? 0.9 : 0) + (x % 7 === 1 && y % 5 === 1 ? -1.4 : 0),
    chitin: (x, y) => (y % 4 === 3 ? 0.9 : 0) + ((x + (y >> 2) * 2) % 5 === 0 ? -0.5 : 0),
    feather: (x, y) => (y % 3 === 2 && (x + ((y / 3) | 0)) % 2 === 0 ? 0.8 : 0) + (y % 3 === 0 ? -0.5 : 0),
  };
  H.B = (n, o, cubes, kids, r) => ({ n, o, cubes: cubes || [], kids: kids || [], r });
  const R = (n) => Math.max(1, Math.round(n));
  H.R = R;
  H.C = (x, y, z, w, h, d, mat) => ({ f: [x, y, z], s: [R(w), R(h), R(d)], mat });
  // fn(s, c): s is -1 (the creature's right, written at x < 0) or +1; c(x, y, z, w, h, d, mat) is C written for the left (x > 0) and mirrored for the right
  H.sides = (fn) => [-1, 1].flatMap((s) => fn(s, (x, y, z, w, h, d, m) => H.C(s < 0 ? -x - R(w) : x, y, z, w, h, d, m)));
  H.side = (s) => (s < 0 ? 'r' : 'l');
  // move a bone, with everything in it, by (dx, dy, dz)
  H.shift = (b, dx, dy, dz) => ({
    ...b,
    o: [b.o[0] + dx, b.o[1] + dy, b.o[2] + dz],
    cubes: (b.cubes || []).map((c) => ({ ...c, f: [c.f[0] + dx, c.f[1] + dy, c.f[2] + dz] })),
    kids: (b.kids || []).map((k) => H.shift(k, dx, dy, dz)),
  });
  // a tuft of mane, fur or plumage: shingled slabs swept back and down, from a darker root to a lighter tip; dx drifts it outward as it hangs
  H.tuft = (x, y, z, dx, root, mid, tip, size) => {
    const k = size || 1;
    return [
      H.C(x - 2 * k, y - 2, z, 4 * k, 2, 3, root),
      H.C(x - 2 * k + dx * 0.4, y - 4, z + 1, 4 * k, 2, 3, mid),
      H.C(x - 1.5 * k + dx * 0.8, y - 6, z + 2, 3 * k, 2, 3, mid),
      H.C(x - 1 * k + dx * 1.2, y - 8, z + 3, 2 * k, 2, 3, tip),
    ];
  };
  // the feathers of a bird's wing on a plate: an arm of three joints (shoulder, elbow, wrist, plate pixels, y up), `prim` ([angle, length] fanned from the wrist), `sec` flight
  // feathers hanging from the forearm, three tertials from the upper arm and `cov` coverts over the arm. Returns the list H.featherPlate draws. `gold` pixels at the tip of
  // the first `goldN` primaries.
  H.birdWing = (cfg) => {
    const out = [];
    const [sh, el, wr] = cfg.arm;
    const along = (a, b, t) => [a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t];
    cfg.prim.forEach(([ang, len], i) => out.push({ x0: wr[0], y0: wr[1], ang, len, wd: 3, base: i % 2, gold: i < (cfg.goldN || 0) ? 3 : 0 }));
    for (let i = 0; i < cfg.sec; i++) {
      const p = along(el, wr, i / (cfg.sec - 1));
      out.push({ x0: p[0], y0: p[1], ang: cfg.secAngle - i * 2, len: cfg.secLen - i, wd: 3, base: 1 + (i % 2), gold: 0 });
    }
    for (let i = 0; i < 3; i++) {
      const p = along(sh, el, (i + 0.5) / 3);
      out.push({ x0: p[0], y0: p[1], ang: cfg.secAngle + 8, len: cfg.tertLen, wd: 3, base: 2, gold: 0 });
    }
    for (let i = 0; i < cfg.cov; i++) {
      const p = i < cfg.cov / 2 ? along(sh, el, (i + 0.5) / (cfg.cov / 2)) : along(el, wr, (i - cfg.cov / 2 + 0.5) / (cfg.cov / 2));
      out.push({ x0: p[0], y0: p[1] - 1, ang: cfg.secAngle, len: cfg.covLen, wd: 3, base: 0, gold: 0 });
    }
    return out;
  };
  // a painted feather plate (a wing, a tail fan): ONE flat plate whose silhouette and overlapping feathers are the texture. The feathers are drawn from `feathers`
  // ([{x0, y0, ang, len, wd, base, gold}] in plate pixels, y up) over a `W` by `Hh` grid; `ramp` and `gold` are four colours. Returns the material name pair for the
  // left and the right plate (the right is the left mirrored), registered as RF.materials[id + '_l'] and [id + '_r'].
  H.featherPlate = (id, W, Hh, vtop, feathers, ramp, gold) => {
    const grid = Array.from({ length: W }, () => Array(Hh).fill(null));
    for (const f of feathers) {
      const ca = Math.cos((f.ang * Math.PI) / 180);
      const sa = Math.sin((f.ang * Math.PI) / 180);
      for (let t = 0; t <= f.len; t += 0.5) {
        for (let k = -((f.wd - 1) >> 1); k <= f.wd >> 1; k++) {
          const px = Math.round(f.x0 + ca * t - sa * k);
          const py = Math.round(f.y0 + sa * t + ca * k);
          const row = vtop - py;
          if (px < 0 || px >= W || row < 0 || row >= Hh) continue;
          const dark = k > 0 ? 1 : 0;
          grid[px][row] = { i: Math.min(3, (f.base || 0) + dark + (t > f.len - 1 ? 1 : 0)), gold: !!f.gold && t > f.len - f.gold };
        }
      }
    }
    const make = (flip) => (x, y, w, h, r, face) => {
      if (face !== 'front' && face !== 'back') return [0, 0, [0, 0, 0]];
      const u = (face === 'back') !== flip ? w - 1 - x : x;
      const px = grid[u] && grid[u][y];
      if (!px) return [0, 0, [0, 0, 0]];
      const col = px.gold ? gold[px.i] : ramp[px.i];
      return [0, 255, [col >> 16, (col >> 8) & 255, col & 255]];
    };
    RF.materials[id + '_l'] = make(false);
    RF.materials[id + '_r'] = make(true);
  };
})();
