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
  // Merged translucency: closer to Tensura's alpha 133/255 (~52%), uniform across layers
  const ALPHA = [220, 180, 150, 140];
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
    // the top of a layer: the base colour, the light on its left, a glint of two pixels on the highest ones
    RF.materials['sl_top_' + name] = (x, y, w, h) => {
      const glint = (x === 1 && y === 1) || (x === 2 && y === 1) || (x === 1 && y === 2);
      const i = glint ? 0 : x + y < (w + h) * 0.4 ? 1 : 2;
      return [0, i === 0 ? 255 : ALPHA[i], c[i]];
    };
    RF.materials['sl_bot_' + name] = () => [0, ALPHA[3], c[3]];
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

  const layer = (v, y, h, w, H, isCore) => C([-w / 2, y, -w / 2], [w, h, w], sideName(v, (y + h / 2) / H, isCore), { faces: { top: 'sl_top_' + v, bottom: 'sl_bot_' + v } });
  const nowhere = (v) => ({ back: 'sl_bot_' + v, left: 'sl_bot_' + v, right: 'sl_bot_' + v, top: 'sl_bot_' + v, bottom: 'sl_bot_' + v });
  const eyes = (v, y, z) => [-3, 1].map((x) => C([x, y, z], [2, 3, 0.4], 'sl_eye_' + v, { faces: Object.assign({ front: 'sl_eye_' + v }, nowhere(v)) }));
  const body = (name, cubes, v) => {
    const grip = B('held', name === 'slime_puddle' ? [8, 4, -8] : [5, 4, -4], [], [], [0, 70, 0]);
    RF.specs[name] = { name, kind: 'model', tex: [128, 128], tint: TINTS[v], mounts: { root: [B('squash', [0, 0, 0], [], [B('hop', [0, 0, 0], cubes, [grip])])] }, glow: false };
  };
  // one pixel per layer, the widths following the outline of the shape
  const stack = (v, widths, coreStart, coreEnd) => widths.map((w, y) => {
    const isCore = coreStart !== undefined && y >= coreStart && y <= coreEnd;
    return layer(v, y, 1, w, widths.length, isCore);
  });

  // MERGED DROPLET: wider and taller than stage 3, with Tensura's stepped-silhouette feel smoothed out.
  // Base is wide (14), belly stays wide (16) for several layers like Tensura's main body, then narrows
  // through a shoulder step (12→10) before tapering to the tip. Total height 17 vs stage 3's 13.
  // Core hint layers 5-11 (the middle third where Tensura's opaque core shows through).
  const DROPLET = [10, 12, 14, 14, 16, 16, 16, 16, 16, 16, 14, 12, 10, 8, 6, 4, 2];
  const droplet = (name, v) => body(name, [...stack(v, DROPLET, 5, 11), ...eyes(v, 6, -8.3)], v);
  droplet('slime_droplet', 'droplet');
  droplet('slime_metal', 'metal');
  droplet('slime_demon', 'demon');
  droplet('slime_god', 'god');
  // ROUND: scaled up proportionally from stage 3
  body('slime_round', [...stack('droplet', [8, 10, 12, 14, 14, 14, 14, 14, 12, 10, 8]), ...eyes('droplet', 5, -7.3)], 'droplet');
  // PUDDLE: scaled up proportionally from stage 3
  body('slime_puddle', [...stack('droplet', [14, 16, 18, 16, 12, 8, 4]), ...eyes('droplet', 3, -9.3)], 'droplet');
})();