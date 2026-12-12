// Runs rf_lib.js and an rf_specs_*.js file with Node instead of the Blockbench app: the same RF.make / RF.save (geometry JSON, texture, .bbmodel source),
// with the few Blockbench objects they touch stood in. Useful when the Blockbench app is busy with another project.
//   node tools/art/blockbench/rf_node.js rf_specs_batch4e.js [name ...]     (no names: every spec the file adds)
const fs = require('fs');
const path = require('path');
const zlib = require('zlib');
const crypto = require('crypto');

function png(w, h, data) {
  const chunk = (type, body) => {
    const len = Buffer.alloc(4);
    len.writeUInt32BE(body.length);
    const tb = Buffer.concat([Buffer.from(type, 'ascii'), body]);
    const crc = Buffer.alloc(4);
    crc.writeUInt32BE(zlib.crc32(tb) >>> 0);
    return Buffer.concat([len, tb, crc]);
  };
  const ihdr = Buffer.alloc(13);
  ihdr.writeUInt32BE(w, 0);
  ihdr.writeUInt32BE(h, 4);
  ihdr[8] = 8; ihdr[9] = 6; ihdr[10] = 0; ihdr[11] = 0; ihdr[12] = 0;
  const raw = Buffer.alloc((w * 4 + 1) * h);
  for (let y = 0; y < h; y++) {
    raw[y * (w * 4 + 1)] = 0;
    Buffer.from(data.buffer, data.byteOffset + y * w * 4, w * 4).copy(raw, y * (w * 4 + 1) + 1);
  }
  return Buffer.concat([Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]), chunk('IHDR', ihdr), chunk('IDAT', zlib.deflateSync(raw, { level: 9 })), chunk('IEND', Buffer.alloc(0))]);
}

function canvas() {
  const c = {
    width: 0, height: 0, data: null,
    getContext() {
      if (!c.data) c.data = new Uint8ClampedArray(c.width * c.height * 4);
      return {
        getImageData(x, y, w, h) {
          const d = new Uint8ClampedArray(w * h * 4);
          for (let j = 0; j < h; j++) d.set(c.data.subarray(((y + j) * c.width + x) * 4, ((y + j) * c.width + x + w) * 4), j * w * 4);
          return { data: d, width: w, height: h };
        },
        putImageData(img, x, y) {
          for (let j = 0; j < img.height; j++) c.data.set(img.data.subarray(j * img.width * 4, (j + 1) * img.width * 4), ((y + j) * c.width + x) * 4);
        },
        drawImage(src) { c.data.set(src.data); },
      };
    },
    toDataURL() { c.getContext(); return 'data:image/png;base64,' + png(c.width, c.height, c.data).toString('base64'); },
  };
  return c;
}

const uuid = () => crypto.randomUUID();
const state = { groups: [], cubes: [], root: [] };
global.window = global;
global.require = require;
global.document = { createElement: () => canvas() };
global.Project = {};
global.Canvas = { updateAll() {} };
global.Outliner = { get root() { return state.root; } };
global.Group = class {
  constructor(o) { Object.assign(this, o); this.uuid = uuid(); this.children = []; }
  init() { state.groups.push(this); state.root.push(this); return this; }
  addTo(p) { state.root.splice(state.root.indexOf(this), 1); p.children.push(this); return this; }
};
global.Cube = class {
  constructor(o) { Object.assign(this, o); this.uuid = uuid(); }
  init() { state.cubes.push(this); return this; }
  addTo(p) { p.children.push(this); return this; }
  applyTexture() {}
  static get all() { return state.cubes; }
};
global.Texture = class {
  constructor(o) { Object.assign(this, o); this.uuid = uuid(); }
  fromDataURL(url) { this.source = url; return this; }
  add() { Texture.all.push(this); return this; }
  remove() {}
};
Texture.all = [];
// the .bbmodel of the project: groups (bones) and cubes in box UV, the painted texture embedded
global.Codecs = {
  project: {
    compile() {
      const outline = (g) => ({ uuid: g.uuid, isOpen: false, children: g.children.map((k) => (k instanceof Group ? outline(k) : k.uuid)) });
      return JSON.stringify({
        meta: { format_version: '5.0', model_format: 'bedrock', box_uv: true },
        name: Project.name,
        model_identifier: '',
        resolution: { width: Project.texture_width, height: Project.texture_height },
        elements: state.cubes.map((c) => ({ name: c.name, box_uv: true, from: c.from, to: c.to, origin: c.origin, uv_offset: c.uv_offset, inflate: c.inflate, mirror_uv: c.mirror_uv, type: 'cube', uuid: c.uuid })),
        groups: state.groups.map((g) => ({ name: g.name, origin: g.origin, rotation: g.rotation, uuid: g.uuid })),
        outliner: state.root.map(outline),
        textures: Texture.all.slice(-1).map((t) => ({ name: t.name, uuid: t.uuid, width: Project.texture_width, height: Project.texture_height, source: t.source })),
      });
    },
  },
};

const here = __dirname;
const repo = path.resolve(here, '../../..');
(0, eval)(fs.readFileSync(path.join(here, 'rf_lib.js'), 'utf8'));
const before = new Set(Object.keys(global.RF.specs || {}));
(0, eval)(fs.readFileSync(path.join(here, process.argv[2]), 'utf8'));
const names = process.argv.length > 3 ? process.argv.slice(3) : Object.keys(global.RF.specs).filter((n) => !before.has(n));
for (const name of names) {
  const spec = global.RF.specs[name];
  if (!spec) throw new Error('no spec ' + name);
  state.groups = []; state.cubes = []; state.root = []; Texture.all = [];
  global.RF.make(spec);
  global.RF.save(spec, { assets: path.join(repo, 'src/main/resources/assets/supernaturalbloodlines'), sources: path.join(here) });
  console.log(name, state.cubes.length, 'cubes', state.groups.length, 'bones');
}
