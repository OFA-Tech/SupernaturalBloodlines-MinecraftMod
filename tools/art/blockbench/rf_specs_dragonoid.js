// Milim Nava (Dragonoid), true form only (docs/art/canon/RECHECK.md "Milim Nava"): one long faceted crimson horn at the centre of the forehead, bat wings with
// dark-violet spars and lavender-purple membranes. Pieces for the player's own head and back; the eyes are face marks (FaceMask), not models.
// Style guide: 4-shade ramps, light from the top left. Run through rf_lib.js like every other piece.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const cube = (x, y, z, w, h, d, mat) => ({ f: [x, y, z], s: [w, h, d], mat });

  // a neutral four-shade ramp: the piece's tint makes it crimson, a swatch of the gallery's colour row makes it another colour
  RF.materials.garnet = (x, y, w, h) => {
    const g = [255, 212, 164, 126][Math.min(3, Math.floor((x + 2 * y + (x === 0 && y === 0 ? 0 : 1)) * 4 / (w + 2 * h)))];
    return [0, 255, [g, g, g]];
  };
  // the storm drake's spec also defines a 'spar': these are this file's own (spec.materials), so neither repaints the other
  const own = {};
  for (const [name, ramp] of Object.entries({
    spar: [0x76509d, 0x513671, 0x351f51, 0x211339],
    silk: [0xe7cbff, 0xc6a1ed, 0x9f73d0, 0x704da1]
  })) {
    own[name] = RF.materials[name] = (x, y, w, h) => {
      const rgb = ramp[Math.min(3, Math.floor((x + y) * 4 / (w + h - 1)))];
      return [0, 255, [rgb >> 16, rgb >> 8 & 255, rgb & 255]];
    };
  }

  // Horns, base on the forehead (y 29.., z -4.5), painted in the grey ramp and tinted crimson (style guide rule 2: a swatch then changes the colour). Three silhouettes:
  // facet (canon: long, sharply tapered, faceted, rising forward and up), spire (very tall and thin, straight up), split blade (a broad base with two short prongs).
  const stack = (parts, x0 = 0) => {
    let y = 29;
    return parts.map(([w, ht, d, dz]) => {
      const c = cube(x0 - w / 2, y, -4.5 + dz - d / 2, w, ht, d, 'garnet');
      y += ht;
      return c;
    });
  };
  const horns = {
    milim_horn_facet: { pitch: -24, cubes: stack([[4, 2, 3, 0], [3, 2, 3, -.4], [3, 2, 2, -.8], [2, 2, 2, -1.2], [2, 1, 2, -1.5], [1, 2, 1, -1.7]]) },
    milim_horn_spire: { pitch: -3, cubes: stack([[3, 2, 3, 0], [2, 2, 2, 0], [2, 2, 2, 0], [1, 2, 1, 0], [1, 2, 1, 0], [1, 2, 1, 0], [1, 2, 1, 0], [1, 2, 1, 0]]) },
    milim_horn_blade: { pitch: -30, cubes: [...stack([[5, 2, 3, 0], [5, 1, 3, -.2]]), ...stack([[1, 3, 2, -.4], [1, 2, 1, -.8], [1, 2, 1, -1.2]], -1.5).map((c) => ({ ...c, f: [c.f[0], c.f[1] + 2, c.f[2]] })),
      ...stack([[1, 3, 2, -.4], [1, 2, 1, -.8], [1, 2, 1, -1.2]], 1.5).map((c) => ({ ...c, f: [c.f[0], c.f[1] + 2, c.f[2]] }))] }
  };
  for (const [name, h] of Object.entries(horns)) {
    RF.specs[name] = { name, kind: 'piece', tex: [32, 32], tint: '#e8405a', mounts: { head: [{ n: 'horn', o: [0, 30, -4], r: [h.pitch, 0, 0], cubes: h.cubes }] } };
  }

  // Wings: one pair of bat wings from the shoulder blades, behind the back: a dark-violet arm spar and finger ribs carrying ONE lavender membrane plate (RF.batWing: the
  // scalloped edge is the texture's alpha), swept back about the shoulder. bat (canon), arch (raised, wider), fold (half folded, narrow, swept hard back).
  const lavender = [0xe7cbff, 0xc6a1ed, 0x9f73d0, 0x704da1];
  const wings = {
    milim_wing_violet_bat: { k: 1, turn: 24 },
    milim_wing_violet_arch: { k: 1.15, turn: 32, y0: 21 },
    milim_wing_violet_fold: { k: 0.7, turn: 52 }
  };
  for (const [name, w] of Object.entries(wings)) {
    RF.specs[name] = { name, kind: 'piece', tex: [128, 128], materials: own, mounts: { body: RF.batWing({ id: 'mw_' + name, ramp: lavender, arm: 'spar', rib: 'spar', ...w }) } };
  }})();
