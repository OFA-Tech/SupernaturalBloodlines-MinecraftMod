// The dolls' glowing inlay: a thin second skin over the plating (a hair outside it), transparent except the lines that run in the plating's seams and the gem on the chest.
// Drawn full bright (glow); the tint is the colour of the line of dolls (cyan for the arch doll, ember for the daemon doll, crimson for the chaos doll...).
// Needs rf_specs_dolls.js (the shared kit).
(function () {
  const RF = window.RF;
  const { overlay, GAP, lit } = RF.dollKit;
  const LINE = 225, CORE = 255, HALO = 140, TIP = 175;
  const M = RF.materials;
  M.doll_vein_torso = (x, y, w, h, r, face) => {
    if (face === 'top' || face === 'bottom') return GAP;
    if (face === 'front') {
      if ((x === 3 || x === 4) && (y === 2 || y === 3)) return lit(CORE);                 // the core: a bright gem, its light falling off in a ring round it
      const halo = ((x === 2 || x === 5) && y >= 2 && y <= 3) || ((y === 1 || y === 4) && (x === 3 || x === 4));
      if (halo) return lit(HALO);
      if (x === 3 && y >= 5 && y <= 8) return lit(LINE);                                  // the breastbone seam runs down from it
      if (y === 8) return lit(LINE);                                                      // the lames' seam round the waist
      return GAP;
    }
    if (face === 'back') {
      if ((x === 3 || x === 4) && y >= 1 && y <= 10 && y % 2 === 0) return lit(LINE);    // a ladder down the spine
      if (y === 8) return lit(LINE);
      if ((y === 2 || y === 5) && x >= 2 && x <= 5) return lit(LINE);
      return GAP;
    }
    return y === 8 ? lit(LINE) : GAP;
  };
  M.doll_vein_limb = (x, y, w, h, r, face) => {
    if (face === 'top' || face === 'bottom') return GAP;
    if (y === 10) return lit(LINE);                                                       // a ring of light above the cuff
    if ((face === 'front' || face === 'back') && x === 1 && ((y >= 1 && y <= 4) || y === 8 || y === 9)) return lit(y === 1 || y === 8 ? TIP : LINE);   // a line fades in at its start
    return GAP;
  };
  // 0.48 out from the body: over the plating's 0.45 and under the leggings' 0.5
  overlay('doll_veins', '#8ad8ff', 0.48, 'doll_vein_torso', 'doll_vein_limb', { glow: true });
})();
