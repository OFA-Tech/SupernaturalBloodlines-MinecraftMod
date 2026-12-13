// The slime bodies (Rimuru's line): merged with Tensura's slime proportions (wider, taller, stepped-silhouette feel)
// while keeping our smooth ramps, top highlight, idle/hop/squash animations, and the Round/Puddle alternatives.
// Four shades per ramp (docs/art/style-guide.md), light from the top left, the two black eyes the one pure black on the body; written as grey ramps
// with each body's colour in its tint. Run through rf_lib.js.
// Bones: `squash` scales from the floor (BoneMotion: a breath at rest, a squash and stretch while it hops), `hop` bounces the whole body.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const B = (n, o, cubes, kids, r) => ({ n, o, cubes: cubes || [], kids: kids || [], r });
  const C = (f, s, mat, x) => Object.assign({ f, s, mat }, x || {});
  const hex = (h) => [parseInt(h.slice(1, 3), 16), parseInt(h.slice(3, 5), 16), parseInt(h.slice(5, 7), 16)];
  // highlight, light, base, shade
  const RAMPS = {
    droplet: ['#D4F5FF', '#8AD8F5', '#46AEEA', '#2A7FC4'],
    metal: ['#F4F7FA', '#C6CED6', '#8F9AA6', '#5D6874'],
    demon: ['#6F8CE0', '#4560C0', '#2B419A', '#182766'],
    god: ['#FFFCEE', '#F8EBB4', '#E6CC82', '#BC9A52'],
  };
  // See-through like Tensura's slime (its jelly is alpha 133 of 255, drawn translucent with no culling, so the back shows through the front); a little lower than its 133,
  // as our tinted ramp is darker than its pale texture, so the ground shows through as much, the light shades denser so the jelly still reads as a body. The eyes and the shine are opaque.
  const ALPHA = [124, 114, 104, 98];
  const EYE = [16, 16, 24];
  // Painted as grey ramps with the colour in the tint (the gallery's rule: nothing grey by default): the tint is the ramp's mean colour scaled to a top
  // channel of 255, each shade the grey that keeps its brightness along that hue.
  const colours = {};
  const TINTS = {};
  for (const [name, ramp] of Object.entries(RAMPS)) {
    const mean = [0, 1, 2].map((k) => ramp.map(hex).reduce((s, c) => s + c[k], 0) / 4);
    const t = mean.map((m) => Math.round((m * 255) / Math.max(...mean)));
    TINTS[name] = '#' + t.map((n) => n.toString(16).padStart(2, '0')).join('');
    const grey = (c) => { const g = Math.max(0, Math.min(255, Math.round((255 * (c[0] * t[0] + c[1] * t[1] + c[2] * t[2])) / (t[0] * t[0] + t[1] * t[1] + t[2] * t[2])))); return [g, g, g]; };
    const c = ramp.map(hex).map(grey);
    colours[name] = c;
    // an eye: a black oval, 2 by 3, with the ramp's highlight in its top left pixel
    RF.materials['sl_eye_' + name] = (x, y) => (x === 0 && y === 0 ? [0, 255, c[0]] : [0, 255, EYE]);
    RF.materials['sl_none_' + name] = () => [0, 0, c[3]];
  }
  // the side of a layer at height f (0 at the floor, 1 at the tip): light at the top and on the left, shade at the bottom and on the right
  // Inner core hint: layers in the middle third get a slight brightness boost to suggest Tensura's opaque core showing through
  const sideName = (v, f, isCore) => {
    const key = 'sl_side_' + v + '_' + Math.round(f * 20) + (isCore ? '_c' : '');
    if (!RF.materials[key]) {
      const c = colours[v];
      RF.materials[key] = (x, y, w, h, r) => {
        let t = 0.62 * (1 - f) + 0.34 * (x / Math.max(1, w - 1)) + (r() - 0.5) * 0.08 - 0.12;
        // Inner core hint: brighten middle layers slightly
        if (isCore) t = Math.max(0, t - 0.08);
        const i = t < 0.12 ? 0 : t < 0.34 ? 1 : t < 0.66 ? 2 : 3;
        return [0, ALPHA[i], c[i]];
      };
    }
    return key;
  };

  // The top of a layer: only the ring the layer above leaves open is drawn (the inside stays empty, so the jelly does not stack up into an opaque block); the base colour,
  // the light on its left, and on the highest layer the shine, three opaque pixels at the top left. The bottom likewise: only the underside ring past the layer below,
  // and of the lowest layer just its edge (it stands on the floor).
  const ringFace = (v, kind, w, inner, shine) => {
    const key = 'sl_' + kind + '_' + v + '_' + w + '_' + inner + (shine ? '_s' : '');
    if (!RF.materials[key]) {
      const c = colours[v];
      const lo = (w - inner) / 2, hi = lo + inner;
      RF.materials[key] = (x, y, fw, fh) => {
        const edge = x === 0 || y === 0 || x === fw - 1 || y === fh - 1;
        const covered = inner < 0 ? !edge : x >= lo && x < hi && y >= lo && y < hi;
        if (covered) return [0, 0, c[3]];
        if (kind === 'bot') return [0, ALPHA[3], c[3]];
        if (shine && ((x === 1 && y === 1) || (x === 2 && y === 1) || (x === 1 && y === 2))) return [0, 255, c[0]];
        const i = x + y < (fw + fh) * 0.4 ? 1 : 2;
        return [0, ALPHA[i], c[i]];
      };
    }
    return key;
  };
  const layer = (v, y, h, w, H, isCore, below, above) => C([-w / 2, y, -w / 2], [w, h, w], sideName(v, (y + h / 2) / H, isCore),
      { faces: { top: ringFace(v, 'top', w, above, above === 0), bottom: ringFace(v, 'bot', w, below) } });
  const nowhere = (v) => ({ back: 'sl_none_' + v, left: 'sl_none_' + v, right: 'sl_none_' + v, top: 'sl_none_' + v, bottom: 'sl_none_' + v });
  const eyes = (v, y, z) => [-3, 1].map((x) => C([x, y, z], [2, 3, 0.4], 'sl_eye_' + v, { faces: Object.assign({ front: 'sl_eye_' + v }, nowhere(v)) }));
  // Drawn at SCALE (ModelBodies: a body's geometry scale): fine pixels on a small creature, sized after Tensura's slime as a player wears it (measured in the
  // DevShots scene: about 4.7 by 3.9 of a block's sixteenths wide and high, a flat-topped blob). At 0.3 the Droplet is 4.8 by 3.6, the Round 4.2 by 3.3.
  const SCALE = 0.3;
  // the grip: front right, low on the body, so a held item sits half in the slime's side
  const GRIPS = { slime_round: [5, 3, -6], slime_puddle: [7, 2, -8] };
  const body = (name, cubes, v) => {
    const grip = B('held', GRIPS[name] || [6, 3, -7], [], [], [0, 70, 0]);
    RF.specs[name] = { name, kind: 'model', tex: [128, 128], tint: TINTS[v], scale: SCALE, mounts: { root: [B('squash', [0, 0, 0], [], [B('hop', [0, 0, 0], cubes, [grip])])] }, glow: false };
  };
  // one pixel per layer, the widths following the outline of the shape
  const stack = (v, widths, coreStart, coreEnd) => widths.map((w, y) => {
    const isCore = coreStart !== undefined && y >= coreStart && y <= coreEnd;
    return layer(v, y, 1, w, widths.length, isCore, y === 0 ? -1 : Math.min(w, widths[y - 1]), y === widths.length - 1 ? 0 : Math.min(w, widths[y + 1]));
  });

  // DROPLET, merged with Tensura's slime: a low rounded blob (12 high, 16 wide, as Tensura's is about three quarters as high as wide) with a narrower foot, straight
  // sides and a domed top that ends in a small cap, the only hint of a drop's peak. Core hint in the middle layers; the eyes on the full-width belly.
  const DROPLET = [12, 14, 16, 16, 16, 16, 16, 14, 14, 12, 10, 6];
  const droplet = (name, v) => body(name, [...stack(v, DROPLET, 3, 7), ...eyes(v, 4, -8.3)], v);
  droplet('slime_droplet', 'droplet');
  droplet('slime_metal', 'metal');
  droplet('slime_demon', 'demon');
  droplet('slime_god', 'god');
  // ROUND: a ball, a little smaller, with a flat top as Tensura's
  body('slime_round', [...stack('droplet', [8, 12, 14, 14, 14, 14, 14, 12, 12, 10, 8]), ...eyes('droplet', 4, -7.3)], 'droplet');
  // PUDDLE: spread flat, the eyes low on its front
  body('slime_puddle', [...stack('droplet', [16, 18, 18, 18, 18, 16, 12, 6]), ...eyes('droplet', 2, -9.3)], 'droplet');
})();