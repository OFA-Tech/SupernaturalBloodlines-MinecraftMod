// Dwarf beard (docs/art/canon/dwarf.md: race-wide beard feature, owner-approved 2026-12-12). Three shapes: full (default), braided, short.
// One neutral grey ramp with the colour as the spec's tint (style guide rule 2), light from the top left, whole-pixel cubes.
// The beard mounts on the head and hangs below the chin; it uses the hair palette for its tint so the player picks a hair-matching colour.
// Build: node tools/art/blockbench/rf_offline.js dwarf_beard_full dwarf_beard_braided dwarf_beard_short
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const grey = [0xf0f0f0, 0xcdcdcd, 0x9b9b9b, 0x696969];
  const ramp = (pick) => (x, y, w, h) => {
    const c = grey[pick(x, y, w, h)];
    return [0, 255, [c >> 16, (c >> 8) & 255, c & 255]];
  };
  const edge = (x, y, w, h) => (x === w - 1 && w > 2) || (y === h - 1 && h > 2);
  RF.materials.dbLight = ramp((x, y, w, h) => (x + y === 0 ? 0 : edge(x, y, w, h) ? 2 : 1));
  RF.materials.dbMid = ramp((x, y, w, h) => (x + y === 0 ? 1 : edge(x, y, w, h) ? 3 : 2));
  RF.materials.dbDark = ramp((x, y, w, h) => (x + y === 0 ? 2 : 3));
  RF.materials.dbTip = ramp((x, y, w, h) => (edge(x, y, w, h) ? 1 : 0));
  const B = (n, o, cubes, kids, r) => ({ n, o, cubes: cubes || [], kids: kids || [], r });
  const R = (n) => Math.max(1, Math.round(n));
  const C = (x, y, z, w, h, d, mat) => ({ f: [x, y, z], s: [R(w), R(h), R(d)], mat });

  // Full beard: covers the chin and jaw, hangs down 6 pixels, widens at the cheeks. Mounted on the head at the chin line.
  // Shape: a trapezoid wider at the top (cheeks) narrowing to a point at the bottom, 2 pixels deep so it stands off the face.
  const fullCubes = [];
  // cheek rows (wider at top)
  for (let row = 0; row < 6; row++) {
    const halfW = 4 - Math.floor(row / 2);
    const y = 23 + row;
    const mat = row < 2 ? 'dbLight' : row < 4 ? 'dbMid' : 'dbDark';
    for (let x = -halfW; x <= halfW; x++) {
      fullCubes.push(C(x, y, -5, 1, 1, 2, mat));
    }
    // side whiskers extending back along the jaw
    if (row < 3) {
      fullCubes.push(C(-halfW - 1, y, -4, 1, 1, 2, 'dbMid'));
      fullCubes.push(C(halfW + 1, y, -4, 1, 1, 2, 'dbMid'));
    }
  }
  // chin point
  fullCubes.push(C(0, 29, -5, 1, 1, 2, 'dbTip'));
  fullCubes.push(C(-1, 29, -5, 1, 1, 2, 'dbTip'));
  fullCubes.push(C(1, 29, -5, 1, 1, 2, 'dbTip'));
  RF.specs.dwarf_beard_full = { name: 'dwarf_beard_full', kind: 'piece', tex: [64, 32], tint: '#2B2B33',
    mounts: { head: [B('beard_full', [0, 24, 0], fullCubes)] } };

  // Braided beard: two columns hanging from the chin, each 2 pixels wide and 8 pixels long, with a knot at the top.
  const braidCubes = [];
  // knot at chin
  braidCubes.push(C(-2, 24, -5, 4, 2, 2, 'dbLight'));
  // left braid
  for (let row = 0; row < 7; row++) {
    const y = 26 + row;
    const mat = row % 2 === 0 ? 'dbMid' : 'dbDark';
    braidCubes.push(C(-2, y, -5, 2, 1, 2, mat));
  }
  braidCubes.push(C(-2, 33, -5, 2, 1, 2, 'dbTip'));
  // right braid
  for (let row = 0; row < 7; row++) {
    const y = 26 + row;
    const mat = row % 2 === 0 ? 'dbMid' : 'dbDark';
    braidCubes.push(C(1, y, -5, 2, 1, 2, mat));
  }
  braidCubes.push(C(1, 33, -5, 2, 1, 2, 'dbTip'));
  RF.specs.dwarf_beard_braided = { name: 'dwarf_beard_braided', kind: 'piece', tex: [64, 32], tint: '#2B2B33',
    mounts: { head: [B('beard_braided', [0, 24, 0], braidCubes)] } };

  // Short beard: just the chin and jaw line, 3 pixels deep, no hang. A neat trimmed look.
  const shortCubes = [];
  for (let row = 0; row < 3; row++) {
    const halfW = 4 - row;
    const y = 24 + row;
    const mat = row === 0 ? 'dbLight' : row === 1 ? 'dbMid' : 'dbDark';
    for (let x = -halfW; x <= halfW; x++) {
      shortCubes.push(C(x, y, -5, 1, 1, 2, mat));
    }
  }
  RF.specs.dwarf_beard_short = { name: 'dwarf_beard_short', kind: 'piece', tex: [64, 32], tint: '#2B2B33',
    mounts: { head: [B('beard_short', [0, 24, 0], shortCubes)] } };
})();