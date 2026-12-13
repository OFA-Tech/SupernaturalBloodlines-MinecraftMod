// Builds pieces from rf_specs_*.js without the Blockbench app (which is one shared window, so two builders at once can overwrite each other's project):
//   node tools/art/blockbench/rf_offline.js [--out <dir>] <piece> [<piece> ...]
// A body with an `accent` (a second grey texture, textures/entity/race_forms/accents/<name>.png, of the cubes marked `acc`) writes and checks that texture too.
//   node tools/art/blockbench/rf_offline.js --check [<piece> ...]   (no piece: all) compares with the committed geometry and texture, exits 1 on a difference
// Verified against Blockbench's own export (see --check on the committed pieces): geometry and texture of pieces; the .bbmodel is only a close copy (uuids, colour indices).
// It paints each cube with rf_lib.js's own materials and writes what RF.save writes: the geometry JSON and the texture under src/main/resources/assets/supernaturalbloodlines
// (or <dir>/assets when --out is given) and the .bbmodel under tools/art/blockbench/pieces (or <dir>/sources). Pieces (kind 'piece') and bodies (kind 'model', under race_forms/geo/models and tools/art/blockbench/models).
const fs = require('fs');
const path = require('path');
const zlib = require('zlib');
const crypto = require('crypto');

const root = path.resolve(__dirname, '../../..');
const args = process.argv.slice(2);
let out = null;
if (args[0] === '--out') { out = path.resolve(args[1]); args.splice(0, 2); }
const dirs = out ? { assets: path.join(out, 'assets'), sources: path.join(out, 'sources') } : { assets: path.join(root, 'src/main/resources/assets/supernaturalbloodlines'), sources: __dirname };

const win = {};
const load = (f) => new Function('window', 'require', fs.readFileSync(f, 'utf8'))(win, require);
load(path.join(__dirname, 'rf_lib.js'));
const RF = win.RF;
// helper files (rf_specs_*common*.js) first: the body specs use them whatever their names sort as
for (const f of fs.readdirSync(__dirname).filter((n) => /^rf_specs_.*\.js$/.test(n)).sort((a, b) => (/common/.test(b) - /common/.test(a)) || (a < b ? -1 : 1))) load(path.join(__dirname, f));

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
const FACE_LIGHT = { top: 1.0, front: 0.9, left: 0.76, right: 0.76, back: 0.7, bottom: 0.55 };
// the same painting as rf_lib's paintCube
function paintCube(buf, W, c, name, accent, own) {
  // the accent layer holds only the cubes with `acc` (painted with that material, full bright); the coat leaves them empty
  if (!!c.acc !== !!accent) return;
  const [w, h, d] = c.s.map((n) => Math.max(1, Math.ceil(n)));
  const [u, v] = c.uv;
  const r = rng(name + (c.mat || '') + u + ',' + v);
  const faces = { top: [u + d, v, w, d], bottom: [u + d + w, v, w, d], right: [u, v + d, d, h], front: [u + d, v + d, w, h], left: [u + d + w, v + d, d, h], back: [u + 2 * d + w, v + d, w, h] };
  for (const [face, [fx, fy, fw, fh]] of Object.entries(faces)) {
    const key = accent ? c.acc : (c.faces && c.faces[face]) || c.mat || 'solid';
    const mat = (own && own[key]) || RF.materials[key];   // a spec's own materials first (rf_lib.js's paintCube does the same)
    if (!mat) throw new Error('no material ' + c.mat);
    for (let y = 0; y < fh; y++) for (let x = 0; x < fw; x++) {
      let [g, a, rgb] = mat(x, y, fw, fh, r, face);
      const edge = x === 0 || y === 0 || x === fw - 1 || y === fh - 1;
      const i = ((fy + y) * W + fx + x) * 4;
      if (rgb) { buf[i] = rgb[0]; buf[i + 1] = rgb[1]; buf[i + 2] = rgb[2]; } else { g = clamp(g * FACE_LIGHT[face] * (edge && fw > 2 && fh > 2 ? 0.86 : 1) * (c.shade || 1)); buf[i] = buf[i + 1] = buf[i + 2] = g; }
      buf[i + 3] = a;
    }
  }
}
function crc32(buf) {
  let c, crc = 0xffffffff;
  for (let n = 0; n < buf.length; n++) { c = (crc ^ buf[n]) & 0xff; for (let k = 0; k < 8; k++) c = c & 1 ? 0xedb88320 ^ (c >>> 1) : c >>> 1; crc = (crc >>> 8) ^ c; }
  return (crc ^ 0xffffffff) >>> 0;
}
function png(buf, W, H) {
  const raw = Buffer.alloc((W * 4 + 1) * H);
  for (let y = 0; y < H; y++) Buffer.from(buf.buffer, y * W * 4, W * 4).copy(raw, y * (W * 4 + 1) + 1);
  const chunk = (type, data) => { const len = Buffer.alloc(4); len.writeUInt32BE(data.length); const td = Buffer.concat([Buffer.from(type), data]); const crc = Buffer.alloc(4); crc.writeUInt32BE(crc32(td)); return Buffer.concat([len, td, crc]); };
  const ihdr = Buffer.alloc(13); ihdr.writeUInt32BE(W, 0); ihdr.writeUInt32BE(H, 4); ihdr[8] = 8; ihdr[9] = 6;
  return Buffer.concat([Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]), chunk('IHDR', ihdr), chunk('IDAT', zlib.deflateSync(raw)), chunk('IEND', Buffer.alloc(0))]);
}
const uuid = (key) => { const h = crypto.createHash('sha1').update(key).digest('hex'); return `${h.slice(0, 8)}-${h.slice(8, 12)}-${h.slice(12, 16)}-${h.slice(16, 20)}-${h.slice(20, 32)}`; };
const round = (n) => Math.round(n * 1000) / 1000;

