// The jaw is at Y=24. Leave the middle two mouth pixels open and taper down toward the chest.
(function () {
  const RF = window.RF;
  const shades = [255, 224, 184, 134];
  shades.forEach((shade, i) => {
    RF.materials['beard' + i] = (x, y, w, h) => {
      const g = y === h - 1 && h > 1 ? shades[Math.min(3, i + 1)] : shade;
      return [0, 255, [g, g, g]];
    };
  });
  for (const shape of ['full', 'braided', 'short']) {
    const name = 'dwarf_beard_' + shape;
    const cubes = [];
    for (const side of [-1, 1]) {
      const lock = (x, y, z, w, h, d, shade) => cubes.push({ f: [side > 0 ? x : -x - w, y, z], s: [w, h, d], mat: 'beard' + shade });
      lock(3, 24, -5, 1, 3, 3, 2);
      lock(1, 24, -5.2, 2, 2, 2, 0);
      lock(0, 23, -5, 3, 2, 2, 1);
      if (shape === 'full') {
        lock(2, 22, -5.1, 2, 2, 2, 2);
        lock(1, 20, -5.4, 2, 3, 2, 1);
        lock(0, 19, -5.7, 1, 4, 2, 0);
      } else if (shape === 'braided') {
        for (let i = 0; i < 6; i++) lock(1 + (i % 2) * 0.45, 22 - i, -5.3, 2, 1, 2, i === 4 ? 3 : i % 2);
      }
    }
    RF.specs[name] = { name, kind: 'piece', tex: [64, 32], tint: '#2B2B33',
      mounts: { head: [{ n: 'beard_' + shape, o: [0, 24, 0], cubes, kids: [] }] } };
  }
})();
