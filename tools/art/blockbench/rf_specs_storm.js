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
    eye_out: [0xfe11b1, 0xfe12b2, 0xfe13b3, 0xfe14b4],
    // the white spikes of the reference look (never recoloured)
    spike: [0xffffff, 0xdfe9f6, 0xb3c3da, 0x7787a3],
    // channels of their own, so a Scales preset can recolour them (ShowLooks.paint): the leg and forearm armour, the head, its blue speckle, the wing veins (glow)
    armour: [0x33435f, 0x202a41, 0x111829, 0x091020],
    head: [0x34445f, 0x212b43, 0x11182b, 0x0a0f1f],
    speck: [0x6aaad5, 0x4a7db1],
    vein: [0xc8e9fb, 0xa9d6f0]
  };
  // Grey ramp values per part: PartRamps maps grey 252-part to ramp index 0, 252-48-part to index 1, etc.
  // storm_drake has 13 parts: midnight(0), plate(1), sail(2), ivory(3), coal(4), spot(5), eye_in(6), eye_out(7), spike(8), armour(9), head(10), speck(11), vein(12)
  const GREY = {
    midnight: [252, 204, 156, 108], plate: [251, 203, 155, 107], sail: [250, 202, 154, 106],
    ivory: [249, 201, 153, 105], coal: [248, 200, 152, 104], spot: [247, 199],
    eye_in: [246], eye_out: [245], spike: [244, 196, 148, 100],
    armour: [243, 195, 147, 99], head: [242, 194, 146, 98], speck: [241, 193], vein: [240, 192]
  };
  // Returns [0, 255, [g,g,g]] so rf_offline.js paints the exact grey without FACE_LIGHT scaling
 const g = (part, idx) => { const v = GREY[part][idx] ?? GREY[part][0]; return [0, 255, [v, v, v]]; };
  const SIDE = { top: 0, front: 0, right: 1, left: 1, back: 1, bottom: 2 };
  const hash = (x, y, w, h, face) => ((x * 73 + y * 151 + w * 31 + h * 17 + (face || '').length * 41) >>> 0) % 13;
  const shade = (x, y, w, h, face) => {
    const rim = (x === w - 1 && w > 1) || (y === h - 1 && h > 1);
    const base = rim ? 3 : x + y === 0 ? 0 : x + y < (w + h) * 0.45 ? 1 : 2;
    return Math.min(3, base + (rim ? 0 : Math.min(1, SIDE[face] || 0)));
  };
  const noisy = (i, x, y, w, h, face, r) => {
    const n = r ? Math.floor(r() * 13) : hash(x, y, w, h, face);
    return n === 0 ? Math.max(0, i - 1) : n === 1 || n === 2 ? Math.min(3, i + 1) : i;
  };
  // Base materials: map ramp name to grey part
  const PART_MAP = { midnight: 'midnight', plate: 'plate', sail: 'sail', ivory: 'ivory', coal: 'coal', eye_in: 'eye_in', eye_out: 'eye_out', spike: 'spike', armour: 'armour', head: 'head', speck: 'speck', vein: 'vein' };
  for (const key of Object.keys(ramps)) {
    const part = PART_MAP[key] || key;
    RF.materials[key] = (x, y, w, h, r, face) => g(part, key.startsWith('eye') ? shade(x, y, w, h, 'front') : noisy(shade(x, y, w, h, face), x, y, w, h, face, r));
  }
  const scaleShade = (x, y, w, h, face, r) => {
    let i = noisy(shade(x, y, w, h, face), x, y, w, h, face, r);
    const cx = (x + (Math.floor(y / 2) % 2) * 2) % 4, cy = y % 2;
    if (cy === 0 && cx === 1) i = Math.max(0, i - 1);
    else if (cy === 1 && cx === 3) i = Math.min(3, i + 1);
    if (h > 4 && y % 5 === 0) i = Math.min(3, i + 1);
    const n = r ? Math.floor(r() * 17) : hash(x, y, w, h, face + 'scale');
    if (n === 0) i = Math.max(0, i - 1);
    else if (n >= 14) i = Math.min(3, i + 1);
    return i;
  };
  RF.materials.midnight = (x, y, w, h, r, face) => g('midnight', scaleShade(x, y, w, h, face, r));
  // the spot rows: two marker shades (light, then the darker lower edge of each spot) the game keeps pale (spot_rows) or paints as the scales (plain)
  // scales with pale oval spots: spot part (5) for spots, midnight for the rest
  RF.materials.spotted = (x, y, w, h, r, face) => {
    if ((face === 'top' || face === 'back') && w >= 2) {
      const cols = w >= 6 ? [1, 2, w - 3, w - 2] : [Math.floor(w / 2) - 1, Math.floor(w / 2)];
      if (cols.includes(x) && (y % 4 === 1 || y % 4 === 2)) return g('spot', y % 4 === 2 ? 1 : 0);
    }
    if ((face === 'left' || face === 'right') && h >= 3 && (y === 1 || y === 2) && x % 4 !== 3 && x % 4 !== 0) return g('spot', y === 2 ? 1 : 0);
    return g('midnight', scaleShade(x, y, w, h, face, r));
  };
  // the reference's black armour plates on the legs and forearms: a lit top edge, a darker body, the far edge darkest, and a blue seam (the membrane's blue) between plates
  RF.materials.banded = (x, y, w, h, r, face) => {
    if (face === 'top' || face === 'bottom') return g('armour', noisy(1, x, y, w, h, face, r));
    const row = y % 4;
    if (row === 3 && h > 3) return g('sail', x === 0 || x === w - 1 ? 2 : 1);
    let i = x === w - 1 && w > 2 ? 3 : row === 0 ? 0 : row === 1 ? 1 : 2;
    if (SIDE[face]) i = Math.min(3, i + 1);
    return g('armour', noisy(i, x, y, w, h, face, r));
  };
  // the ab plates: sculpted rounded plates with dark seams, highlight ridges and noise
  RF.materials.abs = (x, y, w, h, r, face) => {
    if (face !== 'front') return g('plate', 3);
    const seam = y % 3 === 2 || x === Math.floor(w / 2) || x === 0 || x === w - 1;
    const top = y % 3 === 0;
    let i = seam ? 3 : top ? 0 : noisy(1, x, y, w, h, face);
    if (!seam && y % 3 === 1 && w > 3) i = Math.max(0, i - 1);
    if (!seam && !top) {
      const n = r ? Math.floor(r() * 11) : hash(x, y, w, h, face + 'abs');
      if (n === 0) i = Math.max(0, i - 1);
      else if (n >= 9) i = Math.min(2, i + 1);
    }
    return g('plate', i);
  };
  // a pec plate: sculpted with a highlight arc, darker lower and outer edge, noise
  RF.materials.pec = (x, y, w, h, r, face) => {
    if (face !== 'front') return g('plate', 3);
    const edge = y === h - 1 || x === (w > 3 ? w - 1 : -1) || x === 0;
    let i = edge ? 3 : y === 0 ? 0 : noisy(1 + (x + y > (w + h) / 2 ? 1 : 0), x, y, w, h, face);
    if (!edge && x < w * 0.5 && y < h * 0.4) i = Math.max(0, i - 1);
    if (!edge) {
      const n = r ? Math.floor(r() * 11) : hash(x, y, w, h, face + 'pec');
      if (n === 0) i = Math.max(0, i - 1);
      else if (n >= 9) i = Math.min(2, i + 1);
    }
    return g('plate', i);
  };
  // the thick leading spar: ivory mottling over coal bone grain
  RF.materials.spar = (x, y, w, h, r, face) => {
    const n = r();
    if (n < .38) {
      const ni = n < .10 ? 0 : n < .22 ? 1 : 2;
      return g('ivory', ni);
    }
    let i = noisy(shade(x, y, w, h, face), x, y, w, h, face, r);
    if (h > 2 && y % 3 === 0) i = Math.min(3, i + 1);
    if (w > 2 && x >= w - 2) i = Math.max(0, i - 1);
    return g('coal', i);
  };

  // the pale muscle: sculpted with fibre grooves, highlights and noise
  RF.materials.muscle = (x, y, w, h, r, face) => {
    let i = noisy(shade(x, y, w, h, face), x, y, w, h, face, r);
    if (face !== 'top' && face !== 'bottom') {
      if (x % 3 === 2 && w > 3) i = Math.min(3, i + 1);
      if (h > 4 && y % 4 === 0) i = Math.min(3, i + 1);
      if (x < w * 0.4 && y < h * 0.35) i = Math.max(0, i - 1);
      const n = r ? Math.floor(r() * 13) : hash(x, y, w, h, face + 'muscle');
      if (n === 0) i = Math.max(0, i - 1);
      else if (n >= 11) i = Math.min(3, i + 1);
    }
    return g('plate', Math.min(2, i));
  };
  // the flesh between the muscle plates: the underside's darker shades with fibre grooves, so the pecs and abs (lit) stand out from it
  RF.materials.flesh = (x, y, w, h, r, face) => {
    let i = Math.max(1, noisy(shade(x, y, w, h, face), x, y, w, h, face, r));
    if (face !== 'top' && face !== 'bottom' && (x % 3 === 1 || y % 3 === 2)) i = Math.min(3, i + 1);
    return g('plate', i);
  };
  // a small muscle plate (an ab, a serratus ridge, a throat plate): lit top edge, mid body, a dark lower and outer edge
  RF.materials.ab = (x, y, w, h, r, face) => {
    if (face === 'top') return g('plate', 0);
    if (face !== 'front' && face !== 'bottom') return g('plate', 2);
    return g('plate', face === 'bottom' || y === h - 1 && h > 1 || x === w - 1 && w > 2 ? 2 : y === 0 ? 0 : noisy(1, x, y, w, h, face, r) > 1 ? 1 : 0);
  };
  // the head: black, speckled with the membrane's blue
  RF.materials.speckle = (x, y, w, h, r, face) => {
    const i = noisy(shade(x, y, w, h, face), x, y, w, h, face, r);
    const n = r ? Math.floor(r() * 19) : hash(x, y, w, h, face + 'speck');
    if (n < 4) return g('speck', n < 2 ? 0 : 1);
    return g('head', n >= 17 ? Math.max(0, i - 1) : i);
  };
  const B = (n, o, cubes = [], kids = [], r) => ({ n, o, cubes, kids, r });
  const C = (x, y, z, w, h, d, mat = 'midnight', faces) => ({ f: [x, y, z], s: [w, h, d], mat, ...(faces ? { faces } : {}) });
  const sides = (fn) => [-1, 1].flatMap((s) => fn((x, y, z, w, h, d, m, f) => C(s < 0 ? -x - w : x, y, z, w, h, d, m, f), s));
  const PALE = { back: 'spotted', top: 'spotted' };

  // The reference's build, measured on the owner's 11 views (feet to wing tip is 32, two blocks): a hunched gargoyle on thick banded legs, the chest leaning
  // forward over them, a long neck that rises from the shoulders and arcs down to a low head well in front of the chest, a long level tail as long as the body,
  // and tall wings whose wrist stands over the head and whose outer finger runs back down almost to the ground.

  // ---- the head: black with blue speckle, a long snout angled down, a spiky crest, four ivory horns swept back ----
  const face = [C(-3, 17.5, -17.5, 6, 4.5, 5.5, 'speckle'), C(-2.2, 17.5, -21.5, 4.4, 2.5, 4, 'speckle'), C(-3.2, 21, -17.8, 6.4, 1.2, 2.5, 'head'),
    C(-2, 16.5, -21, 4, 1, 8, 'head'),
    ...sides((c) => [c(0.5, 19.8, -21.6, 0.8, 0.5, 0.8, 'head'), c(1.3, 16.9, -20.8, 0.6, 0.8, 0.6, 'ivory'), c(1.3, 16.9, -18.4, 0.6, 0.8, 0.6, 'ivory'),
      c(3, 18, -15, 1, 1, 2.5, 'head')])];
  // horn styles: swept (long and low), lyre (the tips curve up), lance (straight and long); two horns a side, all ivory, three tapering segments each
  const crown = ['swept', 'lyre', 'lance'].map((style, i) => {
    const rise = [[0, 0.6, 1.1], [0, 1.2, 2.6], [0, 0.4, 0.8]][i], len = [3, 3, 4][i];
    return B('drake_' + style, [0, 21, -13], sides((c) => [
      c(1.5, 21.4, -14.5, 1.5, 1.5, 3, 'ivory'), c(1.7, 21.6 + rise[1], -14.5 + 3, 1.1, 1.1, len, 'ivory'), c(1.9, 21.8 + rise[2], -14.5 + 3 + len, 0.8, 0.8, 2.5, 'ivory'),
      c(2.8, 19.4, -14, 1.3, 1.3, 3, 'ivory'), c(3.1, 19.6 + rise[1] * 0.7, -11, 1, 1, len - 0.5, 'ivory'), c(3.3, 19.8 + rise[2] * 0.7, -11 + len - 0.5, 0.7, 0.7, 2, 'ivory')]));
  });
  // one eye bone: the inner and the outer cube of each eye, in the two marker ramps the eye style paints
  const eyes = B('eyes', [0, 20.5, -17.5], sides((c) => [c(1.4, 20, -17.65, 1, 1, 1, 'eye_in'), c(2.4, 20, -17.65, 1, 1, 1, 'eye_out')]));
  // the crest: jagged white teeth along the top of the skull, behind the brow
  const headSpines = B('drake_tall_head', [0, 22, -15], [0, 1, 2, 3].flatMap((j) => [C(-0.5, 22, -17 + 1.4 * j, 1, 1 + (j % 2), 1, 'spike'),
    C(-1.6, 22, -16.3 + 1.4 * j, 1, 0.8, 1, 'spike'), C(0.6, 22, -16.3 + 1.4 * j, 1, 0.8, 1, 'spike')]));
  // the head is held level at about shoulder height, well in front of the chest, at the end of the long neck (owner 2026-12-13: the reference's deep S, rising then
  // hanging the head low beside the chest, read as broken in game): drawn at the shoulder line above, moved up and forward
  const shift = (b, dy, dz) => { b.o = [b.o[0], b.o[1] + dy, b.o[2] + dz]; b.cubes.forEach((c) => (c.f = [c.f[0], c.f[1] + dy, c.f[2] + dz])); b.kids.forEach((k) => shift(k, dy, dz)); return b; };
  const head = shift(B('head', [0, 21, -12.5], face, [...crown, eyes, headSpines], [0, 0, 0]), 5.5, -4.5);
  // ---- the neck: long and nearly straight, rising gently forward out of the shoulders to the head; pale throat plates under it, tall spines along its crest ----
  const NECK = [[1.95, 19.6, -6, 3.8, 4.5], [1.8, 20.5, -9.5, 3.6, 4], [1.65, 21.4, -12.5, 3.4, 3.8], [1.55, 22.2, -15.5, 3.2, 3.8], [1.5, 22.9, -18, 3, 3.2]];
  const neckSpines = B('drake_tall_neck', [0, 25, -6], [[-4, 23.4, 2], [-7.7, 24.1, 2.5], [-10.8, 24.8, 2.5], [-13.8, 25.4, 2], [-16.6, 25.9, 1.5]]
    .map(([z, y, h]) => C(-0.5, y, z, 1, h, 1.2, 'spike')));
  const neck = B('strike', [0, 21, -2], [...NECK.map(([hw, y, z, h, d]) => C(-hw, y, z, 2 * hw, h, d, 'spotted', { bottom: 'flesh' })),
    ...NECK.slice(0, 4).map(([hw, y, z, h, d]) => C(-hw + 0.4, y - 0.6, z + 0.3, 2 * hw - 0.8, 0.8, d - 0.6, 'ab'))], [head, neckSpines]);
  // ---- the torso: a V from broad shoulders to a narrow waist; the ribcage is darker flesh so the sculpted pecs, the six ab plates and the serratus ridges stand out ----
  const body = [C(-4, 10, -1.5, 8, 4, 5, 'spotted'), C(-3, 13.5, -2, 6, 4, 4.5, 'flesh', PALE), C(-4, 17, -3, 8, 3, 5.5, 'flesh', PALE),
    C(-4.75, 20, -3.2, 9.5, 3, 5.7, 'flesh', PALE), C(-4, 22.5, -2.5, 8, 1.5, 5, 'spotted'),
    ...sides((c) => [
      // a pec: the main slab, fuller at the top inner corner, with a lip along the bottom
      c(0.3, 19, -4.2, 4, 3.6, 1.2, 'pec'), c(0.3, 19.8, -4.6, 2.6, 2.6, 0.5, 'pec'), c(0.7, 18.6, -3.9, 3.2, 0.6, 0.9, 'pec'),
      // three rows of ab plates either side of the midline, and the serratus ridges on the flank
      ...[15.5, 14.1, 12.7].map((y) => c(0.25, y, -2.8, 1.9, 1.2, 0.8, 'ab')),
      ...[14.5, 15.8, 17.1].map((y) => c(3, y, -2.4, 0.6, 0.8, 2, 'ab')),
      // the deltoid with its cap, and the pale spike tufts over it
      c(4.5, 18.5, -2.8, 2.8, 4, 4.2, 'muscle', { top: 'muscle', back: 'spotted' }), c(4.7, 22.5, -2.4, 2.3, 0.8, 3.4, 'muscle'),
      c(5.5, 23.3, -2, 1, 2, 1, 'spike'), c(7, 23.3, -0.6, 1, 3, 1, 'spike'), c(6, 23.3, 0.8, 1, 1.5, 1, 'spike'), c(7.6, 22.3, -2.6, 1, 2, 1, 'spike'),
      c(4, 11.5, 1, 1, 1, 2, 'armour')])];
  // ---- the limbs: thick armoured legs on big clawed feet; muscled arms hanging forward, armoured forearms, black clawed hands, the held item in one ----
  const limbs = sides((c, s) => {
    const end = s < 0 ? 'r' : 'l';
    const toes = [0, 1.6, 3.2].map((i) => c(2.3 + i, 0, -5, 1, 1, 1.2, 'ivory'));
    const claws = [0, 1, 2].map((i) => c(6.1 + i, 7, -4.4, 0.8, 1.6, 0.8, 'ivory'));
    return [B('leg_b' + end, [s * 3.5, 12, 1], [c(2, 6.5, -2, 4.5, 5.5, 5, 'banded'), c(2.5, 2, -1, 3.5, 5, 3.5, 'banded'), c(2, 0, -4, 4.5, 2, 5.5, 'armour'), c(6.5, 9, 0, 1, 1, 1.5, 'spike'),
      c(6.2, 4, 0, 0.8, 0.8, 1.2, 'spike'), ...toes]),
      B('leg_f' + end, [s * 6.5, 21.5, -1], [c(5.8, 15, -2.5, 3.2, 5.5, 3.2, 'muscle'), c(6, 10.5, -3.4, 2.8, 5, 2.8, 'banded'), c(5.9, 8.5, -3.8, 3, 2, 3, 'armour'), ...claws],
        // the grip of a held item, in this hand: it follows the arm through the walk
        s > 0 ? [B('held', [7.5, 9, -2.5], [], [], [0, 70, 0])] : [])];
  });
  // ---- back spines down the hunched back: jagged, ridge, saw, and the tall hooked teeth of the reference art, falling in size towards the hips ----
  const backSpines = (kind, depth, hook) => B('drake_' + kind, [0, 18, 3], [0, 1, 2, 3, 4].flatMap((k) => {
    const y = 23 - k * 2.5, z = [2.5, 2, 2, 2.5, 3.5][k], d = depth[k];
    const out = [C(-1, y - 1, z, 2, 2, d, 'spike'), C(-0.5, y, z + d - 1, 1, 1, 1, 'spike')];
    if (hook) out.push(C(-0.5, y + 1, z + d - 1, 1, 1, 1, 'spike'), C(-0.5, y + 2, z + d - 2, 1, 1, 1, 'spike'));
    return out;
  }));
  const spines = [backSpines('jagged', [3, 4, 3, 3, 2], false), backSpines('ridge', [1, 1, 1, 1, 1], false), backSpines('saw', [4, 3, 2, 3, 2], false),
    backSpines('tall', [4, 5, 4, 3, 2], true)];
  // ---- the tail: long and level from the hips, spotted on top, pale beneath, a spike on every segment and a three-pronged tip ----
  const tails = ['spined', 'rising', 'low'].map((kind, i) => B('tail_' + kind, [0, 12, 3.5], [0, 1, 2, 3, 4, 5, 6, 7].flatMap((k) => {
    const w = [4, 3.6, 3.2, 2.8, 2.4, 2, 1.7, 1.4][k], y = [12 - 0.2 * k, 12 + 0.6 * k, 11 - 1.3 * k][i], z = 3.5 + 3 * k;
    const out = [C(-w / 2, y - w / 2, z, w, w, 3, 'spotted', { bottom: 'muscle' }), C(-0.5, y + w / 2, z + 1, 1, 1.6 - k * 0.12, 1, 'spike')];
    if (k === 7) out.push(C(-0.5, y - 0.5, z + 3, 1, 1, 2.5, 'spike'), C(-1.7, y - 0.5, z + 2.5, 1, 1, 1.5, 'coal'), C(0.7, y - 0.5, z + 2.5, 1, 1, 1.5, 'coal'));
    return out;
  })));
  // ---- the wings: one flat membrane plate each, whose outline is the texture's alpha (as RF.batWing), between a thick mottled arm from the shoulder up to
  // the wrist over the head, a leading finger out to the outer corner and an outer finger back down to the bottom tip; the lower edge scallops back to the hip.
  // Points are (out, up) from the shoulder, before the plate is tilted forward (tilt) and swept back (turn). Pale claws at the wrist and the outer corner ----
  const inside = (pts, u, v) => {
    let c = false;
    for (let i = 0, j = pts.length - 1; i < pts.length; j = i++) {
      const [ui, vi] = pts[i], [uj, vj] = pts[j];
      if ((vi > v) !== (vj > v) && u < ((uj - ui) * (v - vi)) / (vj - vi) + ui) c = !c;
    }
    return c;
  };
  const line = (a, b, step = 1) => {
    const n = Math.max(1, Math.round(Math.max(Math.abs(b[0] - a[0]), Math.abs(b[1] - a[1])) / step));
    return Array.from({ length: n + 1 }, (_, i) => [a[0] + ((b[0] - a[0]) * i) / n, a[1] + ((b[1] - a[1]) * i) / n]);
  };
  const wing = (kind, cfg) => [-1, 1].map((s) => {
    const k = cfg.k || 1;
    // x of a cube [a, a + w] on the left (+x) wing, mirrored for the right
    const X = (a, w) => (s > 0 ? a : -a - w);
    const P = (p) => [p[0] * k, p[1] * k];
    const [A, AO, O, OT, T, Bk] = [cfg.A, cfg.AO, cfg.O, cfg.OT, cfg.T, cfg.B].map(P);
    // the lower edge from the bottom tip back to the hip: two scallops, each bowed up towards the wrist
    const J = [(T[0] + Bk[0]) / 2, (T[1] + Bk[1]) / 2];
    const bow = (a, b) => { const m = [(a[0] + b[0]) / 2, (a[1] + b[1]) / 2]; const d = Math.hypot(A[0] - m[0], A[1] - m[1]); return [m[0] + ((A[0] - m[0]) * 2.2 * k) / d, m[1] + ((A[1] - m[1]) * 2.2 * k) / d]; };
    // the leading and the outer finger bow outwards, as the reference's rounded wing tops do
    const outline = [[0, 0], A, AO, O, OT, T, bow(T, J), J, bow(J, Bk), Bk];
    const umax = Math.ceil(Math.max(...outline.map((p) => p[0]))) + 1, vmin = Math.floor(Math.min(...outline.map((p) => p[1]))) - 1, vmax = Math.ceil(A[1]);
    const W = umax, H = vmax - vmin;
    const flip = s < 0;
    const mat = 'vw_' + kind + (s > 0 ? '_l' : '_r');
    RF.materials[mat] = (x, y, w, h, r, face) => {
      if (face !== 'front' && face !== 'back') return [0, 0, [0, 0, 0]];
      let u = x;
      if ((face === 'back') !== flip) u = w - 1 - x;
      const uc = u + 0.5, v = vmax - y - 0.5;
      if (!inside(outline, uc, v)) return [0, 0, [0, 0, 0]];
      // the darkest shade along the lower edge, lighter towards the arm, and paler streaks fanning out from the wrist
      const edge = !inside(outline, uc, v - 1.2) || !inside(outline, uc + 1, v - 1) || !inside(outline, uc - 1, v - 1);
      const dist = Math.hypot(uc - A[0], v - A[1]) / Math.hypot(T[0] - A[0], T[1] - A[1]);
      // the reference's membrane: mid blue, long pale streaks fanning out from the wrist, a darker band and the darkest rim along the lower edge
      const ang = Math.atan2(v - A[1], uc - A[0]);
      const nearEdge = !inside(outline, uc, v - 2.4);
      let i = edge ? 3 : nearEdge ? 2 : dist < 0.3 ? 1 : 2;
      if (!edge && dist > 0.12) {
        const streak = Math.abs(Math.sin(ang * 8 + Math.sin(dist * 5) * 0.35)) < 0.16 + 0.1 * dist;
        const fine = Math.abs(Math.sin(ang * 19 + 0.9)) < 0.07;
        // the veins are their own channel: drawn in the membrane colour and again through the full-bright glow layer
        if (streak) return g('vein', nearEdge ? 1 : 0);
        if (fine && !nearEdge) return g('vein', 1);
      }
      return g('sail', i);
    };
    const cubes = [{ f: [X(0, W), vmin, -0.5], s: [W, H, 1], mat }];
    // the arm and the two fingers: two pixels thick, mottled black and white; pale claws at the wrist and the outer corner
    for (const [a, b] of [[[0, 0], A], [A, AO], [AO, O], [O, OT], [OT, T]]) {
      for (const [u, v] of line(a, b)) cubes.push({ f: [X(Math.min(W - 1.5, u - 0.5), 2), v - 1, -1], s: [2, 2, 2], mat: 'spar' });
    }
    // a thin dark rib from the wrist to where the two scallops meet
    for (const [u, v] of line(A, J).slice(1, -1)) cubes.push({ f: [X(u, 1), v - 0.5, -0.7], s: [1, 1, 1.4], mat: 'coal' });
    cubes.push({ f: [X(A[0] - 0.25, 1.5), A[1] - 0.5, -3], s: [1.5, 1.5, 2.5], mat: 'ivory' });
    cubes.push({ f: [X(O[0] + 1, 2.5), O[1] - 0.5, -0.75], s: [2.5, 1.5, 1.5], mat: 'ivory' });
    // cube positions above are relative to the shoulder; move them to the pivot
    for (const c of cubes) { c.f[0] += cfg.x * s; c.f[1] += cfg.y0; c.f[2] += cfg.z; }
    return { n: 'wing_' + kind + (s < 0 ? '_r' : '_l'), o: [cfg.x * s, cfg.y0, cfg.z], r: [cfg.tilt, -s * cfg.turn, 0], cubes };
  });
  // great (the reference art's: the wrist over the head, the outer finger almost to the ground; as large as two blocks allow), bat, high arch, mantle (folded back)
  const wings = [...wing('great', { A: [3, 14.2], AO: [10.5, 12], O: [16, 3], OT: [15, -12], T: [7.5, -26], B: [4.5, -12], x: 3, y0: 21.5, z: 2.5, tilt: -22, turn: 14 }),
    ...wing('bat', { A: [3, 9.5], AO: [11, 7], O: [18, -0.5], OT: [16, -10], T: [6, -19.5], B: [4.5, -9], k: 0.72, x: 3, y0: 21.5, z: 2.5, tilt: -6, turn: 30 }),
    ...wing('falcon', { A: [6, 9.5], AO: [11, 8.5], O: [15, 5], OT: [14.5, -3], T: [9, -10], B: [0.5, -5], x: 3, y0: 21.5, z: 2.5, tilt: -4, turn: 40 }),
    ...wing('mantle', { A: [3, 9.5], AO: [11, 7], O: [18, -0.5], OT: [16, -10], T: [6, -19.5], B: [4.5, -9], k: 0.8, x: 3, y0: 21, z: 2.5, tilt: 0, turn: 62 })];
  // The owner's ruling (2026-12-12): the True Dragon takes the reference's proportions, about 2.6 blocks tall, and its true-form hitbox grows to match
  // (ShowLooks.DRAKE_DIMS; ShowLooksTest checks the drawn bounds against it). Every part but the wings is drawn above at the old size and grown here about the feet;
  // the wings are drawn at their full size, only their shoulder moves.
  const GROW = 1.25;
  const grow = (b) => {
    const o = b.o.map((v) => v * GROW), d = o.map((v, i) => v - b.o[i]);
    for (const c of b.cubes || []) {
      if (b.n.startsWith('wing_')) c.f = c.f.map((v, i) => v + d[i]);
      else { c.f = c.f.map((v) => v * GROW); c.s = c.s.map((v) => v * GROW); }
    }
    b.o = o;
    (b.kids || []).forEach(grow);
    return b;
  };
  RF.specs = RF.specs || {};
  RF.specs.storm_drake = { name: 'storm_drake', kind: 'model', tex: [512, 512], tint: '#ffffff',
    mounts: { root: [grow(B('torso', [0, 12, 1], body, [neck, ...limbs, ...tails, ...spines, ...wings]))] } };
})();