// the project file Blockbench saves: groups in creation order, the outliner tree by uuid, cubes with their box-uv faces
function bbmodel(spec, pngBytes) {
  const groups = [];
  const elements = [];
  const group = (name, origin, rotation, key) => ({ name, uuid: uuid(key), export: true, locked: false, scope: 0, selected: false, visibility: true, _static: { properties: {}, temp_data: {} }, origin, rotation, color: 0, children: [], reset: false, shade: true, mirror_uv: false, autouv: 0, isOpen: false, primary_selected: false });
  function cubeElement(c, bone, key) {
    const [w, h, d] = c.s;
    const [u, v] = c.uv;
    const f = (a, b, e, g) => ({ uv: [round(a), round(b), round(e), round(g)], texture: 0 });
    const el = { name: bone.n, box_uv: true, render_order: 'default', locked: false, export: true, scope: 0, allow_mirror_modeling: true, from: c.f.map(round), to: c.f.map((x, i) => round(x + c.s[i])), autouv: 0, color: elements.length % 9 };
    if (c.inf) el.inflate = c.inf;
    el.origin = bone.o;
    if (u || v) el.uv_offset = [u, v];
    if (c.mir) el.mirror_uv = true;
    el.faces = { north: f(u + d, v + d, u + d + w, v + d + h), east: f(u, v + d, u + d, v + d + h), south: f(u + 2 * d + w, v + d, u + 2 * d + 2 * w, v + d + h), west: f(u + d + w, v + d, u + 2 * d + w, v + d + h), up: f(u + d + w, v + d, u + d, v), down: f(u + d + 2 * w, v, u + d + w, v + d) };
    el.type = 'cube';
    el.uuid = uuid(key);
    return el;
  }
  function build(b, path_) {
    const key = path_ + '/' + b.n;
    const g = group(b.n, b.o, b.r || [0, 0, 0], key);
    groups.push(g);
    const node = { uuid: g.uuid, isOpen: false, children: [] };
    (b.cubes || []).forEach((c, i) => { const el = cubeElement(c, b, key + '#' + i); elements.push(el); node.children.push(el.uuid); });
    (b.kids || []).forEach((k) => node.children.push(build(k, key)));
    return node;
  }
  const outliner = [];
  for (const [attach, bones] of Object.entries(spec.mounts)) {
    if (spec.kind === 'model') { bones.forEach((b) => outliner.push(build(b, spec.name))); continue; }
    const m = group('@' + attach, RF.ORIGINS[attach], [0, 0, 0], spec.name + '/@' + attach);
    groups.push(m);
    outliner.push({ uuid: m.uuid, isOpen: false, children: bones.map((b) => build(b, spec.name + '/@' + attach)) });
  }
  const [W, H] = spec.tex;
  const texture = { name: spec.name + '.png', path: '', folder: '', namespace: '', id: '0', group: '', scope: 0, width: 0, height: 0, uv_width: W, uv_height: H, particle: false, use_as_default: false, layers_enabled: false, sync_to_project: '', file_format: 'png', render_mode: 'default', render_sides: 'auto', wrap_mode: 'limited', pbr_channel: 'color', fps: 7, force_translucent: false, frame_time: 1, frame_order_type: 'loop', frame_order: '', frame_interpolate: false, visible: true, internal: true, saved: false, uuid: uuid(spec.name + '/texture'), source: 'data:image/png;base64,' + pngBytes.toString('base64') };
  return { meta: { format_version: '5.0', model_format: 'modded_entity', box_uv: true }, name: spec.name, model_identifier: '', modded_entity_entity_class: '', modded_entity_version: '1.17', modded_entity_flip_y: true, visible_box: [1, 1, 0], variable_placeholders: '', multi_file_ruleset: '', variable_placeholder_buttons: [], timeline_setups: [], unhandled_root_fields: {}, ai_used: true, ai_agents: 'opencode', resolution: { width: W, height: H }, elements, groups, outliner, textures: [texture] };
}

