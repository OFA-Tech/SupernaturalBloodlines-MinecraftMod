// Blockbench helper for the race-form pieces and bodies. Load it in the Blockbench app through the MCP's risky_eval:
//   (0, eval)(require('fs').readFileSync('<repo>/tools/art/blockbench/rf_lib.js', 'utf8'))
// then RF.make(spec) builds one asset in the open project (cubes, groups, a painted texture), RF.save(spec, dirs) writes the .bbmodel, the texture and the
// geometry JSON our renderer loads. Specs are in rf_specs_*.js. Coordinates are Blockbench's (y up, a player's feet at y 0, model centre at x 0 z 0).
(function () {
  const fs = require('fs');
  const path = require('path');
  const RF = (window.RF = window.RF || {});
  // the pivot of each player part in Blockbench coordinates (a piece's bones are placed from it)
  RF.ORIGINS = { head: [0, 24, 0], body: [0, 24, 0], right_arm: [-5, 22, 0], left_arm: [5, 22, 0], right_leg: [-1.9, 12, 0], left_leg: [1.9, 12, 0], root: [0, 24, 0] };

  function rng(seed) {
    let a = 0;
    for (const ch of seed) a = (a * 31 + ch.charCodeAt(0)) | 0;
    return function () {
      a |= 0; a = (a + 0x6d2b79f5) | 0;
      let t = Math.imul(a ^ (a >>> 15), 1 | a);
      t = (t + Math.imul(t ^ (t >>> 7), 61 | t)) ^ t;
      return ((t ^ (t >>> 14)) >>> 0) / 4294967296;
    };
  }
  const clamp = (v, lo = 0, hi = 255) => Math.max(lo, Math.min(hi, v));

  // ---- materials: (lx, ly, fw, fh, r) -> [grey 0..255, alpha 0..255]; the tint of the piece gives the colour ----
  const M = {
    solid: (x, y, w, h, r) => [228 + r() * 14 - 7, 255],
    horn: (x, y, w, h, r) => [clamp(250 - (y / h) * 55 - (y % 3 === 2 ? 18 : 0) + r() * 8), 255],
    scale: (x, y, w, h, r) => { const cx = (x + (Math.floor(y / 3) % 2)) % 3, cy = y % 3; return [clamp(235 - (cy === 2 ? 42 : 0) - (cx === 2 ? 24 : 0) + (cy === 0 && cx === 0 ? 14 : 0) + r() * 8), 255]; },
    feather: (x, y, w, h, r) => { const shaft = x === Math.floor(w / 2); return [clamp(shaft ? 255 : 236 - (x % 2) * 16 - (y > h * 0.72 ? 22 : 0) - (y > h * 0.9 ? 22 : 0) + r() * 6), y > h - 2 && x % 3 === 0 ? 0 : 255]; },
    fur: (x, y, w, h, r) => [clamp(226 + r() * 22 - 11 - (y % 4 === 3 ? 14 : 0) - ((x + y) % 7 === 0 ? 18 : 0)), 255],
    bone: (x, y, w, h, r) => { const crack = (x * 7 + y * 13) % 29 === 0; return [clamp(244 - (crack ? 70 : 0) - ((x + y) % 5 === 0 ? 10 : 0) + r() * 8), 255]; },
    metal: (x, y, w, h, r) => { const line = x % 8 === 0 || y % 8 === 0; const rivet = x % 8 === 1 && y % 8 === 1; return [clamp(line ? 150 : rivet ? 255 : 218 + (y % 8) * 2 + r() * 8), 255]; },
    bark: (x, y, w, h, r) => [clamp(210 - (x % 3 === 0 ? 52 : 0) - ((x * 5 + y * 3) % 23 === 0 ? 40 : 0) + r() * 14), 255],
    crystal: (x, y, w, h, r) => { const t = (x + y) / Math.max(1, w + h); return [clamp(168 + 87 * t + (x === y ? 30 : 0) + r() * 6), 240]; },
    flame: (x, y, w, h, r) => { const t = y / h; const a = clamp(255 * Math.pow(Math.max(0, 1 - t), 0.8) + (r() - 0.5) * 120 - (x % 3 === 0 ? 40 : 0)); return [clamp(255 - t * 60), a < 40 ? 0 : a]; },
    ghost: (x, y, w, h, r) => { const t = y / h; const a = clamp(225 * (1 - t * 0.95) + Math.sin(x * 1.3 + y * 0.5) * 24 + (r() - 0.5) * 30); return [clamp(245 - t * 40), a < 30 ? 0 : a]; },
    chitin: (x, y, w, h, r) => { const seg = y % 5; return [clamp(236 - (seg === 4 ? 56 : 0) - (seg === 0 ? -14 : 0) - ((x + Math.floor(y / 5) * 2) % 6 === 0 ? 14 : 0) + r() * 6), 255]; },
    skin: (x, y, w, h, r) => [clamp(228 + r() * 20 - 10 - ((x * 3 + y * 5) % 17 === 0 ? 26 : 0)), 255],
    glow: (x, y, w, h, r) => { const d = Math.hypot(x - w / 2, y - h / 2) / Math.max(1, Math.hypot(w / 2, h / 2)); return [clamp(255 - d * 40), 255]; },
    eye: (x, y, w, h, r) => { const d = Math.hypot(x - (w - 1) / 2, y - (h - 1) / 2); return [d < Math.min(w, h) * 0.22 ? 30 : d < Math.min(w, h) * 0.5 ? 255 : 150, 255]; },
    membrane: (x, y, w, h, r) => { const vein = (x + y * 2) % 7 === 0 || (x * 2 - y) % 9 === 0; return [clamp(vein ? 170 : 232 - (y / h) * 30 + r() * 8), 238]; },
    leaf: (x, y, w, h, r) => [clamp(226 - ((x + y) % 4 === 0 ? 38 : 0) + (x === Math.floor(w / 2) ? 22 : 0) + r() * 14), 255],
    cloth: (x, y, w, h, r) => [clamp(220 - (y % 4 === 3 ? 22 : 0) - ((x * 2 + y) % 11 === 0 ? 14 : 0) + r() * 8), 255],
  };
  const patch = (x, y, k) => ((x * 7 + y * 13 + x * y * 3 + k) % 11) < 6;
  Object.assign(M, {
    skull: (x, y, w, h, r) => { const eye = (y >= 3 && y <= 4) && ((x >= 1 && x <= 2) || (x >= 5 && x <= 6)); const nose = y >= 5 && y <= 6 && (x === 3 || x === 4); const teeth = y === 7 && x % 2 === 0; return [eye || nose ? 20 : teeth ? 120 : clamp(244 - ((x + y) % 6 === 0 ? 14 : 0) + r() * 6), 255]; },
    void: (x, y, w, h, r) => [clamp(40 + r() * 30 + (r() > 0.97 ? 150 : 0)), 255],
    ribs: (x, y, w, h, r) => { const spine = x === Math.floor(w / 2) || x === Math.floor(w / 2) - 1; const rib = y % 3 !== 2 && y > 1 && y < h - 3; return rib || spine ? [clamp(244 - (y % 3) * 14 + r() * 6), 255] : [0, 0]; },
    limbbone: (x, y, w, h, r) => { const c = x === Math.floor(w / 2) || x === Math.floor(w / 2) - 1; const joint = y < 2 || (y >= Math.floor(h / 2) - 1 && y <= Math.floor(h / 2)) || y > h - 3; return c || (joint && x > 0 && x < w - 1) ? [clamp(244 - (x % 2) * 12 + r() * 6), 255] : [0, 0]; },
    stone: (x, y, w, h, r) => (patch(x, y, 1) ? [clamp(196 + r() * 30 - ((x + y) % 5 === 0 ? 40 : 0)), 255] : [0, 0]),
    plates: (x, y, w, h, r) => (patch(x, y, 4) ? [clamp(208 - (x % 3 === 0 ? 46 : 0) + r() * 16), 255] : [0, 0]),
    oni: (x, y, w, h, r) => [clamp(228 + r() * 20 - 10 - ((x * 3 + y * 5) % 17 === 0 ? 30 : 0)), 205],
    tentacle: (x, y, w, h, r) => [clamp(226 - (y % 3 === 1 ? 60 : 0) + r() * 10), 255],
  });
  RF.materials = M;

  const FACE_LIGHT = { top: 1.0, front: 0.9, left: 0.76, right: 0.76, back: 0.7, bottom: 0.55 };

  // own: the spec's own materials (spec.materials), looked up before the shared ones, for a spec whose material name another spec file also defines
  function paintCube(ctx, c, name, own) {
    const [w, h, d] = c.s.map((n) => Math.max(1, Math.ceil(n)));
    const [u, v] = c.uv;
    const r = rng(name + (c.mat || '') + u + ',' + v);
    const faces = {
      top: [u + d, v, w, d], bottom: [u + d + w, v, w, d],
      right: [u, v + d, d, h], front: [u + d, v + d, w, h], left: [u + d + w, v + d, d, h], back: [u + 2 * d + w, v + d, w, h],
    };
    for (const [face, [fx, fy, fw, fh]] of Object.entries(faces)) {
      const key = (c.faces && c.faces[face]) || c.mat || 'solid';
      const mat = (own && own[key]) || M[key];
      const img = ctx.getImageData(fx, fy, fw, fh);
      for (let y = 0; y < fh; y++) for (let x = 0; x < fw; x++) {
        let [g, a, rgb] = mat(x, y, fw, fh, r, face);
        const edge = x === 0 || y === 0 || x === fw - 1 || y === fh - 1;
        const i = (y * fw + x) * 4;
        if (rgb) {
          // a material that paints real colours (the slimes' ramps): used as it is, the ramp already holds the light
          img.data[i] = rgb[0]; img.data[i + 1] = rgb[1]; img.data[i + 2] = rgb[2];
        } else {
          g = clamp(g * FACE_LIGHT[face] * (edge && fw > 2 && fh > 2 ? 0.86 : 1) * (c.shade || 1));
          img.data[i] = img.data[i + 1] = img.data[i + 2] = g;
        }
        img.data[i + 3] = a;
      }
      ctx.putImageData(img, fx, fy);
    }
  }

  function walk(bones, fn, parent) { for (const b of bones) { fn(b, parent); walk(b.kids || [], fn, b); } }

  // cubes without a uv get one: shelf packing of their unwrapped boxes, in file order
  RF.pack = function (spec) {
    const [W, H] = spec.tex;
    let x = 0, y = 0, rowH = 0;
    const used = [];
    walk(Object.values(spec.mounts).flat(), (b) => {}, null);
    function each(bones) { for (const b of bones) { for (const c of b.cubes || []) place(c); each(b.kids || []); } }
    function place(c) {
      if (c.uv) return;
      const w = Math.ceil(2 * Math.ceil(c.s[2]) + 2 * Math.ceil(c.s[0])), h = Math.ceil(Math.ceil(c.s[2]) + Math.ceil(c.s[1]));
      if (x + w > W) { x = 0; y += rowH; rowH = 0; }
      if (y + h > H) throw new Error(spec.name + ': the cubes do not fit in ' + W + 'x' + H);
      c.uv = [x, y]; x += w; rowH = Math.max(rowH, h);
    }
    // explicit uvs first would be better; specs use either all explicit or all auto
    Object.values(spec.mounts).forEach(each);
  };

  // A bat wing: a dark arm spar up to the wrist, finger ribs fanning down from it, and ONE flat membrane plate between them whose silhouette (the top line along the arm,
  // the scalloped lower edge) is the texture's alpha, the whole wing swept back about the shoulder. cfg: k (size), turn (sweep, degrees), slope (extra depth per column
  // for the ribs), ramp (the four membrane colours, light to dark), arm and rib (material names), y0 (the shoulder's height). Returns the two bones, wing_r and wing_l.
  RF.batWing = function (cfg) {
    const k = cfg.k || 1;
    const P = (pts) => pts.map(([u, v]) => [Math.round(u * k), Math.round(v * k)]);
    const topPts = P([[0, 2], [6, 13], [15, 9]]);
    const wrist = topPts[1];
    const tips = P([[15, 9], [14, 1], [10, -8], [5, -12]]);
    const base = P([[0, -6]])[0];
    const lower = [base, ...[...tips].sort((a, b) => a[0] - b[0])];
    const W = tips[0][0] + 1;
    const scallop = Math.max(1, Math.round(2.4 * k));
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
    // the membrane: opaque between the lower edge and the top line; the four shades run from the top (light) to the lower edge (dark), the very edge the darkest
    const make = (flip) => (x, y, w, h, r, face) => {
      let u = x;
      // a face seen from the front has its first column at the wing's outer end on the left wing's mirror: flip says which
      if ((face === 'back') !== flip) u = w - 1 - x;
      const v = vmax - y;
      const top = interp(topPts, u), bot = bottomAt(u);
      // the plate is one pixel thick: its four edge faces stay empty, or they draw a straight box frame round the wing
      if (face !== 'front' && face !== 'back') return [0, 0, [0, 0, 0]];
      if (v > top + 0.5 || v < bot - 0.5) return [0, 0, [0, 0, 0]];
      const up = top - v;
      const edge = v - bot < 1.2;
      const i = edge ? 3 : up < 2.5 ? 0 : v > (top + bot) / 2 ? 1 : 2;
      const c = cfg.ramp[i];
      return [0, 255, [c >> 16, (c >> 8) & 255, c & 255]];
    };
    const id = cfg.id;
    RF.materials[id + '_l'] = make(false);
    RF.materials[id + '_r'] = make(true);
    return [-1, 1].map((s) => {
      const cubes = [];
      const xOf = (u) => (s > 0 ? 2 + u : -3 - u);
      const y0 = cfg.y0 || 20;
      // the plate: x from the shoulder out, y from the lowest scallop to the top line, one pixel thick
      cubes.push({ f: [s > 0 ? 2 : -2 - W, y0 + vmin, 3], s: [W, H, 1], mat: id + (s > 0 ? '_l' : '_r') });
      cubes.push({ f: [s > 0 ? 1 : -3, y0 - 1, 2], s: [2, 5, 2], mat: cfg.arm });
      for (let u = 0; u < W; u++) {
        cubes.push({ f: [xOf(u), y0 + Math.round(interp(topPts, u)) - 1, 2.6], s: [1, 1, 1], mat: cfg.arm });
      }
      for (const [tu, tv] of tips) {
        const n = Math.max(Math.abs(tu - wrist[0]), Math.abs(tv - wrist[1]));
        for (let i = 0; i <= n; i++) {
          const u = Math.round(wrist[0] + ((tu - wrist[0]) * i) / n);
          const v = Math.round(wrist[1] + ((tv - wrist[1]) * i) / n);
          cubes.push({ f: [xOf(u), y0 + v - 0.5, 2.7], s: [1, 1, 1], mat: cfg.rib || cfg.arm });
        }
      }
      return { n: s < 0 ? 'wing_r' : 'wing_l', o: [2 * s, y0, 3], r: [0, s * (cfg.turn || 0), 0], cubes };
    });
  };
  RF.make = function (spec) {
    RF.pack(spec);
    Project.texture_width = spec.tex[0];
    Project.texture_height = spec.tex[1];
    Project.name = spec.name;
    Project.box_uv = true;
    Outliner.root.slice().forEach((n) => n.remove && n.remove());
    Texture.all.slice().forEach((t) => t.remove());
    const canvas = document.createElement('canvas');
    canvas.width = spec.tex[0]; canvas.height = spec.tex[1];
    const ctx = canvas.getContext('2d', { willReadFrequently: true });
    function build(b, parent) {
      const g = new Group({ name: b.n, origin: b.o, rotation: b.r || [0, 0, 0] }).init();
      if (parent) g.addTo(parent);
      for (const c of b.cubes || []) {
        const cube = new Cube({ name: b.n, from: c.f, to: [c.f[0] + c.s[0], c.f[1] + c.s[1], c.f[2] + c.s[2]], origin: b.o, uv_offset: c.uv, inflate: c.inf || 0, mirror_uv: !!c.mir, box_uv: true }).init();
        cube.addTo(g);
        if (c.mat || c.paint !== false) paintCube(ctx, c, spec.name + b.n, spec.materials);
      }
      (b.kids || []).forEach((k) => build(k, g));
      return g;
    }
    const mounts = spec.mounts; // { attach: [bones] }
    for (const [attach, bones] of Object.entries(mounts)) {
      if (spec.kind === 'piece') {
        const m = new Group({ name: '@' + attach, origin: RF.ORIGINS[attach] }).init();
        bones.forEach((b) => build(b, m));
      } else {
        bones.forEach((b) => build(b, null));
      }
    }
    const tex = new Texture({ name: spec.name + '.png', mode: 'bitmap', saved: false });
    tex.fromDataURL(canvas.toDataURL('image/png')).add(false);
    Cube.all.filter((c) => !c.name.startsWith('ref_')).forEach((c) => c.applyTexture(tex, true));
    RF.canvas = canvas;
    Canvas.updateAll();
    return Cube.all.length;
  };

  // step 1 of a preview: the tint is multiplied into the texture (the game does it on the fly), and a reference player is added when the spec asks for one;
  // the image of the texture loads asynchronously, so shoot in a later call
  RF.prep = function (spec) {
    const tex = Texture.all.find((t) => t.name === spec.name + '.png');
    const c = document.createElement('canvas');
    c.width = RF.canvas.width; c.height = RF.canvas.height;
    const x = c.getContext('2d');
    x.drawImage(RF.canvas, 0, 0);
    const rgb = parseInt((spec.tint || '#ffffff').replace('#', ''), 16);
    const img = x.getImageData(0, 0, c.width, c.height);
    for (let i = 0; i < img.data.length; i += 4) {
      img.data[i] = (img.data[i] * ((rgb >> 16) & 255)) / 255;
      img.data[i + 1] = (img.data[i + 1] * ((rgb >> 8) & 255)) / 255;
      img.data[i + 2] = (img.data[i + 2] * (rgb & 255)) / 255;
    }
    x.putImageData(img, 0, 0);
    tex.fromDataURL(c.toDataURL('image/png'));
    RF.ref = spec.kind === 'piece';
    return 'ok';
  };

  // step 2: a contact sheet of the open model from several angles (the scene is drawn by three.js into a canvas of our own: the MCP's screenshot cannot be
  // written to a file)
  RF.shot = function (file, opts) {
    opts = opts || {};
    const size = opts.size || 256;
    const views = opts.views || [{ pos: [28, 36, 40], target: [0, 26, 0] }, { pos: [-40, 34, -24], target: [0, 26, 0] }, { pos: [0, 70, 6], target: [0, 24, 0] }];
    const renderer = new THREE.WebGLRenderer({ antialias: false, alpha: true, preserveDrawingBuffer: true });
    renderer.setSize(size, size);
    renderer.setClearColor(0x000000, 0);
    const sheet = document.createElement('canvas');
    sheet.width = size * views.length; sheet.height = size;
    const ctx = sheet.getContext('2d');
    ctx.fillStyle = opts.bg || '#9aa4b8'; ctx.fillRect(0, 0, sheet.width, sheet.height);
    // a dummy player drawn in the scene for judging a piece in place (single-texture formats cannot give it a texture of its own)
    const refMeshes = [];
    if (RF.ref) {
      const parts = [[-4, 24, -4, 8, 8, 8], [-4, 12, -2, 8, 12, 4], [-8, 12, -2, 4, 12, 4], [4, 12, -2, 4, 12, 4], [-3.9, 0, -2, 4, 12, 4], [-0.1, 0, -2, 4, 12, 4]];
      if (opts.noLegs) parts.length = 4; // a lower body stands in for the legs (the game leaves them out)
      parts.forEach((p, i) => {
        const m = new THREE.Mesh(new THREE.BoxGeometry(p[3], p[4], p[5]), new THREE.MeshBasicMaterial({ color: i === 0 ? 0x6a7288 : 0x4e566c }));
        m.position.set(p[0] + p[3] / 2, p[1] + p[4] / 2, p[2] + p[5] / 2);
        Canvas.scene.add(m);
        refMeshes.push(m);
      });
    }
    const hidden = [];
    Canvas.scene.traverse((o) => { if (o.visible && (o.type === 'GridHelper' || o.name === 'grid_group' || o.isLine)) { hidden.push(o); o.visible = false; } });
    views.forEach((v, i) => {
      const cam = new THREE.PerspectiveCamera(opts.fov || 35, 1, 0.1, 4000);
      cam.position.set(v.pos[0], v.pos[1], v.pos[2]);
      cam.lookAt(new THREE.Vector3(v.target[0], v.target[1], v.target[2]));
      renderer.clear();
      renderer.render(Canvas.scene, cam);
      ctx.drawImage(renderer.domElement, i * size, 0);
    });
    hidden.forEach((o) => (o.visible = true));
    refMeshes.forEach((m) => Canvas.scene.remove(m));
    renderer.dispose();
    fs.mkdirSync(path.dirname(file), { recursive: true });
    fs.writeFileSync(file, Buffer.from(sheet.toDataURL('image/png').split(',')[1], 'base64'));
    return file;
  };
  // the geometry JSON of our renderer: bones y down, pivots relative to the parent, cubes relative to the bone pivot
  RF.geometry = function (spec) {
    const out = { texture: spec.tex, tint: spec.tint || '#ffffff', mounts: [] };
    if (spec.glow) out.glow = true;
    if (spec.scale && spec.scale !== 1) out.scale = spec.scale;
    if (spec.accent) out.accent = spec.accent; // a second grey texture (accents/<name>.png) drawn again at its own tint, full bright if glow
    const r3 = (a) => a.map((n) => Math.round(n * 1000) / 1000);
    function bone(b, parentOrigin) {
      const o = { name: b.n, pivot: r3([b.o[0] - parentOrigin[0], parentOrigin[1] - b.o[1], b.o[2] - parentOrigin[2]]) };
      const rot = b.r || [0, 0, 0];
      if (rot.some((n) => n)) o.rotation = r3([(-rot[0] * Math.PI) / 180, (-rot[1] * Math.PI) / 180, (rot[2] * Math.PI) / 180]);
      o.cubes = (b.cubes || []).map((c) => {
        const cube = { origin: r3([c.f[0] - b.o[0], b.o[1] - (c.f[1] + c.s[1]), c.f[2] - b.o[2]]), size: r3(c.s), uv: c.uv };
        if (c.inf) cube.inflate = c.inf;
        if (c.mir) cube.mirror = true;
        return cube;
      });
      if (b.kids && b.kids.length) o.children = b.kids.map((k) => bone(k, b.o));
      return o;
    }
    for (const [attach, bones] of Object.entries(spec.mounts)) {
      const origin = spec.kind === 'piece' ? RF.ORIGINS[attach] : RF.ORIGINS.root;
      out.mounts.push({ attach: spec.kind === 'piece' ? attach : 'root', bones: bones.map((b) => bone(b, origin)) });
    }
    return out;
  };

  RF.save = function (spec, dirs) {
    const dir = (d) => { fs.mkdirSync(d, { recursive: true }); return d; };
    const geoDir = dir(path.join(dirs.assets, 'race_forms/geo', spec.kind === 'piece' ? 'pieces' : 'models'));
    const texDir = dir(path.join(dirs.assets, 'textures/entity/race_forms', spec.kind === 'piece' ? 'pieces' : 'models'));
    const srcDir = dir(path.join(dirs.sources, spec.kind === 'piece' ? 'pieces' : 'models'));
    fs.writeFileSync(path.join(geoDir, spec.name + '.json'), JSON.stringify(RF.geometry(spec), null, 1) + '\n');
    fs.writeFileSync(path.join(texDir, spec.name + '.png'), Buffer.from(RF.canvas.toDataURL('image/png').split(',')[1], 'base64'));
    const bb = Codecs.project.compile();
    fs.writeFileSync(path.join(srcDir, spec.name + '.bbmodel'), typeof bb === 'string' ? bb : JSON.stringify(bb));
    return spec.name;
  };

  RF.help = 'RF.make(spec) -> RF.save(spec, {assets, sources}); RF.materials lists the paint materials';
})();
