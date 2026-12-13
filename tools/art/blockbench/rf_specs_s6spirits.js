// Stage 6 Package 2: the addon spirits and djinn (Mysticism's phantom and lords, Ascension's djinn, SlimeThrone's pixies and wisps). None has show canon; the guide is the
// plan (element-specific wisps, a smoke tail and crown per djinn rank, pixies that grow toward the 4D Dryad) and each addon's own name and description.
// Pieces are one neutral grey ramp with the colour as the spec's tint (style guide rule 2) unless painted (the crowns, whose gems and metal are real colours); bodies are
// painted in their own ramps. glow: true lights a piece full bright. Light from the top left, whole-pixel cubes.
// Build: node tools/art/blockbench/rf_node.js rf_specs_s6spirits.js [name ...]
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const M = RF.materials;
  const rgb = (c) => [c >> 16, (c >> 8) & 255, c & 255];
  const clamp = (v, lo = 0, hi = 255) => Math.max(lo, Math.min(hi, v));
  const B = (n, o, cubes, kids, r) => ({ n, o, cubes: cubes || [], kids: kids || [], r });
  const R = (n) => Math.max(1, Math.round(n));
  const C = (x, y, z, w, h, d, mat) => ({ f: [x, y, z], s: [R(w), R(h), R(d)], mat });
  const edge = (x, y, w, h) => (x === w - 1 && w > 2) || (y === h - 1 && h > 2);
  const GREY = [0xf2f2f2, 0xcfcfcf, 0x9d9d9d, 0x6b6b6b];
  const lit = (ramp, alpha) => (x, y, w, h, r, face) => {
    let i = x + y === 0 ? 0 : edge(x, y, w, h) ? 3 : (x + y) < (w + h) * 0.45 ? 1 : 2;
    if (face === 'top') i = Math.max(0, i - 1);
    if (face === 'bottom') i = Math.min(3, i + 1);
    return [0, typeof alpha === 'function' ? alpha(x, y, w, h) : alpha || 255, rgb(ramp[i])];
  };
  const sides = (fn) => [-1, 1].flatMap((s) => fn((x, y, z, w, h, d, m) => C(s < 0 ? -x - w : x, y, z, w, h, d, m), s));
  // a body made larger: positions and sizes grow, a one-pixel size (a limb, a plate) stays one pixel
  const scaled = (b, k) => ({ ...b, o: b.o.map((v) => v * k), cubes: b.cubes.map((c) => ({ ...c, f: c.f.map((v) => v * k), s: c.s.map((v) => (v === 1 ? 1 : Math.max(1, Math.round(v * k)))) })), kids: (b.kids || []).map((x) => scaled(x, k)) });
  // a one-pixel plate whose silhouette and colours are the texture: paint(u, v) gives [alpha, colour] or null, u from the root outward, v from the bottom up
  const plate = (id, paint) => {
    const make = (flip) => (x, y, w, h, r, face) => {
      if (face !== 'front' && face !== 'back') return [0, 0, [0, 0, 0]];
      const u = (face === 'back') !== flip ? w - 1 - x : x;
      const px = paint(u, h - 1 - y, w, h);
      return px ? [0, px[0], rgb(px[1])] : [0, 0, [0, 0, 0]];
    };
    M[id + '_l'] = make(false);
    M[id + '_r'] = make(true);
  };

  // ---------------------------------------------------------------------------------------------------------------------------------------------------------
  // Bodies. All painted in their own ramps (the race's tint is not laid over them). hover bobs, spin turns, stalk_ waves, tail sways, held carries the item.
  const halo = (ramp, peak) => (x, y, w, h) => {
    const d = Math.hypot(x - (w - 1) / 2, y - (h - 1) / 2) / Math.max(1, Math.hypot((w - 1) / 2, (h - 1) / 2));
    const a = clamp(Math.round(peak * Math.pow(Math.max(0, 1 - d), 1.1)));
    return [0, a < 18 ? 0 : a, rgb(d < 0.4 ? ramp[1] : ramp[2])];
  };
  const core = (ramp) => (x, y, w, h) => [0, 255, rgb(w > 1 && x + y === 0 ? ramp[0] : w > 1 && (x === w - 1 || y === h - 1) ? ramp[2] : w > 1 ? ramp[1] : ramp[0])];

  // Gale wisp (wind): a small twister of crossed bars that widen upward and turn about a bright green heart, pale streaks flung off it
  const GALE = [0xf4fff0, 0xa8f0a0, 0x58c860, 0x2c8a40];
  M.gw_bar = lit(GALE, (x, y, w, h) => 235);
  M.gw_tip = (x, y, w, h) => [0, 255, rgb(x + y === 0 ? GALE[0] : GALE[1])];
  M.gw_core = core([0xffffff, 0xd8ffd0, 0x80e070, 0x40a850]);
  M.gw_halo = halo(GALE, 150);
  const gale = () => {
    const tiles = [];
    for (let strand = 0; strand < 2; strand++) {
      for (let i = 0; i < 20; i++) {
        const t = i / 19;
        const ang = t * Math.PI * 2 * 2.4 + strand * Math.PI;
        const r = 1 + t * 5.5;
        const y = 4 + t * 20;
        const big = i % 4 === 2;
        tiles.push(C(Math.cos(ang) * r - 1.5, y, Math.sin(ang) * r - 1.5, big ? 3 : 2, 1, big ? 3 : 2, i > 16 ? 'gw_tip' : 'gw_bar'));
      }
    }
    const streaks = [[-8, 20, 2, 3], [7, 22, -3, 2], [-7, 12, -4, 2], [8, 14, 3, 3]].map(([x, y, z, n], i) => B('stalk_gale_' + i, [x, y, z], [C(x - 0.5, y, z - 0.5, 1, 1, n + 1, 'gw_tip'), C(x - 0.5, y, z - 0.5 + (i % 2 ? -2 : n + 1), 1, 1, 1, 'gw_bar')]));
    const heart = [C(-5, 19, -5, 10, 10, 10, 'gw_halo'), C(-2, 22, -2, 4, 4, 4, 'gw_core')];
    RF.specs.gale_wisp = { name: 'gale_wisp', kind: 'model', tex: [128, 128], tint: '#ffffff', glow: true,
      mounts: { root: [B('hover', [0, 16, 0], heart, [B('spin', [0, 16, 0], tiles), ...streaks, B('held', [5, 14, -4], [], [], [0, 70, 0])])] } };
  };
  gale();

  // Zephyr wisp (sky): a small cumulus with a cyan spark inside it, two bead eyes, and rain-streaks of wind hanging under it
  const ZEPH = [0xffffff, 0xededed, 0xbdbdbd, 0x838383];
  M.zw_cloud = lit(ZEPH, 255);
  M.zw_puff = lit([0xffffff, 0xf8f8f8, 0xdddddd, 0xbdbdbd], 255);
  M.zw_spark = core(ZEPH);
  M.zw_streak = (x, y, w, h) => [0, clamp(Math.round(220 - (y / Math.max(1, h)) * 140)), rgb(y === 0 ? ZEPH[0] : ZEPH[2])];
  M.zw_eye = (x, y) => [0, 255, rgb(0x383838)];
  M.zw_halo = halo(ZEPH, 110);
  const zephyr = () => {
    const puffs = [[0, 16, 0, 9, 6, 7], [-5, 16, 0, 6, 5, 5], [5, 16, 0, 7, 5, 6], [-2, 19.5, 0, 7, 6, 6], [3, 19, 1, 5, 4, 5], [0, 14, 0, 8, 3, 6], [-8, 15, 1, 4, 3, 4], [8, 15, 0, 4, 3, 4]]
      .map(([x, y, z, w, h, d], i) => B('stalk_puff_' + i, [x, y, z], [
        C(x - w / 2, y - h / 2 + 0.5, z - d / 2, w, h - 1, d, 'zw_cloud'),
        C(x - w / 2 + 1, y - h / 2, z - d / 2 + 0.4, w - 2, h + 1, d - 1, 'zw_puff'),
        C(x - w / 2 + 1, y - h / 2 + 1, z - d / 2 - 0.4, w - 2, h - 2, d + 1, 'zw_puff')
      ]));
    const face = [C(-2.5, 17, -4.2, 1, 1, 1, 'zw_eye'), C(1.5, 17, -4.2, 1, 1, 1, 'zw_eye'), C(-0.5, 15.5, -4.2, 1, 1, 1, 'zw_eye')];
    const rain = [-3.5, 0, 3.5].map((x, i) => B('stalk_rain_' + i, [x, 12, 0], [C(x - 0.5, 9 - (i % 2), -0.5, 1, 1, 1, 'zw_spark'), C(x - 0.5, 6.5 - (i % 2) * 1.5, -0.5, 1, 1, 1, 'zw_streak')]));
    RF.specs.zephyr_wisp = { name: 'zephyr_wisp', kind: 'model', tex: [128, 128], tint: '#bdeaff', glow: true,
      mounts: { root: [B('hover', [0, 16, 0], [C(-4, 13, -4, 8, 8, 8, 'zw_halo'), C(-1.5, 15.5, -1.5, 3, 3, 3, 'zw_spark'), ...face], [...puffs, ...rain, B('held', [6, 12, -4], [], [], [0, 70, 0])])] } };
  };
  zephyr();

  // Divine wisp (holy): a small sun, a white-gold heart with eight rays, a tilted ring of light turning round it, two orbiting stars
  const DIV = [0xffffff, 0xfff4c0, 0xf4cc58, 0xc89828];
  M.dw_ray = lit(DIV, 245);
  M.dw_tip = (x, y) => [0, 255, rgb(DIV[0])];
  M.dw_core = core([0xffffff, 0xffffe0, 0xfff0a0, 0xffd860]);
  M.dw_halo = halo(DIV, 70);
  M.dw_ring = lit([0xffffff, 0xffeea0, 0xf4cc58, 0xd8a838], 235);
  const divine = () => {
    const rays = [];
    for (let plane = 0; plane < 2; plane++) {
      for (let i = 0; i < 8; i++) {
        const long = i % 2 === 0;
        const len = long ? 7 : 4;
        rays.push(B('ray_' + plane + '_' + i, [0, 20, 0], [C(-1, 24, -1, 2, 2, 2, 'dw_ray'), C(-0.5, 26, -0.5, 1, len - 1, 1, 'dw_ray'), C(-0.5, 25 + len, -0.5, 1, 1, 1, 'dw_tip')], [], plane ? [i * 45, 0, 0] : [0, 0, i * 45]));
      }
    }
    const ring = [];
    for (let i = 0; i < 24; i++) {
      const a = (i / 24) * Math.PI * 2;
      const x = Math.cos(a) * 12, z = Math.sin(a) * 12 * Math.cos(1.1), y = 20 + Math.sin(a) * 12 * Math.sin(1.1);
      ring.push(C(x - 0.5, y - 0.5, z - 0.5, 1, 1, 1, i % 6 === 0 ? 'dw_tip' : 'dw_ring'));
    }
    const stars = [[10, 28, 0], [-10, 12, 2]].map(([x, y, z], i) => B('stalk_star_' + i, [x, y, z], [C(x - 1, y - 0.5, z - 0.5, 3, 1, 1, 'dw_tip'), C(x - 0.5, y - 1, z - 0.5, 1, 3, 1, 'dw_tip')]));
    RF.specs.divine_wisp = { name: 'divine_wisp', kind: 'model', tex: [128, 128], tint: '#ffffff', glow: true,
      mounts: { root: [B('hover', [0, 20, 0], [C(-7, 13, -7, 14, 14, 14, 'dw_halo'), C(-3, 17, -3, 6, 6, 6, 'dw_core')],
        [B('spin_rays', [0, 20, 0], [], rays), B('spin_ring', [0, 20, 0], ring), ...stars, B('held', [8, 16, -5], [], [], [0, 70, 0])])] } };
  };
  divine();

  // Pixie and High Pixie: small hovering figures. The Pixie is a petal-skirted sprite with a sprout on her head and dragonfly wings; the High Pixie has grown a leaf
  // crown, vines round her arms and legs, a leaf skirt and veined leaf wings, the step before the Dryad (green vines and leaves on a slender woman).
  const PIX = { skin: [0xfff0e8, 0xf8d8d0, 0xe4b4b0, 0xb88890], hair: [0xffd8f4, 0xf0a0d8, 0xc860b0, 0x883880], petal: [0xffe4f8, 0xf8b0e4, 0xd870c0, 0xa84898],
    leaf: [0xcdeeb0, 0x7cc46e, 0x4f9a4a, 0x2f6a30], gold: [0xfff0a8, 0xf0c850, 0xc89828, 0x886010] };
  const HIP = { skin: [0xf4ecd8, 0xe4d0a8, 0xc4a880, 0x8c7458], hair: [0xe8ffb0, 0xa8e068, 0x5cb040, 0x347c2c], petal: [0xc4e8a0, 0x7cc46e, 0x4f9a4a, 0x2f6a30],
    leaf: [0xcdeeb0, 0x7cc46e, 0x4f9a4a, 0x2f6a30], gold: [0xfff0a8, 0xf0c850, 0xc89828, 0x886010] };
  const fey = (name, p, pal, k) => {
    const id = (s) => name + '_' + s;
    M[id('skin')] = lit(pal.skin);
    M[id('hair')] = lit(pal.hair);
    M[id('petal')] = lit(pal.petal, 240);
    M[id('leaf')] = lit(pal.leaf, 245);
    M[id('leaf_tip')] = (x, y, w, h) => [0, 245, rgb(pal.leaf[x + y === 0 ? 0 : 1])];
    M[id('gold')] = lit(pal.gold);
    M[id('dust')] = (x, y) => [0, 255, rgb(0xffffff)];
    // the head: fringe over the brow, big dark eyes with a highlight, a small mouth; hair over the top and the back
    M[id('head')] = (x, y, w, h, r, face) => {
      const S = pal.skin, H = pal.hair;
      if (face === 'top' || face === 'back') return [0, 255, rgb(H[x + y === 0 ? 0 : (x + y) % 3 === 0 ? 2 : 1])];
      if (face === 'bottom') return [0, 255, rgb(S[2])];
      const side = face === 'left' || face === 'right';
      if (y < 2 || (side && y < 4) || (!side && y === 2 && (x < 2 || x > 3))) return [0, 255, rgb(H[(x + y) % 3 === 0 ? 2 : y === 0 ? 0 : 1])];
      if (!side && (y === 3 || y === 4) && (x === 1 || x === 4)) return [0, 255, rgb(y === 3 ? 0xfff4ff : 0x4a2858)];
      if (!side && y === 5 && (x === 2 || x === 3)) return [0, 255, rgb(0xd0707c)];
      if (!side && y === 4 && (x === 0 || x === 5)) return [0, 255, rgb(pal.petal[1])];
      return [0, 255, rgb(S[x === 0 ? 1 : 0 + (y > 4 ? 1 : 0)])];
    };
    const wingPaint = (leafy) => (u, v, W, H) => {
      const mid = (H - 1) / 2;
      const t = u / Math.max(1, W - 1);
      const hw = 0.65 + Math.sin(Math.PI * Math.pow(t, leafy ? 0.8 : 1.28)) * (H / 2 - 0.7);
      const d = v - mid - (t - 0.5) * 1.5;
      if (Math.abs(d) > hw) return null;
      const rim = Math.abs(d) > hw - 0.9 || u >= W - 1;
      const vein = Math.abs(d) < 0.5 || (u - Math.round(Math.abs(d))) % 4 === 1;
      const ramp = leafy ? pal.leaf : pal.petal;
      return rim ? [255, ramp[d > 0 ? 1 : 3]] : vein ? [230, ramp[2]] : [185, ramp[0]];
    };
    plate(id('wing_up'), wingPaint(p.leafy));
    plate(id('wing_low'), wingPaint(p.leafy));
    const wing = (s, upper) => {
      const L = upper ? p.wl : Math.round(p.wl * 0.72), H = upper ? p.wh : Math.round(p.wh * 0.7);
      const y0 = upper ? 18.5 : 16.5;
      const mat = id(upper ? 'wing_up' : 'wing_low') + (s > 0 ? '_l' : '_r');
      return B('wing_' + (s < 0 ? 'r' : 'l') + (upper ? '_up' : '_low'), [s * 1, y0, 1.6], [
        C(s > 0 ? 1 : -1 - L, y0 - H / 2, 1.6, L, H, 1, mat),
        C(s > 0 ? 1 : -1 - Math.floor(L / 2), y0 - 0.5, 1.25, Math.floor(L / 2), 1, 1, id('petal'))
      ], [], [0, s * (upper ? 22 : 36), -s * (upper ? 34 : -21)]);
    };
    const fig = [];
    // hips and a petal skirt that flares, the hem a ring of petals
    const skirt = [C(-2.5, 11.5, -2, 5, 2, 4, id('petal')), C(-3.5, 10.5, -3, 7, 1, 6, id('petal'))];
    const hem = [];
    for (let i = 0; i < 8; i++) {
      const a = (i / 8) * Math.PI * 2;
      const rx = p.leafSkirt ? 4.6 : 3.8;
      hem.push(C(Math.cos(a) * rx - 1, 8.8, Math.sin(a) * rx * 0.85 - 1, 2, 1, 2, id(p.leafSkirt ? 'leaf_tip' : 'petal')));
    }
    // torso: a bodice with a gold clasp, thin arms, bare legs
    const torso = [C(-2, 13, -1.5, 4, 5, 3, id('petal')), C(-0.5, 15, -1.9, 1, 1, 1, id('gold'))];
    const arm = (s) => B('arm_' + (s < 0 ? 'r' : 'l'), [s * 2.5, 17.5, 0], [C(s < 0 ? -3.5 : 2.5, 13, -0.5, 1, 5, 1, id('skin')), ...(p.vines ? [C(s < 0 ? -3.9 : 2.5, 14.2, -0.9, 1.4, 1, 1.4, id('leaf_tip')), C(s < 0 ? -3.9 : 2.5, 16.2, -0.9, 1.4, 1, 1.4, id('leaf_tip')), C(s < 0 ? -5 : 3.6, 16.6, -0.5, 2, 1, 1, id('leaf'))] : [])], [], [0, 0, -s * 14]);
    const leg = (s) => B('leg_' + (s < 0 ? 'r' : 'l') + '_pose', [s * 1.1, 9, 0], [C(s < 0 ? -1.6 : 0.6, 4, -0.5, 1, 5, 1, id('skin')), ...(p.vines ? [C(s < 0 ? -1.9 : 0.3, 5.4, -0.8, 1.6, 1, 1.6, id('leaf_tip')), C(s < 0 ? -1.9 : 0.3, 7.4, -0.8, 1.6, 1, 1.6, id('leaf_tip'))] : [C(s < 0 ? -1.6 : 0.6, 3, -0.5, 1, 1, 1.5, id('petal'))])], [], [s * 6, 0, 0]);
    // the head: a big cube of a head, pointed ears, and the sprout (Pixie) or leaf crown (High Pixie)
    const headCubes = [C(-3, 18, -3, 6, 6, 6, id('head')), ...sides((c) => [c(3, 20.2, -0.5, 2, 1, 1, id('skin')), c(4.6, 21, -0.5, 1, 1, 1, id('skin'))])];
    const crown = [];
    if (p.leafCrown) {
      for (let i = 0; i < 7; i++) {
        const a = (i / 7) * Math.PI * 2;
        crown.push(B('crown_leaf_' + i, [Math.cos(a) * 3, 24, Math.sin(a) * 3], [C(Math.cos(a) * 3 - 1, 24, Math.sin(a) * 3 - 0.5, 2, 3, 1, id(i % 2 ? 'leaf' : 'leaf_tip')), C(Math.cos(a) * 3 - 0.5, 27, Math.sin(a) * 3 - 0.5, 1, 1, 1, id('leaf_tip'))], [],
          [Math.sin(a) * -42, 0, Math.cos(a) * 42]));
      }
    } else {
      crown.push(B('sprout', [0, 24, 0], [C(-0.5, 24, -0.5, 1, 2, 1, id('leaf_tip')), C(-2.5, 26, -0.5, 2, 1, 1, id('leaf')), C(0.5, 26.5, -0.5, 2, 1, 1, id('leaf')), C(-0.5, 26, -0.5, 1, 1, 1, id('leaf_tip'))]));
    }
    const hairBack = [C(-2.5, 12, 2.4, 5, 8, 1, id('hair'))];
    if (p.longHair) hairBack.push(C(-2, 7, 2.6, 4, 5, 1, id('hair')), C(-1, 4, 2.8, 2, 3, 1, id('hair')));
    const dust = [[-6, 12, -2], [6, 8, 2], [-4, 4, 3]].map(([x, y, z], i) => B('stalk_dust_' + i, [x, y, z], [C(x - 0.5, y - 0.5, z - 0.5, 1, 1, 1, id('dust'))]));
    const bodyBones = [B('torso', [0, 13, 0], [...torso, ...skirt, ...hem, ...hairBack], [arm(-1), arm(1), leg(-1), leg(1), wing(-1, true), wing(1, true), wing(-1, false), wing(1, false),
      B('head', [0, 18, 0], headCubes, crown)]), ...dust, B('held', [-4, 11, -2], [], [], [-90, 0, 0])];
    RF.specs[name] = { name, kind: 'model', tex: [128, 128], tint: '#ffffff', glow: false,
      mounts: { root: [scaled(B('hover', [0, 8, 0], [], bodyBones), k)] } };
  };
  fey('pixie', { wl: 14, wh: 8, leafy: false, leafCrown: false, vines: false, leafSkirt: false, longHair: false }, PIX, 0.8);
  fey('high_pixie', { wl: 16, wh: 9, leafy: true, leafCrown: true, vines: true, leafSkirt: true, longHair: true }, HIP, 1.05);

  // Wispfolk: a hooded lantern-spirit of pale azure light, a bright core in its chest, no legs (its robe thins into a tail), small hands of light
  const WF = [0xf4fcff, 0xc4e4f8, 0x84b8e0, 0x4c84b8];
  M.wf_robe = lit(WF, 215);
  M.wf_thin = lit(WF, 150);
  M.wf_hood = lit([0xe8f4ff, 0xa4cce8, 0x6c9cc8, 0x406c98], 240);
  M.wf_core = core([0xffffff, 0xfffae0, 0xffe488, 0xf0b840]);
  M.wf_halo = halo([0xffffff, 0xfff0b0, 0xf4c860, 0xc89030], 190);
  M.wf_face = (x, y, w, h, r, face) => {
    if (face === 'front' && y === 2 && (x === 1 || x === 3)) return [0, 255, rgb(0xfffbe0)];
    if (face === 'front' && y === 3 && (x === 1 || x === 3)) return [0, 255, rgb(0x3a5c88)];
    if (face === 'front' && y === 4 && x === 2) return [0, 255, rgb(WF[2])];
    return [0, 255, rgb([0xffffff, 0xe4f4ff, 0xc4e0f4, 0xa0c4e4][(x + y === 0 || face === 'top') ? 0 : edge(x, y, w, h) ? 3 : (x + y) % 3 === 0 ? 2 : 1])];
  };
  const wispfolk = () => {
    // a flame-shaped spirit: a pointed teardrop of azure light with a pale face on the widest part, two wisps of arms, a tail that thins into motes
    let tail = null;
    const segs = [[4, 3, 4], [3, 3, 3], [2, 3, 2], [2, 2, 1], [1, 2, 1]];
    let y = 13;
    const placed = segs.map(([w, h, d]) => { const top = y; y -= h; return { w, h, d, top }; });
    for (let i = placed.length - 1; i >= 0; i--) {
      const s = placed[i];
      tail = B(i ? 'tail_' + i : 'tail', [0, s.top, 0], [C(-s.w / 2, s.top - s.h, -s.d / 2, s.w, s.h, s.d, i > 1 ? 'wf_thin' : 'wf_robe')], tail ? [tail] : [], [i % 2 ? 10 : -8, 0, i % 2 ? 6 : -5]);
    }
    const arm = (s) => B('stalk_arm_' + (s < 0 ? 'r' : 'l'), [s * 3.5, 19, 0], [C(s < 0 ? -6 : 4.5, 17, -0.5, 2, 1, 1, 'wf_thin'), C(s < 0 ? -8 : 6.5, 16.5, -1, 2, 2, 2, 'wf_core')], [], [0, 0, 0]);
    const flame = [C(-0.5, 29, -0.5, 1, 2, 1, 'wf_hood'), C(-1.5, 26, -1.5, 3, 3, 3, 'wf_hood'), C(-2.5, 23, -2.5, 5, 3, 5, 'wf_robe'), C(-3, 17, -3, 6, 6, 6, 'wf_face'), C(-2.5, 14, -2.5, 5, 3, 5, 'wf_robe'), C(-2, 12, -2, 4, 2, 4, 'wf_robe'),
      C(-1.5, 21.4, -3.4, 3, 2, 1, 'wf_core')];
    const motes = [[-7, 16, 2], [7, 22, -1], [-5, 8, 1], [5, 11, 2], [0, 31, 0]].map(([x, yy, z], i) => B('stalk_mote_' + i, [x, yy, z], [C(x - 0.5, yy - 0.5, z - 0.5, 1, 1, 1, 'wf_core')]));
    const torso = B('torso', [0, 17, 0], flame, [arm(-1), arm(1), tail]);
    RF.specs.wispfolk = { name: 'wispfolk', kind: 'model', tex: [128, 128], tint: '#ffffff', glow: true,
      mounts: { root: [scaled(B('hover', [0, 10, 0], [], [B('head', [0, 20, 0], [], [torso]), ...motes, B('held', [-6, 15, -3], [], [], [-90, 0, 0])]), 1.2)] } };
  };
  wispfolk();

  // ---------------------------------------------------------------------------------------------------------------------------------------------------------
  // Djinn smoke tails: a lower form that replaces the legs (a genie's tail of smoke), one body of cubes that narrows from the hips and curls, in one grey ramp; the rank is
  // the colour (the spec's tint, set in show_looks.json) and the size: a Whisper's is small, the highest ranks' tails are fuller and trail wisps.
  M.s6smoke = lit(GREY, 232);
  M.s6smoke_thin = lit(GREY, 170);
  M.s6smoke_band = lit([0xffffff, 0xf8f8f8, 0xe0e0e0, 0xc0c0c0], 255);
  M.s6wisp = (x, y, w, h) => [0, clamp(Math.round(230 - (y / Math.max(1, h)) * 150)), rgb(x + y === 0 ? GREY[0] : GREY[1])];
  const tail = (name, o) => {
    const k = o.size;
    const widths = [9, 8, 7, 6, 5, 4, 3, 2, 1].slice(0, o.segs);
    let bone = null;
    let y = 12;
    const placed = widths.map((w, i) => { const h = 3; const top = y; y -= h; return { w: Math.max(1, Math.round(w * k)), h, top, i }; });
    for (let i = placed.length - 1; i >= 0; i--) {
      const s = placed[i];
      const d = Math.max(1, Math.round(s.w * 0.62));
      const cubes = [C(-s.w / 2, s.top - s.h, -d / 2, s.w, s.h, d, i >= placed.length - 3 ? 's6smoke_thin' : 's6smoke')];
      if (i < placed.length - 2 && i > 0) {
        cubes.push(C(-s.w / 2 - 1, s.top - s.h + 1, -0.5, 1, 2, 1, 's6smoke_thin'), C(s.w / 2, s.top - s.h + 1, -0.5, 1, 2, 1, 's6smoke_thin'));
      }
      bone = B(i ? 'trail_' + i : 'trail', [0, s.top, 0], cubes, bone ? [bone] : [], [i ? -9 : 0, i ? 9 : 0, i % 2 ? 3 : -3]);
    }
    const extras = [];
    if (o.band) extras.push(C(-5, 11.5, -3.4, 10, 1, 6.8, 's6smoke_band'), C(-4.6, 9.8, -3, 9, 1, 6, 's6smoke_band'));
    if (o.wisps) {
      for (const [x, yy, z, n] of [[-6, 9, 1, 5], [6, 7, -1, 6], [-4, 4, -3, 4], [5, 3, 3, 5]]) extras.push(C(x - 0.5, yy - n, z - 0.5, 1, n, 1, 's6wisp'));
    }
    RF.specs[name] = { name, kind: 'piece', tex: [64, 64], tint: o.tint, glow: true, mounts: { body: [B('smoke', [0, 12, 0], extras, bone ? [bone] : [])] } };
  };
  tail('djinn_tail_whisper', { size: 0.75, segs: 7, band: false, wisps: false, tint: '#9ad8e8' });
  tail('djinn_tail_royal', { size: 1, segs: 8, band: true, wisps: false, tint: '#f0a860' });
  tail('djinn_tail_sovereign', { size: 1.1, segs: 9, band: true, wisps: true, tint: '#d85a3a' });
  tail('djinn_tail_ascended', { size: 1.1, segs: 9, band: true, wisps: true, tint: '#fff0b0' });
  tail('djinn_tail_infinite', { size: 1.15, segs: 9, band: true, wisps: true, tint: '#7a50c8' });
  tail('djinn_tail_omniversal', { size: 1.15, segs: 9, band: true, wisps: true, tint: '#f0d8ff' });
  tail('djinn_tail_primordial', { size: 1.1, segs: 8, band: false, wisps: true, tint: '#c8643a' });
  tail('djinn_tail_trickster', { size: 1, segs: 8, band: false, wisps: true, tint: '#c070e8' });
  tail('djinn_tail_wishbound', { size: 1, segs: 8, band: true, wisps: false, tint: '#e8d078' });

  // Phantom (Mysticism's demi-spiritual undead, Ascension's phantom djinn): a tattered shroud hanging from the hips in torn strips that thin out and vanish, wisps beneath
  M.phantom_strip = (x, y, w, h, r, face) => {
    const t = y / Math.max(1, h - 1);
    const a = clamp(Math.round(245 - t * 215 - ((x * 5 + y * 3) % 7 === 0 ? 40 : 0)));
    return [0, a < 22 ? 0 : a, rgb(GREY[x + y === 0 ? 0 : edge(x, y, w, h) ? 3 : t < 0.4 ? 1 : 2])];
  };
  M.phantom_band = lit(GREY, 250);
  const phantom = () => {
    const strips = [[-4, 3, 11, 2], [-2.5, 5, 7, 2], [-1, 2.5, 13, 3], [0.8, 4, 9, 2], [2, 2, 12, 3], [3.2, 4.5, 8, 2], [-3.2, 1.5, 6, 1], [1.6, 0.5, 5, 1]];
    const cubes = [C(-4.5, 11, -2.8, 9, 2, 5.6, 'phantom_band')];
    strips.forEach(([x, z, len, w]) => cubes.push(C(x - w / 2, 11 - len, z - 2.6, w, len, 1.6 + (len % 3), 'phantom_strip')));
    const wisps = [[-5, 6, 1, 7], [5, 5, -1, 8], [-2, 1, -3, 5], [2, 2, 3, 6]].map(([x, y, z, n], i) => B('wisp_' + i, [x, y, z], [C(x - 0.5, y - n, z - 0.5, 1, n, 1, 'phantom_strip')]));
    RF.specs.phantom_lower = { name: 'phantom_lower', kind: 'piece', tex: [64, 64], tint: '#7fa6ee', glow: true, mounts: { body: [B('shroud', [0, 12, 0], cubes, wisps)] } };
  };
  phantom();

  // ---------------------------------------------------------------------------------------------------------------------------------------------------------
  // Djinn auras: a ribbon of light spiralling round the torso (a second, opposed one and bright beads for the dense one), pale gold-white tint
  M.s6bead = lit([0xffffff, 0xf8f8f8, 0xe0e0e0, 0xc4c4c4], 255);
  M.s6ribbon = lit(GREY, 235);
  const aura = (name, o) => {
    const cubes = [];
    for (let strand = 0; strand < o.strands; strand++) {
      const n = o.beads;
      for (let i = 0; i < n; i++) {
        const t = i / (n - 1);
        const a = t * Math.PI * 2 * o.turns + strand * Math.PI;
        const r = o.radius + Math.sin(t * Math.PI) * 1.2;
        const y = 5 + t * 21;
        const big = i % 6 === 2;
        const s = big ? 2 : 1;
        cubes.push(C(Math.cos(a) * r - s / 2, y, Math.sin(a) * r * 0.8 - s / 2, s, s, s, big ? 's6bead' : 's6ribbon'));
      }
    }
    for (let i = 0; i < o.sparks; i++) {
      const a = i * 2.4, r = 8 + (i % 3) * 1.6, y = 8 + ((i * 7) % 22);
      cubes.push(C(Math.cos(a) * r, y, Math.sin(a) * r * 0.8, 1, 1, 1, 's6bead'));
    }
    RF.specs[name] = { name, kind: 'piece', tex: [64, 64], tint: '#ffd870', glow: true, mounts: { body: [B('aura_' + name, [0, 18, 0], cubes)] } };
  };
  aura('djinn_aura', { strands: 1, beads: 30, turns: 2, radius: 6.2, sparks: 3 });
  aura('djinn_aura_dense', { strands: 2, beads: 26, turns: 2, radius: 6.2, sparks: 6 });

  // ---------------------------------------------------------------------------------------------------------------------------------------------------------
  // Djinn crowns by rank (Whisper none, Royal simple, Sovereign ornate; the Primordial, Trickster and Wishbound each their own): painted in real colours (gold, gems), so
  // their tint is white and the Colour row is not offered
  const GOLD = [0xfff4b8, 0xf2cc58, 0xc89a28, 0x86601a];
  const STONE = [0xe0d4bc, 0xb8a98c, 0x8c7c64, 0x5c4e3e];
  const PURPLE = [0xe4c8ff, 0xb488e8, 0x8458c0, 0x543288];
  M.cr_gold = lit(GOLD);
  M.cr_stone = lit(STONE);
  M.cr_purple = lit(PURPLE);
  M.cr_gem_cyan = (x, y, w, h) => [0, 255, rgb(x + y === 0 ? 0xe0ffff : edge(x, y, w, h) ? 0x1890a8 : 0x40d8e8)];
  M.cr_gem_red = (x, y, w, h) => [0, 255, rgb(x + y === 0 ? 0xffd0d8 : edge(x, y, w, h) ? 0x901830 : 0xe03050)];
  M.cr_gem_teal = (x, y, w, h) => [0, 255, rgb(x + y === 0 ? 0xd8fff4 : edge(x, y, w, h) ? 0x108878 : 0x30d0b8)];
  M.cr_pearl = (x, y) => [0, 255, rgb(0xfffaf0)];
  M.cr_bell = lit([0xfffbd0, 0xffe070, 0xe0b030, 0xa07818]);
  M.cr_rune = (x, y) => [0, 255, rgb([0xffe090, 0xffa83c, 0xff7a1c][(x + y) % 3])];
  const crown = (name, mount, glow) => { RF.specs[name] = { name, kind: 'piece', tex: [64, 64], tint: '#ffffff', glow: !!glow, mounts: { head: [mount] } }; };
  // Royal: a plain gold band, a taller front plate with a cyan gem
  crown('djinn_crown_royal', B('crown_royal', [0, 32, 0], [C(-4.5, 32, -4.5, 9, 2, 9, 'cr_gold'), C(-2, 34, -4.7, 4, 2, 1, 'cr_gold'), C(-1, 33, -5.3, 2, 2, 1, 'cr_gem_cyan'), C(-0.5, 36, -4.5, 1, 1, 1, 'cr_pearl')]));
  // Sovereign and the three ranks above it: the same jewelled circlet of spires grows with the rank. Ascended adds a floating halo ring, Infinite a figure-eight of violet
  // gems over it, Omniversal a second, higher ring, orbiting stars and a taller central spire with a white gem.
  M.cr_gem_violet = (x, y, w, h) => [0, 255, rgb(x + y === 0 ? 0xf0e0ff : edge(x, y, w, h) ? 0x4a2a98 : 0x9060e8)];
  M.cr_gem_white = (x, y, w, h) => [0, 255, rgb(x + y === 0 ? 0xffffff : edge(x, y, w, h) ? 0xb8c8e8 : 0xf0f4ff)];
  M.cr_star = (x, y) => [0, 255, rgb(0xfffce0)];
  const sovereign = (name, o) => {
    const spires = [[0, -4.5, 5 + (o.tall || 0)], [-3.2, -4.5, 3], [3.2, -4.5, 3], [-4.5, -1.5, 3], [4.5, -1.5, 3], [-4.5, 2, 3], [4.5, 2, 3], [-2, 4.5, 3], [2, 4.5, 3], [0, 4.5, 4]];
    const cubes = [C(-4.5, 32, -4.5, 9, 2, 9, 'cr_gold'), C(-5, 34, -5, 10, 1, 10, 'cr_gold')];
    spires.forEach(([x, z, h]) => cubes.push(C(x - 0.5, 35, z - 0.5, 1, h, 1, 'cr_gold'), C(x - 0.5, 35 + h, z - 0.5, 1, 1, 1, 'cr_pearl')));
    const front = o.gem || 'cr_gem_red';
    cubes.push(C(-1, 34, -5.4, 2, 3, 1, front), C(-3.5, 32.5, -5, 1, 1, 1, front), C(2.5, 32.5, -5, 1, 1, 1, front), C(-4.9, 32.5, -0.5, 1, 1, 1, front), C(3.9, 32.5, -0.5, 1, 1, 1, front));
    if (o.sideGems) cubes.push(C(-0.5, 32.5, 4.4, 1, 1, 1, front), C(-4.9, 35.5, 2, 1, 1, 1, front), C(3.9, 35.5, 2, 1, 1, 1, front), C(-4.9, 35.5, -2.5, 1, 1, 1, front), C(3.9, 35.5, -2.5, 1, 1, 1, front));
    const ring = (y, r, mat, n) => { for (let i = 0; i < n; i++) { const a = (i / n) * Math.PI * 2; cubes.push(C(Math.cos(a) * r - 1, y, Math.sin(a) * r - 1, 2, 1, 2, i % 4 === 0 ? 'cr_bell' : mat)); } };
    if (o.halo) ring(o.halo, 5.4, 'cr_gold', 16);
    if (o.halo2) ring(o.halo2, 4, 'cr_gold', 12);
    if (o.eight) {
      for (let i = 0; i < 20; i++) {
        const t = (i / 20) * Math.PI * 2;
        const d = 1 + Math.sin(t) * Math.sin(t);
        cubes.push(C(Math.cos(t) / d * 6.5 - 0.5, o.eight + Math.sin(t) * Math.cos(t) / d * 5, -0.5, 1, 1, 1, i % 5 === 0 ? 'cr_gem_violet' : 'cr_gold'));
      }
    }
    if (o.stars) {
      [[-6.5, 44, -1], [6.5, 44, 1], [0, 47, 5.5], [0, 46, -5.5], [-4, 49, 3], [4, 49, -3]].forEach(([x, y, z]) => cubes.push(C(x - 1, y - 0.5, z - 0.5, 3, 1, 1, 'cr_star'), C(x - 0.5, y - 1, z - 0.5, 1, 3, 1, 'cr_star'), C(x - 0.5, y - 0.5, z - 1, 1, 1, 3, 'cr_star')));
    }
    crown(name, B('crown_' + name.slice(12), [0, 32, 0], cubes), !!o.glow);
  };
  sovereign('djinn_crown_sovereign', { sideGems: false });
  sovereign('djinn_crown_ascended', { halo: 42, gem: 'cr_gem_red', sideGems: true });
  sovereign('djinn_crown_infinite', { halo: 42, eight: 47, gem: 'cr_gem_violet', sideGems: true, glow: true });
  sovereign('djinn_crown_omniversal', { halo: 42, halo2: 45, stars: true, tall: 3, gem: 'cr_gem_white', sideGems: true, glow: true });
  // Primordial: a rough stone circlet of uneven blocks and three stone shards, glowing runes cut in the front
  crown('djinn_crown_primordial', B('crown_primordial', [0, 32, 0], [C(-4.5, 32, -4.5, 9, 3, 9, 'cr_stone'), C(-4.5, 35, -4.5, 3, 2, 2, 'cr_stone'), C(1.5, 35, -4.5, 3, 3, 2, 'cr_stone'), C(-1, 35, -4.5, 2, 4, 2, 'cr_stone'),
    C(-4.5, 35, 0, 2, 3, 3, 'cr_stone'), C(2.5, 35, 1, 2, 2, 3, 'cr_stone'), C(-2, 35, 3, 4, 3, 2, 'cr_stone'), C(-3.4, 32.6, -5, 1, 1, 1, 'cr_rune'), C(-0.5, 33.4, -5, 1, 1, 1, 'cr_rune'), C(2.4, 32.6, -5, 1, 1, 1, 'cr_rune'),
    C(-0.5, 31.6, -5, 1, 1, 1, 'cr_rune')]));
  // Trickster: a jester's circlet, three curling points that lean away from the head with a gold bell on each
  {
    const point = (n, x, z, lean, len) => B(n, [x, 34, z], [C(x - 1, 34, z - 1, 2, 2, 2, 'cr_purple'), C(x - 0.5, 36, z - 0.5, 1, len, 1, 'cr_purple'), C(x - 0.5, 36 + len, z - 0.5, 1, 1, 1, 'cr_bell')], [], lean);
    crown('djinn_crown_trickster', B('crown_trickster', [0, 32, 0], [C(-4.5, 32, -4.5, 9, 2, 9, 'cr_purple'), C(-4.5, 32.6, -4.9, 9, 1, 1, 'cr_gold')],
      [point('point_l', -3.5, 0, [0, 0, 38], 5), point('point_r', 3.5, 0, [0, 0, -38], 5), point('point_b', 0, 3, [38, 0, 0], 5), point('point_f', 0, -3.5, [-30, 0, 0], 4)]));
  }
  // Wishbound: a ring of gold floating above the head with four short chains hanging from it and a teal gem on the front one
  {
    const ring = [];
    for (let i = 0; i < 16; i++) {
      const a = (i / 16) * Math.PI * 2;
      ring.push(C(Math.cos(a) * 5 - 1, 36, Math.sin(a) * 5 - 1, 2, 1, 2, i % 4 === 0 ? 'cr_bell' : 'cr_gold'));
    }
    const chains = [[0, -4.8, 'cr_gem_teal'], [0, 4.8, 'cr_gold'], [-4.8, 0, 'cr_gold'], [4.8, 0, 'cr_gold']].flatMap(([x, z, end]) => [C(x - 0.5, 33.5, z - 0.5, 1, 2, 1, 'cr_gold'), C(x - 0.5, 32, z - 0.5, 1, 1.5, 1, end)]);
    crown('djinn_crown_wishbound', B('crown_wishbound', [0, 34, 0], [...ring, ...chains]), true);
  }

  // ---------------------------------------------------------------------------------------------------------------------------------------------------------
  // The lords (Mysticism's evolved elementals): the greater elemental's body, now with a crest of their own. The Elemental Lord's is a tall white-gold coral crown, the
  // Majin Lord's a dark jagged pair of horns with a spike between; the divine ones add a burst behind the back (white-gold rays, or crimson spikes).
  M.lord_crest = lit(GREY);
  M.lord_tip = (x, y, w, h) => [0, 255, rgb(edge(x, y, w, h) ? GREY[1] : GREY[0])];
  M.lord_dark = lit([0xc8c8c8, 0x9c9c9c, 0x707070, 0x484848]);
  const twig = (n, o, len, r, kids, mat, tip) => B(n, o, [C(o[0] - 0.5, o[1], o[2] - 0.5, 1, len, 1, kids && kids.length ? mat : tip)], kids || [], r);
  {
    const arm = (s, n, top, len, spread, kids) => twig('crest_' + n, [0, top, 1], len, [0, 0, -s * spread], kids, 'lord_crest', 'lord_tip');
    const lord = [
      twig('crest_mid', [0, 40, 1], 7, [0, 0, 0], [twig('crest_mid_l', [0, 46, 1], 3, [0, 0, -30], null, 'lord_crest', 'lord_tip'), twig('crest_mid_r', [0, 46, 1], 3, [0, 0, 30], null, 'lord_crest', 'lord_tip')], 'lord_crest', 'lord_tip'),
      ...[-1, 1].flatMap((s) => [arm(s, s < 0 ? 'in_r' : 'in_l', 39, 6, 28, [twig('crest_in_' + (s < 0 ? 'r' : 'l') + '_t', [0, 44, 1], 3, [0, 0, -s * 40], null, 'lord_crest', 'lord_tip')]),
        arm(s, s < 0 ? 'out_r' : 'out_l', 38, 5, 60, [twig('crest_out_' + (s < 0 ? 'r' : 'l') + '_t', [0, 42, 1], 3, [0, 0, -s * 50], null, 'lord_crest', 'lord_tip')])]),
    ];
    RF.specs.elemental_lord_crest = { name: 'elemental_lord_crest', kind: 'piece', tex: [64, 64], tint: '#fff0b8', glow: true,
      mounts: { head: [B('crest_el', [0, 32, 1], [C(-1.5, 32, 0, 3, 1, 3, 'lord_crest'), C(-1, 33, 0.5, 2, 2, 2, 'lord_crest'), C(-0.5, 35, 0.5, 1, 5, 1, 'lord_crest')], lord, [8, 0, 0])] } };
  }
  {
    // a crown of thorns: a ring of spikes that lean out, the two at the back tallest and swept back
    const spikes = [];
    for (let i = 0; i < 9; i++) {
      const a = (i / 9) * Math.PI * 2;
      const x = Math.cos(a) * 3.6, z = Math.sin(a) * 3.6;
      const back = z > 1.5;
      const len = back ? 8 : i % 2 ? 5 : 3;
      spikes.push(B('crest_thorn_' + i, [x, 32, z], [C(x - 1, 32, z - 1, 2, 2, 2, 'lord_crest'), C(x - 0.5, 34, z - 0.5, 1, len - 2, 1, 'lord_crest'), C(x - 0.5, 32 + len, z - 0.5, 1, 1, 1, 'lord_tip')], [],
        [-Math.sin(a) * (back ? 38 : 24), 0, Math.cos(a) * (back ? 24 : 24)]));
    }
    RF.specs.majin_lord_crest = { name: 'majin_lord_crest', kind: 'piece', tex: [64, 64], tint: '#d0509c', glow: true,
      mounts: { head: [B('crest_ml', [0, 32, 0], [C(-4.5, 32, -4.5, 9, 1, 9, 'lord_crest')], spikes)] } };
  }
  // the burst behind the back: rays fan from between the shoulder blades in the plane of the back
  M.ray_fade = (x, y, w, h, r, face) => [0, clamp(Math.round(255 * (0.3 + 0.7 * (y / Math.max(1, h - 1))))), rgb(x + y === 0 ? GREY[0] : GREY[face === 'back' ? 1 : 0])];
  const burst = (name, tint, n, o) => {
    const rays = [];
    for (let i = 0; i < n; i++) {
      const long = i % 2 === 0;
      const len = long ? o.long : o.short;
      const w = long ? o.wide : 1;
      rays.push(B('ray_' + i, [0, 20, 4], [C(-w / 2, 20 + o.inner, 3.6, w, len, 1, 'ray_fade')], [], [0, 0, (i / n) * 360]));
    }
    RF.specs[name] = { name, kind: 'piece', tex: [64, 64], tint, glow: true, mounts: { body: [B('burst_' + name, [0, 20, 4], [C(-1.5, 18.5, 3.6, 3, 3, 1, 'lord_crest')], rays)] } };
  };
  burst('divine_elemental_aura', '#fff0b8', 16, { inner: 6, long: 10, short: 6, wide: 2 });
  burst('divine_majin_aura', '#e04068', 14, { inner: 5, long: 12, short: 6, wide: 3 });
})();
