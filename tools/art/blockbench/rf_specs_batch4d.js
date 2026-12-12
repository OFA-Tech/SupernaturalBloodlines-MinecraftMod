// Batch 4D (docs/art/canon/RECHECK.md "Batch 4D-4E / Safe to build"): elf ears, merfolk head fin, Dagruel's chest bands, the skeleton's ribs and collar, Treyni's vines and lights.
// (The face marks of the same batch, the skull's sockets, nose and teeth, Dagruel's strokes and Treyni's eyes and leaf, are masks painted by FaceMask.)
// Pieces are one neutral grey ramp with the colour as the spec's tint (style guide rule 2), light from the top left, whole-pixel cubes.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const grey = [0xf0f0f0, 0xcdcdcd, 0x9b9b9b, 0x696969];
  const ramp = (pick) => (x, y, w, h) => {
    const c = grey[pick(x, y, w, h)];
    return [0, 255, [c >> 16, (c >> 8) & 255, c & 255]];
  };
  const edge = (x, y, w, h) => (x === w - 1 && w > 2) || (y === h - 1 && h > 2);
  RF.materials.d4light = ramp((x, y, w, h) => (x + y === 0 ? 0 : edge(x, y, w, h) ? 2 : 1));
  RF.materials.d4mid = ramp((x, y, w, h) => (x + y === 0 ? 1 : edge(x, y, w, h) ? 3 : 2));
  RF.materials.d4dark = ramp((x, y, w, h) => (x + y === 0 ? 2 : 3));
  RF.materials.d4tip = ramp((x, y, w, h) => (edge(x, y, w, h) ? 1 : 0));
  const B = (n, o, cubes, kids, r) => ({ n, o, cubes: cubes || [], kids: kids || [], r });
  const R = (n) => Math.max(1, Math.round(n));
  const C = (x, y, z, w, h, d, mat) => ({ f: [x, y, z], s: [R(w), R(h), R(d)], mat });
  const side = (fn) => [-1, 1].map(fn);

  // ---- elf ears: long, narrow, pointed, standing out sideways from the head a little above the eyes and angled slightly up (canon); swept (more up) and long (flat, longer) ----
  const ears = (name, segs, tilt) => {
    const one = (s) => {
      const cubes = segs.map(([len, h, d], i) => {
        const x0 = 4 + segs.slice(0, i).reduce((a, g) => a + g[0], 0);
        return C(s > 0 ? x0 : -x0 - len, 28 - h / 2, -d / 2, len, h, d, i === 0 ? 'd4mid' : i === segs.length - 1 ? 'd4tip' : 'd4light');
      });
      return B(s < 0 ? 'ear_r' : 'ear_l', [s * 4, 28, 0], cubes, [], [0, 0, s * -tilt]);
    };
    RF.specs[name] = { name, kind: 'piece', tex: [64, 32], tint: '#d8a888', mounts: { head: side(one) } };
  };
  ears('elf_ears', [[2, 3, 2], [2, 2, 1], [2, 2, 1], [1, 1, 1]], 12);
  ears('elf_ears_swept', [[2, 3, 2], [2, 2, 1], [2, 2, 1], [1, 1, 1]], 30);
  ears('elf_ears_long', [[2, 3, 2], [2, 2, 1], [2, 2, 1], [2, 1, 1], [2, 1, 1], [1, 1, 1]], 6);

  // ---- merfolk head fin: a high triangular dorsal fin at the crown (a thin plate, tallest in the middle), and small pointed sections down the back of the head ----
  const fin = (name, heights, startZ, nape) => {
    const cubes = heights.map((h, i) => C(-1, 32, startZ + i, 2, h, 1, i === Math.floor(heights.length / 2) ? 'd4light' : 'd4mid'));
    nape.forEach(([y, h]) => cubes.push(C(-0.5, y, 4, 1, h, 2, 'd4dark')));
    RF.specs[name] = { name, kind: 'piece', tex: [64, 32], tint: '#5fa3b8', mounts: { head: [B('fin', [0, 32, 0], cubes)] } };
  };
  fin('merfolk_fin', [2, 4, 6, 8, 6, 4, 2], -3, [[29, 3], [26, 2]]);
  fin('merfolk_fin_swept', [2, 3, 4, 5, 6, 7, 8], -3, [[29, 3], [26, 2]]);
  fin('merfolk_fin_low', [1, 2, 3, 4, 3, 2, 1], -3, [[30, 2], [28, 2], [26, 2]]);

  // ---- Dagruel's two broad dark blue bands, one over each outer pectoral, sloping down toward the outside ----
  const bands = (name, steps, thick) => {
    const one = (s) => {
      const cubes = [];
      for (let i = 0; i < steps; i++) {
        const x = 0.8 + i * (3.4 / steps);
        const y = 21.5 - i * (4.4 / steps);
        cubes.push(C(s > 0 ? x : -x - 1, y - thick / 2, -2.3, Math.max(1, 3.4 / steps + 1), thick, 1, ['d4dark', 'd4mid', 'd4light'][i % 3]));
      }
      return B(s < 0 ? 'band_r' : 'band_l', [0, 24, 0], cubes);
    };
    RF.specs[name] = { name, kind: 'piece', tex: [64, 32], tint: '#22377a', mounts: { body: side(one) } };
  };
  bands('dagruel_bands', 4, 3);
  bands('dagruel_bands_narrow', 4, 2);
  bands('dagruel_bands_long', 6, 2);

  // ---- a skeleton's ribs: a breastbone down the front and rib arcs, a spine with its bumps down the back, collarbones across the top ----
  const ribs = (name, rows, bone) => {
    const cubes = [];
    const top = 22;
    const ys = rows === 5 ? [14, 16, 18, 20, 22] : rows === 3 ? [14, 16, 18] : [];
    cubes.push(C(-1, ys.length ? ys[0] - 1 : 19, -2.3, 2, ys.length ? ys[ys.length - 1] - ys[0] + 3 : 4, 1, 'd4light'));
    ys.forEach((y) => {
      cubes.push(C(1, y, -2.3, 3, 1, 1, 'd4mid'), C(-4, y, -2.3, 3, 1, 1, 'd4mid'));
      cubes.push(C(3.7, y, -2, 1, 1, 1, 'd4dark'), C(-4.7, y, -2, 1, 1, 1, 'd4dark'));
    });
    if (bone) {
      cubes.push(C(0.5, 22.5, -2.3, 3, 1, 1, 'd4light'), C(-3.5, 22.5, -2.3, 3, 1, 1, 'd4light'), C(3, 21.5, -2.3, 1, 1, 1, 'd4mid'), C(-4, 21.5, -2.3, 1, 1, 1, 'd4mid'));
      cubes.push(C(-0.5, 24, 1.6, 1, 2, 1, 'd4light'), C(-0.5, 12, 2.0, 1, 12, 1, 'd4mid'));
      for (let y = 13; y < 24; y += 2) cubes.push(C(-1, y, 2.2, 2, 1, 1, 'd4light'));
    }
    RF.specs[name] = { name, kind: 'piece', tex: [64, 32], tint: '#e9e0c9', mounts: { body: [B('ribs', [0, 24, 0], cubes)] } };
  };
  ribs('skeleton_ribs', 5, false);
  ribs('skeleton_ribs_half', 3, false);
  ribs('skeleton_collar', 0, true);

  // ---- Treyni's slender green vines with small leaves curling around her; the same on the arms; and the small yellow-green lights that gather round her (glowing) ----
  const helix = (turns, y0, y1, rx, rz, phase, leaves) => {
    const cubes = [];
    const n = Math.round(turns * 26);
    for (let i = 0; i <= n; i++) {
      const t = i / n;
      const a = phase + t * turns * Math.PI * 2;
      const x = Math.cos(a) * rx - 0.5;
      const z = Math.sin(a) * rz - 0.5;
      const y = y0 + (y1 - y0) * t;
      cubes.push(C(x, y, z, 1, 1, 1, 'd4mid'));
      if (leaves && i % 6 === 2) cubes.push(C(x + Math.cos(a) * 1.4 - 0.5, y + 0.6, z + Math.sin(a) * 1.4 - 0.5, 2, 1, 2, i % 12 === 2 ? 'd4dark' : 'd4light'));
    }
    const a = phase + turns * Math.PI * 2;
    cubes.push(C(Math.cos(a) * (rx + 1.2) - 0.5, y1 + 0.8, Math.sin(a) * (rz + 1.2) - 0.5, 1, 1, 1, 'd4tip'));
    return cubes;
  };
  RF.specs.treyni_vines = {
    name: 'treyni_vines', kind: 'piece', tex: [64, 64], tint: '#4f9a4a',
    mounts: { body: [B('vine_a', [0, 24, 0], helix(1.5, 12.5, 23.5, 5.1, 3.1, 0.4, true)), B('vine_b', [0, 24, 0], helix(1.2, 13, 22, 5.1, 3.1, 3.5, true))] }
  };
  RF.specs.treyni_vines_arms = {
    name: 'treyni_vines_arms', kind: 'piece', tex: [64, 64], tint: '#4f9a4a',
    mounts: {
      right_arm: [B('vine_r', [-5, 22, 0], helix(1.6, 14, 23, 3, 3, 0.6, true).map((c) => ({ ...c, f: [c.f[0] - 6, c.f[1], c.f[2]] })))],
      left_arm: [B('vine_l', [5, 22, 0], helix(1.6, 14, 23, 3, 3, 2.4, true).map((c) => ({ ...c, f: [c.f[0] + 6, c.f[1], c.f[2]] })))]
    }
  };
  const motes = [[-7, 26, -2], [7, 22, 1], [-6, 14, 4], [6, 30, -4], [-3, 33, 6], [4, 12, -6], [0, 36, -2], [-8, 20, -5], [8, 16, 5], [2, 28, 8]];
  RF.specs.treyni_motes = {
    name: 'treyni_motes', kind: 'piece', tex: [64, 32], tint: '#d2e86a', glow: true,
    mounts: { body: [B('motes', [0, 24, 0], motes.map(([x, y, z], i) => (i % 3 === 0 ? C(x, y, z, 2, 2, 2, 'd4light') : i % 3 === 1 ? C(x, y, z, 1, 1, 1, 'd4mid') : C(x, y, z, 2, 1, 1, 'd4dark'))))] }
  };
})();
