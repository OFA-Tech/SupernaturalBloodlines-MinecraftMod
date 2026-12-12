// Original storm drake (Veldora, True Dragon), our own model. Load after rf_lib.
// Canon (docs/art/canon/RECHECK.md "Veldora Tempest, Dragon" and the owner-supplied section of veldora-tempest.md): four ivory horns swept back, black steel scales,
// a blue underside and blue wings with dark ribs, orange-red eyes (white-hot as an option), tall jagged spines on the head, neck and back, rows of pale oval spots along
// the neck, back and tail, very large wings. The owner's style direction (2026-12-12): an upright, bipedal, gargoyle-like stance with a broad muscular chest and sculpted
// chest and ab plates, huge wings that reach almost to the ground with a thick leading spar, pale shoulder spike tufts, banded legs and a lot of surface texture.
// The style reference was only looked at; nothing was copied. Colours stay canon: the reference only taught the shading (noise, bands, streaks).
// Every pixel of a painted surface is one of its ramp's four colours exactly: the game finds and recolours the scale, underside and membrane ramps (ShowLooks.paint).
// Bone names drive the animations (BoneMotion): legs leg_bl/leg_br, arms leg_fl/leg_fr (they swing against the legs), strike (the neck lunges on an attack), head,
// tail_*, wing_*_l/_r; the held item sits in the "held" bone of the left-of-model arm.
(function () {
  const RF = window.RF;
  const ramps = {
    midnight: [0x485c80, 0x293955, 0x19243b, 0x10162a],
    plate: [0xe6f7ff, 0xb1cee1, 0x86a8c7, 0x5978a1],
    sail: [0x97cfea, 0x67a9d6, 0x467bb2, 0x2c5088],
    ivory: [0xfffaeb, 0xeaddbd, 0xbfae94, 0x877971],
    coal: [0x364665, 0x222c44, 0x12192c, 0x0a1020],
    // markers, never drawn as they are: the inner and the outer cube of each eye
    eye_in: [0xfe01a1, 0xfe02a2, 0xfe03a3, 0xfe04a4],
    eye_out: [0xfe11b1, 0xfe12b2, 0xfe13b3, 0xfe14b4]
  };
  const px = (c) => [0, 255, [c >> 16, (c >> 8) & 255, c & 255]];
  const SIDE = { top: 0, front: 0, right: 1, left: 1, back: 1, bottom: 2 };
  const hash = (x, y, w, h, face) => ((x * 73 + y * 151 + w * 31 + h * 17 + (face || '').length * 41) >>> 0) % 13;
  // the base shade: lit from the top left, the rim darkest, faces away from the light a shade darker
  const shade = (x, y, w, h, face) => {
    const rim = (x === w - 1 && w > 1) || (y === h - 1 && h > 1);
    const base = rim ? 3 : x + y === 0 ? 0 : x + y < (w + h) * 0.45 ? 1 : 2;
    return Math.min(3, base + (rim ? 0 : Math.min(1, SIDE[face] || 0)));
  };
  // pixel noise: a lighter or a darker fleck now and then, never off the ramp
  // r is the cube's own seeded random, so cubes of the same size are not speckled alike
  const noisy = (i, x, y, w, h, face, r) => {
    const n = r ? Math.floor(r() * 13) : hash(x, y, w, h, face);
    return n === 0 ? Math.max(0, i - 1) : n === 1 || n === 2 ? Math.min(3, i + 1) : i;
  };
  for (const [key, ramp] of Object.entries(ramps)) {
    RF.materials[key] = (x, y, w, h, r, face) => px(ramp[key.startsWith('eye') ? shade(x, y, w, h, 'front') : noisy(shade(x, y, w, h, face), x, y, w, h, face, r)]);
  }
  // black steel scales: a staggered scale grid (each scale's top pixel lit, its lower right dark) over the noise
  const scaleShade = (x, y, w, h, face, r) => {
    let i = noisy(shade(x, y, w, h, face), x, y, w, h, face, r);
    const cx = (x + (Math.floor(y / 2) % 2) * 2) % 4, cy = y % 2;
    if (cy === 0 && cx === 1) i = Math.max(0, i - 1);
    else if (cy === 1 && cx === 3) i = Math.min(3, i + 1);
    return i;
  };
  RF.materials.midnight = (x, y, w, h, r, face) => px(ramps.midnight[scaleShade(x, y, w, h, face, r)]);
  // the spot rows: two marker shades (light, then the darker lower edge of each spot) the game keeps pale (spot_rows) or paints as the scales (plain)
  const SPOT = [0xdfe7f1, 0xb4c3d6];
  // scales with pale oval spots: two rows of 2x2 spots along the top or the back of a part (one row on a narrow face), a row high on each flank
  RF.materials.spotted = (x, y, w, h, r, face) => {
    if ((face === 'top' || face === 'back') && w >= 2) {
      const cols = w >= 6 ? [1, 2, w - 3, w - 2] : [Math.floor(w / 2) - 1, Math.floor(w / 2)];
      if (cols.includes(x) && (y % 4 === 1 || y % 4 === 2)) return px(SPOT[y % 4 === 2 ? 1 : 0]);
    }
    if ((face === 'left' || face === 'right') && h >= 3 && (y === 1 || y === 2) && x % 4 !== 3 && x % 4 !== 0) return px(SPOT[y === 2 ? 1 : 0]);
    return px(ramps.midnight[scaleShade(x, y, w, h, face, r)]);
  };
  // dark legs and arms with blue bands: every fourth row is the underside's blue (so it follows the Underside colour)
  RF.materials.banded = (x, y, w, h, r, face) => {
    if (face !== 'top' && face !== 'bottom' && y % 4 === 1 && h > 3) return px(ramps.plate[Math.min(3, 2 + (SIDE[face] ? 1 : 0) - (x === 0 ? 1 : 0))]);
    return px(ramps.midnight[scaleShade(x, y, w, h, face, r)]);
  };
  // the ab plates: a grid of rounded plates, dark seams between rows and down the middle
  RF.materials.abs = (x, y, w, h, r, face) => {
    if (face !== 'front') return px(ramps.plate[3]);
    const seam = y % 3 === 2 || x === Math.floor(w / 2) || x === 0 || x === w - 1;
    const top = y % 3 === 0;
    return px(ramps.plate[seam ? 3 : top ? 0 : noisy(1, x, y, w, h, face)]);
  };
  // a pec plate: lit top left, a darker lower edge
  RF.materials.pec = (x, y, w, h, r, face) => px(ramps.plate[face !== 'front' ? 3 : y === h - 1 || x === (w > 3 ? w - 1 : -1) ? 3 : y === 0 ? 0 : noisy(1 + (x + y > (w + h) / 2 ? 1 : 0), x, y, w, h, face)]);
  // the thick leading spar of a wing: near-black, mottled with ivory flecks
  RF.materials.spar = (x, y, w, h, r, face) => {
    const n = hash(x, y, w, h, face);
    if (n === 4 || n === 9) return px(ramps.ivory[n === 4 ? 1 : 2]);
    return px(ramps.coal[noisy(shade(x, y, w, h, face), x, y, w, h, face, r)]);
  };

  const B = (n, o, cubes = [], kids = [], r) => ({ n, o, cubes, kids, r });
  const C = (x, y, z, w, h, d, mat = 'midnight') => ({ f: [x, y, z], s: [w, h, d], mat });
  const sides = (fn) => [-1, 1].flatMap((s) => fn((x, y, z, w, h, d, m) => C(s < 0 ? -x - w : x, y, z, w, h, d, m), s));

  // ---- the head: a dark skull with a long snout angled forward and down, a spiky crest, four ivory horns swept back ----
  const face = [C(-3, 25, -10, 6, 5, 5), C(-2, 25, -16, 4, 3, 6), C(-2, 24, -15, 4, 1, 5, 'coal'), C(-3, 29, -10.5, 6, 1, 2, 'coal'),
    ...sides((c) => [c(0.6, 27, -16.1, 1, 1, 1, 'coal'), c(1.4, 23.6, -15.4, 1, 1, 1, 'ivory'), c(1.4, 23.6, -12.6, 1, 1, 1, 'ivory'), c(2, 26, -10.6, 1, 1, 3, 'coal')])];
  // horn styles: swept (long and low), lyre (curving up at the tip), lance (straight and long); two horns a side, both pale ivory
  const crown = ['swept', 'lyre', 'lance'].map((style, i) => B('drake_' + style, [0, 29, -6],
    sides((c) => [c(2, 29, -8, 2, 2, 3, 'ivory'), c(2.5, 29.5, -5, 1, 1, [4, 3, 5][i], 'ivory'), c(2.5, [30, 31, 29.5][i], [-1, -2, 0][i], 1, 1, 2, 'ivory'),
      c(3, 27, -7, 1, 2, 3, 'ivory'), c(3.5, 27.5, -4, 1, 1, [3, 2, 4][i], 'ivory'), c(3.5, [27.5, 28.5, 27.5][i], [-1, -2, 0][i], 1, 1, 2, 'ivory')])));
  // one eye bone: the inner and the outer cube of each eye, in the two marker ramps the eye style paints
  const eyes = B('eyes', [0, 28, -9], sides((c) => [c(1, 27.6, -10.1, 1, 1, 1, 'eye_in'), c(2, 27.6, -10.1, 1, 1, 1, 'eye_out')]));
  // the crest: jagged coal teeth along the top of the skull, behind the brow
  const headSpines = B('drake_tall_head', [0, 30, -8], [0, 1, 2, 3].flatMap((j) => [C(-0.5, 30, -9 + 1.6 * j, 1, 1 + (j % 2), 1, 'coal'), C(-1.5, 30, -8.2 + 1.6 * j, 1, 1, 1, 'coal'), C(0.5, 30, -8.2 + 1.6 * j, 1, 1, 1, 'coal')]));
  const head = B('head', [0, 27, -6], face, [...crown, eyes, headSpines], [-10, 0, 0]);
  // ---- the neck: short and thick out of the top of the chest, leaning forward; spines up its back ----
  const neckSpines = B('drake_tall_neck', [0, 28, -2], [0, 1, 2].map((i) => C(-0.5, 28, -4 + 1.2 * i, 1, 2 - (i % 2), 1, 'coal')));
  const neck = B('strike', [0, 25, -1], [C(-2, 24, -6, 4, 4, 5, 'spotted'), C(-1.5, 23.5, -6.5, 3, 3, 1, 'pec')], [head, neckSpines]);
  // ---- the torso: broad chest, narrow waist, sculpted chest and ab plates, pale spike tufts on the shoulders ----
  const body = [C(-5, 10, -2, 10, 4, 5, 'spotted'), C(-4, 14, -2, 8, 5, 5, 'spotted'), C(-6, 19, -3, 12, 7, 7, 'spotted'),
    C(-3, 13, -3, 6, 6, 1, 'abs'), C(-5, 20, -4, 4, 5, 1, 'pec'), C(1, 20, -4, 4, 5, 1, 'pec'), C(-3, 10.5, -3, 6, 3, 1, 'abs'),
    ...sides((c) => [c(5, 25, -2, 2, 3, 2, 'ivory'), c(6, 27, -1, 1, 3, 1, 'ivory'), c(4, 26, 0, 2, 2, 2, 'ivory'), c(5, 28, 1, 1, 2, 1, 'ivory'), c(7, 24, 0, 1, 3, 1, 'ivory')])];
  // ---- the limbs: banded legs with pale toe claws; arms with pale claws, the held item in one hand ----
  const limbs = sides((c, s) => {
    const end = s < 0 ? 'r' : 'l';
    const toes = [0, 1.5, 3].map((i) => c(2 + i, 0, -4, 1, 1, 1, 'ivory'));
    const fingers = [0, 1, 2].map((i) => c(6.5 + i, 9, -3.5, 1, 1, 1, 'ivory'));
    return [B('leg_b' + end, [s * 3.5, 12, 1], [c(2, 7, -1, 4, 6, 4, 'banded'), c(2.5, 2, 0, 3, 5, 3, 'banded'), c(2, 0, -3, 4, 2, 5), ...toes]),
      B('leg_f' + end, [s * 6.5, 25, 0], [c(6, 22, -2, 3, 4, 4), c(6.5, 17, -1.5, 3, 5, 3, 'banded'), c(6.5, 12, -2.5, 3, 5, 3, 'banded'), c(6.5, 10, -3, 3, 2, 3), ...fingers],
        // the grip of a held item, in this hand: it follows the arm through the walk
        s > 0 ? [B('held', [8, 10, -2], [], [], [0, 70, 0])] : [])];
  });
  // ---- back spines: jagged, ridge, saw, and the tall jagged ones of the reference art (high teeth with hooked tips, falling in size down the back) ----
  const backSpines = (kind, depth, hook) => B('drake_' + kind, [0, 20, 4], [0, 1, 2, 3, 4].flatMap((k) => {
    const y = 25 - k * 3, d = depth[k];
    const out = [C(-1, y - 1, 4, 2, 2, d, 'coal'), C(-0.5, y, 4 + d - 1, 1, 1, 1, 'coal')];
    if (hook) out.push(C(-0.5, y + 1, 4 + d - 1, 1, 1, 1, 'coal'), C(-0.5, y + 2, 4 + d - 2, 1, 1, 1, 'coal'));
    return out;
  }));
  const spines = [backSpines('jagged', [3, 4, 3, 3, 2], false), backSpines('ridge', [1, 1, 1, 1, 1], false), backSpines('saw', [4, 3, 2, 3, 2], false),
    backSpines('tall', [5, 6, 5, 4, 3], true)];
  // ---- the tail: from the hips back to the ground, spotted, a spike on every segment and an ivory point at the tip ----
  const tails = ['spined', 'rising', 'low'].map((kind, i) => B('tail_' + kind, [0, 11, 3], [0, 1, 2, 3, 4].flatMap((k) => {
    const w = [4, 3, 3, 2, 2][k], y = [10 - 1.6 * k, 10 - 0.4 * k, 9 - 2 * k][i], z = 3 + 3 * k;
    const out = [C(-w / 2, y, z, w, w, 3, 'spotted'), C(-0.5, y + w, z + 1, 1, 2, 1, k % 2 ? 'ivory' : 'coal')];
    if (k === 4) out.push(C(-0.5, y, z + 3, 1, 1, 2, 'ivory'));
    return out;
  })));
  // ---- the wings: huge, from the upper back almost to the ground. The membrane is ONE plate whose silhouette is the texture's alpha (as RF.batWing), blue with
  // lighter streaks; a thick mottled leading spar runs out along the top and down the outer edge, dark finger ribs fan down from the wrist ----
  const wing = (kind, cfg) => [-1, 1].map((s) => {
    const k = cfg.k;
    const P = (pts) => pts.map(([u, v]) => [Math.round(u * k), Math.round(v * k)]);
    const topPts = P([[0, 1], [9, 7], [14, 5]]);
    const wrist = topPts[1];
    const tips = P([[14, -20], [10, -17], [5, -13]]);
    const base = P([[0, -8]])[0];
    const lower = [base, ...[...tips].sort((a, b) => a[0] - b[0])];
    const W = Math.max(...tips.map((t) => t[0])) + 1;
    const scallop = Math.max(1, Math.round(2 * k));
    const interp = (pts, u) => {
      for (let i = 0; i + 1 < pts.length; i++) {
        const [u0, v0] = pts[i], [u1, v1] = pts[i + 1];
        if (u >= u0 && u <= u1) return u1 === u0 ? v1 : v0 + ((v1 - v0) * (u - u0)) / (u1 - u0);
      }
      return pts[pts.length - 1][1];
    };
    const bottomAt = (u) => {
      for (let i = 0; i + 1 < lower.length; i++) {
        const [u0, v0] = lower[i], [u1, v1] = lower[i + 1];
        if (u >= u0 && u <= u1) {
          const t = u1 === u0 ? 0 : (u - u0) / (u1 - u0);
          return v0 + (v1 - v0) * t + (i === 0 ? 0 : scallop * Math.sin(Math.PI * t));
        }
      }
      return lower[lower.length - 1][1];
    };
    const vmin = Math.floor(Math.min(...lower.map((p) => p[1]))) - 1;
    const vmax = Math.max(...topPts.map((p) => p[1]));
    const H = vmax - vmin + 1;
    const flip = s < 0;
    const mat = 'vw_' + kind + (s > 0 ? '_l' : '_r');
    RF.materials[mat] = (x, y, w, h, r, face) => {
      let u = x;
      if ((face === 'back') !== flip) u = w - 1 - x;
      const v = vmax - y;
      if (face !== 'front' && face !== 'back') return [0, 0, [0, 0, 0]];
      const top = interp(topPts, u), bot = bottomAt(u);
      if (v > top + 0.5 || v < bot - 0.5) return [0, 0, [0, 0, 0]];
      const edge = v - bot < 1.2;
      let i = edge ? 3 : top - v < 2.5 ? 0 : v > (top + bot) / 2 ? 1 : 2;
      // lighter streaks running down and out from the wrist, and a little noise
      if (!edge && i > 0 && ((u * 2 + v * 3) % 11 === 0 || (u * 2 + v * 3) % 11 === 1)) i -= 1;
      else if (!edge && hash(u, v, w, h, face) === 0) i = Math.min(3, i + 1);
      return px(ramps.sail[i]);
    };
    const y0 = cfg.y0;
    const xOf = (u) => (s > 0 ? 4 + u : -5 - u);
    const cubes = [{ f: [s > 0 ? 4 : -4 - W, y0 + vmin, 3.5], s: [W, H, 1], mat }];
    // the top spar, two pixels thick, its outer end a pale tip
    for (let u = 0; u < W; u++) cubes.push({ f: [xOf(u), y0 + Math.round(interp(topPts, u)) - 1, 3.2], s: [1, 2, 1], mat: u === W - 1 ? 'ivory' : 'spar' });
    // the leading spar down the outer edge, two pixels wide, with a pale point at the bottom
    const outer = tips[0];
    const n = Math.max(Math.abs(outer[0] - wrist[0]), Math.abs(outer[1] - wrist[1]));
    for (let i = 0; i <= n; i++) {
      const u = Math.round(wrist[0] + ((outer[0] - wrist[0]) * i) / n), v = Math.round(wrist[1] + ((outer[1] - wrist[1]) * i) / n);
      cubes.push({ f: [s > 0 ? 3 + u : -5 - u, y0 + v - 0.5, 3.1], s: [2, 1, 1], mat: i === n ? 'ivory' : 'spar' });
    }
    // dark finger ribs from the wrist to the other tips
    for (const [tu, tv] of tips.slice(1)) {
      const m = Math.max(Math.abs(tu - wrist[0]), Math.abs(tv - wrist[1]));
      for (let i = 1; i <= m; i++) {
        const u = Math.round(wrist[0] + ((tu - wrist[0]) * i) / m), v = Math.round(wrist[1] + ((tv - wrist[1]) * i) / m);
        cubes.push({ f: [xOf(u), y0 + v - 0.5, 3.3], s: [1, 1, 1], mat: 'coal' });
      }
    }
    return { n: 'wing_' + kind + (s < 0 ? '_r' : '_l'), o: [4 * s, y0, 3.5], r: [0, s * cfg.turn, 0], cubes };
  });
  // great (the reference art's, the largest the two-block box allows), bat, high arch, mantle (folded back)
  const wings = [...wing('great', { k: 1, y0: 24, turn: 16 }), ...wing('bat', { k: 0.8, y0: 24, turn: 24 }), ...wing('falcon', { k: 0.85, y0: 25, turn: 40 }),
    ...wing('mantle', { k: 0.7, y0: 23, turn: 62 })];
  RF.specs = RF.specs || {};
  RF.specs.storm_drake = { name: 'storm_drake', kind: 'model', tex: [512, 256], tint: '#ffffff',
    mounts: { root: [B('torso', [0, 12, 1], body, [neck, ...limbs, ...tails, ...spines, ...wings])] } };
})();
