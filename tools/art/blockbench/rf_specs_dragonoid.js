// Milim Nava (Dragonoid), true form only (docs/art/canon/RECHECK.md "Milim Nava"): one long faceted crimson horn at the centre of the forehead, bat wings with
// dark-violet spars and lavender-purple membranes. Pieces for the player's own head and back; the eyes are face marks (FaceMask), not models.
// Style guide: 4-shade ramps, light from the top left. Run through rf_lib.js like every other piece.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const cube = (x, y, z, w, h, d, mat) => ({ f: [x, y, z], s: [w, h, d], mat });

  for (const [name, ramp] of Object.entries({
    garnet: [0xff9793, 0xf44359, 0xbf143c, 0x720e33],
    spar: [0x76509d, 0x513671, 0x351f51, 0x211339],
    silk: [0xe7cbff, 0xc6a1ed, 0x9f73d0, 0x704da1]
  })) {
    RF.materials[name] = (x, y, w, h) => {
      const rgb = ramp[Math.min(3, Math.floor((x + y) * 4 / (w + h - 1)))];
      return [0, 255, [rgb >> 16, rgb >> 8 & 255, rgb & 255]];
    };
  }

  // Horns, base on the forehead (y 29..31, z -5.5..-3.5), each tapering as it rises: facet (canon: long, sharply tapered, rising forward and up), spire (thin and upright),
  // blade (short, wide, leaning far forward).
  const horns = {
    milim_horn_facet: { pitch: -24, parts: [[4, 2, 3, 0], [3, 2, 3, -.4], [2, 2, 2, -.8], [2, 1, 2, -1.2], [1, 2, 1, -1.5]] },
    milim_horn_spire: { pitch: -6, parts: [[3, 2, 3, 0], [2, 3, 2, -.3], [2, 2, 2, -.5], [1, 3, 1, -.7], [1, 2, 1, -.9]] },
    milim_horn_blade: { pitch: -48, parts: [[4, 2, 3, 0], [3, 2, 3, -.4], [2, 2, 2, -.8], [1, 2, 1, -1.2]] }
  };
  for (const [name, h] of Object.entries(horns)) {
    let y = 29;
    const cubes = h.parts.map(([w, ht, d, dz]) => {
      const c = cube(-w / 2, y, -4.5 + dz - d / 2, w, ht, d, 'garnet');
      y += ht;
      return c;
    });
    RF.specs[name] = { name, kind: 'piece', tex: [32, 32], mounts: { head: [{ n: 'horn', o: [0, 30, -4], r: [h.pitch, 0, 0], cubes }] } };
  }

  // Wings: one pair of bat wings from the shoulder blades, behind the back (the player's back is z 2): a dark-violet top spar and a rib every sixth column carrying a
  // scalloped lavender membrane, a pointed joint at the end of the spar. bat (canon), arch (raised, higher), fold (half folded, narrow).
  const wings = {
    milim_wing_violet_bat: { top: 33, low: 12, reach: 18, depth: [.3], turn: 12, peak: 1.1 },
    milim_wing_violet_arch: { top: 37, low: 15, reach: 16, depth: [.2], turn: 18, peak: 1.5 },
    milim_wing_violet_fold: { top: 28, low: 8, reach: 11, depth: [.45], turn: 38, peak: .9 }
  };
  for (const [name, w] of Object.entries(wings)) {
    const bones = [-1, 1].map((s) => {
      const panels = [];
      for (let k = 0; k < w.reach; k++) {
        const x = s > 0 ? k + 2 : -k - 3;
        const z = 3.2 + k * w.depth[0];
        const top = Math.round(w.top - Math.abs(Math.round(w.reach * 0.72) - k) * w.peak * (k < w.reach * 0.72 ? 0.7 : 1.6));
        const bottom = Math.round(w.low + [0, 2, 3, 3, 2, 0][k % 6] + Math.max(0, k - (w.reach - 3)));
        const h = Math.max(1, top - bottom);
        panels.push(cube(x, bottom, z, 1, h, 1, k % 6 === 0 ? 'spar' : 'silk'), cube(x, bottom + h, z, 1, 1, 1, 'spar'));
      }
      const tipX = s > 0 ? w.reach + 1 : -w.reach - 2;
      panels.push(cube(tipX, w.top - 1, 3.2 + w.reach * w.depth[0], 1, 3, 1, 'spar'));
      panels.push(cube(s > 0 ? 1 : -3, 19, 2, 2, 3, 2, 'spar'));
      return { n: s < 0 ? 'wing_r' : 'wing_l', o: [2 * s, 20, 3], r: [0, s * w.turn, 0], cubes: panels };
    });
    RF.specs[name] = { name, kind: 'piece', tex: [128, 64], mounts: { body: bones } };
  }
})();
