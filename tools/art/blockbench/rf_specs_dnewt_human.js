// The Dragonewt's human form (Souka's), pieces on the player's own skin for its empty Ears and Lower body slots (owner 2026-12-14): scaled ear fins in three shapes,
// and a tail-base skirt of scale plates round the hips (longest at the back, over where the tail would root). Options only, never a race default, so no look changes.
// Grey scale ramp; the piece's tint is the Dragonewt's scale purple, and PiecesLayer paints it in the player's own Scales colour when they chose one.
// Load after rf_lib.js. Style guide: 4-shade ramps lit from the top left, every pixel exactly a ramp colour.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const grey = [0xf2f2f2, 0xcacaca, 0x9a9a9a, 0x666666];
  const px = (c) => [0, 255, [c >> 16, (c >> 8) & 255, c & 255]];
  const SIDE = { top: 0, front: 0, right: 1, left: 1, back: 1, bottom: 2 };
  // scale plates: a staggered grid of scales, each lit on its top pixel and dark on its lower right; the plate's rim a shade down
  RF.materials.dn_plate = (x, y, w, h, r, face) => {
    const rim = (x === w - 1 && w > 1) || (y === h - 1 && h > 1);
    let i = rim ? 2 : Math.min(2, (SIDE[face] || 0) + (x + y === 0 ? 0 : 1));
    const cx = (x + (Math.floor(y / 2) % 2)) % 3, cy = y % 2;
    if (!rim && cy === 0 && cx === 0) i = Math.max(0, i - 1);
    else if (cy === 1 && cx === 2) i = Math.min(3, i + 1);
    return px(grey[i]);
  };
  // fin spines: a light edge on top, the rest one shade down
  RF.materials.dn_spine = (x, y, w, h, r, face) => px(grey[y === 0 ? 0 : face === 'bottom' ? 3 : 1 + (SIDE[face] ? 1 : 0)]);
  const TINT = '#7556a3';
  const C = (x, y, z, w, h, d, mat = 'dn_plate') => ({ f: [x, y, z], s: [w, h, d], mat });

  // ---- ear fins: rooted just outside the hat layer at the side of the head, at the eyes' height, stepping back, up and out; mirrored for the other side ----
  // each step: [out from the head, up, back, height, depth]; a spine rides the top of every step
  const fins = (name, steps) => {
    const side = (s) => {
      const cubes = [];
      steps.forEach(([x, y, z, h, d]) => {
        cubes.push(C(s < 0 ? -x - 0.8 : x, y, z, 0.8, h, d));
        cubes.push(C(s < 0 ? -x - 0.6 : x + 0.1, y + h, z + d * 0.3, 0.6, 1, d * 0.7, 'dn_spine'));
      });
      return { n: s < 0 ? 'fin_r' : 'fin_l', o: [s * 4.6, 27, 0], r: [0, 0, 0], cubes, kids: [] };
    };
    RF.specs[name] = { name, kind: 'piece', tex: [64, 32], tint: TINT, mounts: { head: [side(-1), side(1)] } };
  };
  // swept: four plates running back and up, shrinking to a point behind the head
  fins('dnewt_fins_swept', [[4.6, 25, -1, 3, 2], [5, 25.8, 1, 3, 2], [5.4, 26.8, 3, 2, 2], [5.8, 27.6, 5, 1, 1.5]]);
  // frilled: three tall plates fanning up and back, standing well out from the head
  fins('dnewt_fins_frilled', [[4.6, 24.5, -1, 4, 2], [5.2, 25.5, 1, 5, 2], [5.8, 27, 3, 4, 2]]);
  // short: two small plates close to the head
  fins('dnewt_fins_short', [[4.6, 25.5, -0.5, 2, 2], [4.9, 26.2, 1.5, 1.5, 1.5]]);

  // ---- the tail-base skirt: two rows of overlapping scale plates hanging from the waist to the top of the thighs; full at the back (where a tail would root), the sides
  // shorter, the front open. Clear of the trousers' layer (and Skin Layers' shell) so it reads as plates over the hips ----
  const plates = [];
  for (const [x, w] of [[-4.4, 3], [-1.4, 2.8], [1.4, 3]]) {
    plates.push(C(x, 10, 2.6, w, 2.8, 1));
  }
  for (const [x, w] of [[-3.6, 2.6], [-1, 2], [1, 2.6]]) {
    plates.push(C(x, 7.6, 3.1, w, 2.8, 1));
  }
  plates.push(C(-1, 6, 3.4, 2, 2, 1));
  for (const s of [-1, 1]) {
    const sx = (x, w) => (s < 0 ? -x - w : x);
    plates.push(C(sx(4.4, 1), 10, -1.6, 1, 2.8, 4.2));
    plates.push(C(sx(4.8, 1), 8, -0.6, 1, 2.4, 3.6));
    plates.push(C(sx(4.4, 1), 12.5, -1.6, 1, 0.6, 4.2, 'dn_spine'));
  }
  plates.push(C(-4.4, 12.5, 2.6, 8.8, 0.6, 1, 'dn_spine'));
  RF.specs.dnewt_skirt = { name: 'dnewt_skirt', kind: 'piece', tex: [64, 64], tint: TINT,
    mounts: { body: [{ n: 'skirt', o: [0, 12, 0], r: [0, 0, 0], cubes: plates, kids: [] }] } };
})();