function eachCube(bones, fn) { for (const b of bones) { for (const c of b.cubes || []) fn(c, b); eachCube(b.kids || [], fn); } }
const mkdir = (d) => { fs.mkdirSync(d, { recursive: true }); return d; };

// reads an 8-bit RGBA png (what Blockbench and this tool write) into a Uint8Array of W*H*4
function decodePng(bytes) {
  let pos = 8, W = 0, H = 0;
  const idat = [];
  while (pos < bytes.length) {
    const len = bytes.readUInt32BE(pos), type = bytes.toString('latin1', pos + 4, pos + 8), data = bytes.subarray(pos + 8, pos + 8 + len);
    if (type === 'IHDR') { W = data.readUInt32BE(0); H = data.readUInt32BE(4); if (data[8] !== 8 || data[9] !== 6) throw new Error('not 8-bit RGBA'); }
    if (type === 'IDAT') idat.push(data);
    pos += 12 + len;
  }
  const raw = zlib.inflateSync(Buffer.concat(idat)), stride = W * 4, out = new Uint8Array(W * H * 4);
  for (let y = 0; y < H; y++) {
    const ft = raw[y * (stride + 1)];
    for (let x = 0; x < stride; x++) {
      const cur = raw[y * (stride + 1) + 1 + x];
      const a = x >= 4 ? out[y * stride + x - 4] : 0, b = y > 0 ? out[(y - 1) * stride + x] : 0, c = x >= 4 && y > 0 ? out[(y - 1) * stride + x - 4] : 0;
      const p = a + b - c, pa = Math.abs(p - a), pb = Math.abs(p - b), pc = Math.abs(p - c);
      out[y * stride + x] = (cur + [0, a, b, (a + b) >> 1, pa <= pb && pa <= pc ? a : pb <= pc ? b : c][ft]) & 255;
    }
  }
  return { W, H, px: out };
}

// --check: re-exports each piece in memory and compares it with what is committed (geometry JSON byte for byte, texture pixel for pixel, the colour of fully
// transparent pixels ignored, translucent ones within the rounding of premultiplied alpha), so a change in rf_lib.js that this tool does not follow, or art that was edited by hand, shows up as a difference. Exits 1 on any.
// A piece listed in race_forms/part_ramps.json is saved with each material's four shades encoded as greys (what tools/art/part_ramps.py does after an export), so
// PartRamps can recolour every material on its own: shade s of material m becomes grey 252 - 48 s - m. A colour of no listed ramp is left as it is.
const RAMPS = (() => {
  const f = path.join(dirs.assets, 'race_forms/part_ramps.json');
  const out = {};
  if (!fs.existsSync(f)) return out;
  for (const [names, ramps] of Object.entries(JSON.parse(fs.readFileSync(f, 'utf8')))) {
    const map = new Map();
    ramps.forEach((ramp, m) => ramp.split(' ').forEach((hex, s) => map.set(parseInt(hex, 16), 252 - 48 * s - m)));
    for (const n of names.split(' ')) out[n] = map;
  }
  return out;
})();
function partRamps(name, buf) {
  const map = RAMPS[name];
  if (!map) return;
  for (let i = 0; i < buf.length; i += 4) {
    if (!buf[i + 3]) continue;
    const g = map.get((buf[i] << 16) | (buf[i + 1] << 8) | buf[i + 2]);
    if (g !== undefined) buf[i] = buf[i + 1] = buf[i + 2] = g;
  }
}

