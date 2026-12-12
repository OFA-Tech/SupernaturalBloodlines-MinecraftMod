// The slime bodies (Rimuru's line): a soft droplet, a round one and a puddle in the blue ramp, and the droplet in the silver, deep blue and gold-white ramps. Painted in real
// colours (docs/art/style-guide.md: four shades per ramp, light from the top left, the two black eyes the one pure black on the body), white tint. Run through rf_lib.js.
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
  const ALPHA = [255, 240, 224, 220];
  const EYE = [16, 16, 24];
  const colours = {};
  for (const [name, ramp] of Object.entries(RAMPS)) {
    const c = ramp.map(hex);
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
  const sideName = (v, f) => {
    const key = 'sl_side_' + v + '_' + Math.round(f * 20);
    if (!RF.materials[key]) {
      const c = colours[v];
      RF.materials[key] = (x, y, w, h, r) => {
        const t = 0.62 * (1 - f) + 0.34 * (x / Math.max(1, w - 1)) + (r() - 0.5) * 0.08 - 0.12;
        const i = t < 0.12 ? 0 : t < 0.34 ? 1 : t < 0.66 ? 2 : 3;
        return [0, ALPHA[i], c[i]];
      };
    }
    return key;
  };

  const layer = (v, y, h, w, H) => C([-w / 2, y, -w / 2], [w, h, w], sideName(v, (y + h / 2) / H), { faces: { top: 'sl_top_' + v, bottom: 'sl_bot_' + v } });
  const nowhere = (v) => ({ back: 'sl_bot_' + v, left: 'sl_bot_' + v, right: 'sl_bot_' + v, top: 'sl_bot_' + v, bottom: 'sl_bot_' + v });
  const eyes = (v, y, z) => [-3, 1].map((x) => C([x, y, z], [2, 3, 0.4], 'sl_eye_' + v, { faces: Object.assign({ front: 'sl_eye_' + v }, nowhere(v)) }));
  const body = (name, cubes) => {
    const grip = B('held', name === 'slime_puddle' ? [6, 3, -6] : [5, 4, -4], [], [], [0, 70, 0]);
    RF.specs[name] = { name, kind: 'model', tex: [128, 128], tint: '#ffffff', mounts: { root: [B('squash', [0, 0, 0], [], [B('hop', [0, 0, 0], cubes, [grip])])] }, glow: false };
  };
  // one pixel per layer, the widths following the outline of the shape: a wide soft belly, a rounded shoulder, a small tip
  const stack = (v, widths) => widths.map((w, y) => layer(v, y, 1, w, widths.length));

  const DROPLET = [8, 10, 10, 10, 10, 10, 9, 9, 8, 7, 5, 4, 2];
  const droplet = (name, v) => body(name, [...stack(v, DROPLET), ...eyes(v, 4, -5.3)]);
  droplet('slime_droplet', 'droplet');
  droplet('slime_metal', 'metal');
  droplet('slime_demon', 'demon');
  droplet('slime_god', 'god');
  body('slime_round', [...stack('droplet', [6, 8, 10, 10, 10, 10, 10, 10, 8, 6]), ...eyes('droplet', 4, -5.3)]);
  body('slime_puddle', [...stack('droplet', [12, 14, 14, 12, 8, 4]), ...eyes('droplet', 2, -7.3)]);
})();