const check = args[0] === '--check';
if (check) args.shift();
const names = args.length ? args : check ? Object.keys(RF.specs).filter((n) => ['piece', 'model'].includes(RF.specs[n].kind)).sort() : [];
let bad = 0;
for (const name of names) {
  const spec = RF.specs[name];
  if (!spec || !['piece', 'model'].includes(spec.kind)) throw new Error(name + ' is not a piece or body spec');
  const sub = spec.kind === 'piece' ? 'pieces' : 'models';
  RF.pack(spec);
  const [W, H] = spec.tex;
  const buf = new Uint8ClampedArray(W * H * 4);
  for (const bones of Object.values(spec.mounts)) eachCube(bones, (c, b) => paintCube(buf, W, c, spec.name + b.n, false, spec.materials));
  partRamps(name, buf);
  const pngBytes = png(buf, W, H);
  let accBuf = null;
  if (spec.accent) {
    accBuf = new Uint8ClampedArray(W * H * 4);
    for (const bones of Object.values(spec.mounts)) eachCube(bones, (c, b) => paintCube(accBuf, W, c, spec.name + b.n, true, spec.materials));
  }
  const geo = JSON.stringify(RF.geometry(spec), null, 1) + '\n';
  if (check) {
    const geoFile = path.join(dirs.assets, 'race_forms/geo', sub, name + '.json'), texFile = path.join(dirs.assets, 'textures/entity/race_forms', sub, name + '.png');
    const problems = [];
    if (!fs.existsSync(geoFile) || !fs.existsSync(texFile)) problems.push('not committed');
    else {
      if (fs.readFileSync(geoFile, 'utf8') !== geo) problems.push('geometry differs');
      const have = decodePng(fs.readFileSync(texFile));
      let diff = 0;
      if (have.W !== W || have.H !== H) diff = -1;
      else for (let i = 0; i < W * H * 4; i += 4) {
        const tol = buf[i + 3] < 255 ? Math.max(1, Math.ceil(128 / buf[i + 3])) : 0;   // the app's canvas keeps colours premultiplied by alpha, which costs translucent pixels a few levels
        const same = have.px[i + 3] === buf[i + 3] && (buf[i + 3] === 0 || [0, 1, 2].every((k) => Math.abs(have.px[i + k] - buf[i + k]) <= tol));
        if (!same) diff++;
      }
      if (diff) problems.push(diff < 0 ? 'texture size differs' : diff + ' texture pixels differ');
      if (accBuf) {
        const accFile = path.join(dirs.assets, 'textures/entity/race_forms/accents', name + '.png');
        if (!fs.existsSync(accFile)) problems.push('accent texture not committed');
        else {
          const ha = decodePng(fs.readFileSync(accFile));
          let d2 = 0;
          for (let i = 0; i < W * H * 4; i += 4) if (ha.px[i + 3] !== accBuf[i + 3] || (accBuf[i + 3] !== 0 && [0, 1, 2].some((k) => ha.px[i + k] !== accBuf[i + k]))) d2++;
          if (d2) problems.push(d2 + ' accent texture pixels differ');
        }
      }
    }
    if (problems.length) { bad++; console.log('DIFF ' + name + ': ' + problems.join(', ')); } else console.log('ok   ' + name);
    continue;
  }
  fs.writeFileSync(path.join(mkdir(path.join(dirs.assets, 'race_forms/geo', sub)), name + '.json'), geo);
  fs.writeFileSync(path.join(mkdir(path.join(dirs.assets, 'textures/entity/race_forms', sub)), name + '.png'), pngBytes);
  if (accBuf) fs.writeFileSync(path.join(mkdir(path.join(dirs.assets, 'textures/entity/race_forms/accents')), name + '.png'), png(accBuf, W, H));
  fs.writeFileSync(path.join(mkdir(path.join(dirs.sources, sub)), name + '.bbmodel'), JSON.stringify(bbmodel(spec, pngBytes)));
  console.log(name, W + 'x' + H);
}
if (bad) process.exit(1);
