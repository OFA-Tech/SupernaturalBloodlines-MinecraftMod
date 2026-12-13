// Load after rf_lib.js and before rf_specs_insects_<line>.js. H/L/B/S = gloss, light, base, shade.
// Lowercase is translucent membrane, dot is air. All colour comes from the piece or race tint.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const M = RF.materials;
  const B = (n, o, cubes, kids = [], r) => ({ n, o, cubes, kids, r });
  const C = (f, s, mat, extra) => ({ f, s, mat, ...extra });
  const add = (name, tex, tint, mounts, glow = false) => (RF.specs[name] = { name, kind: 'piece', tex, tint, mounts, glow });
  const gap = [0, 0, [0, 0, 0]];
  function cell(ch) {
    if (ch === '.') return gap;
    const v = { H: 255, L: 205, B: 152, S: 98 }[ch.toUpperCase()];
    if (!v) throw new Error('bad chitin shade ' + ch);
    return [v, ch === ch.toUpperCase() ? 255 : 155, [v, v, v]];
  }
  function plate(x, y, w, h, r, face) {
    if (face === 'bottom') return cell('S');
    if (y === 0 || (x === 0 && w > 1)) return cell('H');
    if (y === h - 1 || (x === w - 1 && w > 1)) return cell('S');
    return cell(y === h - 2 || x === w - 2 ? 'B' : 'L');
  }
  M.ins_plate = plate;
  M.ins_rod = (x, y, w, h, r, face) => cell(face === 'top' ? 'H' : face === 'bottom' || y === h - 1 ? 'S'
    : face === 'back' ? 'B' : y % 2 === 0 && face !== 'left' ? 'H' : 'L');
  // Banded shell (every other segment dark) and the sting's tip.
  M.ins_dark = (x, y, w, h, r, face) => cell(face === 'top' ? 'B' : y % 2 ? 'S' : 'B');
  M.ins_tip = () => cell('S');
  // Cubes without a uv get one in the rows from y0 down, clear of an overlay's fixed uvs. Returns the texture height the pieces need.
  function shelf(mounts, W, y0) {
    let x = 0, y = y0, rowH = 0;
    const each = (bones) => {
      for (const b of bones) {
        for (const c of b.cubes) {
          if (c.uv) continue;
          const d = Math.ceil(c.s[2]), w = 2 * d + 2 * Math.ceil(c.s[0]), h = d + Math.ceil(c.s[1]);
          if (x + w > W) { x = 0; y += rowH; rowH = 0; }
          c.uv = [x, y];
          x += w;
          rowH = Math.max(rowH, h);
        }
        each(b.kids);
      }
    };
    Object.values(mounts).forEach(each);
    return y + rowH;
  }
  function mirror(b) {
    return B(b.n.replace('_r', '_l'), [-b.o[0], b.o[1], b.o[2]],
      b.cubes.map(c => ({ ...c, f: [-c.f[0] - c.s[0], c.f[1], c.f[2]], mat: c.mat.replace(/_right$/, '_left') })),
      b.kids.map(mirror), b.r && [b.r[0], -b.r[1], -b.r[2]]);
  }
  const both = b => [b, mirror(b)];
  // Each segment starts at the previous tip. Angles are relative to the preceding joint.
  function antennae(line, tint, segments, tip = []) {
    const joint = (i, y) => {
      const [length, pitch, spread] = segments[i];
      const last = i === segments.length - 1;
      const cubes = [C([-2.5, y, -3.5], [1, length, 1], 'ins_rod')];
      if (last) for (const [x, dy, z, w, h, d] of tip) cubes.push(C([x - 2, y + length + dy, z - 3], [w, h, d], 'ins_plate'));
      return B('antenna_r' + i, [-2, y, -3], cubes, last ? [] : [joint(i + 1, y + length)], [pitch, 0, -spread]);
    };
    add('antennae_' + line, [32, 32], tint, { head: both(joint(0, 31)) });
  }
  // Same five mounts as the skin overlay. Torso and limb pattern rows run from shoulder to waist.
  // opts.inf is the shell's inflation (a beetle's is heavier); opts.extra is more bones per mount, in the rows below the shell's uvs.
  function overlay(name, tint, chest, limb, glow = false, opts = {}) {
    const inf = opts.inf || (glow ? 0.41 : 0.32);
    for (const [suffix, rows, width] of [['_chest', chest, 8], ['_limb', limb, 4]]) {
      if (rows.length !== 12 || rows.some(row => row.length !== width)) throw new Error(name + suffix);
      M[name + suffix] = (x, y, w, h, r, face) => {
        if (face === 'top' || face === 'bottom') return glow ? gap : plate(x, y, w, h, r, face);
        return cell(rows[y][x]);
      };
    }
    const part = (n, o, f, w, u) => [B(n, o, [C(f, [w, 12, 4], name + (w === 8 ? '_chest' : '_limb'), { inf, uv: [u, 16] })])];
    const mounts = {
      body: part('thorax', [0, 24, 0], [-4, 12, -2], 8, 16),
      right_arm: part('arm_r', [-5, 22, 0], [-8, 12, -2], 4, 40),
      left_arm: part('arm_l', [5, 22, 0], [4, 12, -2], 4, 40),
      right_leg: part('leg_r', [-1.9, 12, 0], [-3.9, 0, -2], 4, 0),
      left_leg: part('leg_l', [1.9, 12, 0], [-0.1, 0, -2], 4, 0),
    };
    for (const [mount, bones] of Object.entries(opts.extra || {})) mounts[mount] = (mounts[mount] || []).concat(bones);
    return add(name, [64, opts.extra ? shelf(mounts, 64, 32) : 32], tint, mounts, glow);
  }
  // Wing drawings start at the root. Only the broad faces carry ink, so no rectangular frame.
  function wings(line, tint, lobes) {
    const bones = lobes.flatMap(([rise, sweep, height, depth, rows], i) => {
      const id = 'wing_' + line + i;
      const w = Math.max(...rows.map(row => row.length));
      for (const side of ['right', 'left']) {
        M[id + '_' + side] = (x, y, width, h, r, face) => {
          if (face !== 'front' && face !== 'back') return gap;
          const u = (face === 'back') !== (side === 'right') ? w - 1 - x : x;
          return cell(rows[y][u] || '.');
        };
      }
      return both(B('wing_' + i + '_r', [-1.5, height, depth], [
        C([-1.5 - w, height + 1 - rows.length, depth - 0.5], [w, rows.length, 1], id + '_right'),
        C([-3.5, height - 1, depth - 1], [2, 2, 2], 'ins_plate'),
      ], [], [0, -sweep, rise]));
    });
    add('wings_' + line, [128, 32], tint, { body: bones });
  }
  RF.insectKit = { B, C, add, both, antennae, overlay, wings, cell, plate, shelf };

  // The common hatchling and the three increasingly elaborate seam inlays.
  overlay('chitin_nymph', '#be915c',
    ['HHHBSHHL','HLLBSLLB','BLLBSLBB','SBBSSBBS','HHHBSHHL','HLLBSLLB','BLLBSLBB','SBBSSBBS','HHHBSHHL','HLLBSLLB','BLLBSLBB','SBBSSBBS'],
    ['HHHL','HLLB','BLBS','SBBS','HHHL','HLLB','BLBS','SBBS','HHHL','HLLB','BLBS','SBBS']);
  overlay('insect_bands', '#ffe58a',
    ['........','H......H','.L....L.','..B..B..','...SS...','........','........','........','........','........','........','........'],
    ['....','....','....','....','....','LLLL','BSSB','....','....','....','....','....'], true);
  overlay('insect_marks', '#aaffef',
    ['........','...SS...','...HH...','..LBBL..','.L.HH.L.','B..LL..B','...BB...','...HH...','..L..L..','.B....B.','S......S','........'],
    ['....','.B..','.H..','....','....','LLLL','BSSB','....','....','.H..','.B..','....'], true);
  // The divine inlay also stands off the body: a crown of points on the head and a spiked pauldron over each shoulder.
  const P = (f, s, mat = 'ins_plate') => C(f, s, mat);
  const pauldron = B('pauldron_r', [-5, 22, 0], [
    P([-9.5, 22.5, -3], [5.5, 2, 6]), P([-9, 24.5, -2.5], [4.5, 1, 5]),
    P([-9.5, 25.5, -1.5], [1.5, 3, 3]), P([-7, 25.5, -0.5], [1, 2, 1]),
  ]);
  const crown = B('crown', [0, 32, 0], [
    P([-4.5, 32, -4.5], [9, 1, 1]), P([-4.5, 32, 3.5], [9, 1, 1]), P([-4.5, 32, -3.5], [1, 1, 7]), P([3.5, 32, -3.5], [1, 1, 7]),
    P([-0.5, 33, -4.5], [1, 4, 1]), P([-2.5, 33, -4.5], [1, 2.5, 1]), P([1.5, 33, -4.5], [1, 2.5, 1]), P([-4.5, 33, -4.5], [1, 1.5, 1]), P([3.5, 33, -4.5], [1, 1.5, 1]),
    P([-0.5, 33, 3.5], [1, 2.5, 1]), P([-3.5, 33, 3.5], [1, 1.5, 1]), P([2.5, 33, 3.5], [1, 1.5, 1]),
    P([-4.5, 33, -0.5], [1, 2, 1]), P([3.5, 33, -0.5], [1, 2, 1]),
  ]);
  overlay('insect_regalia', '#fff5b2',
    ['B......B','HL.SS.LH','.HLBBLH.','..LHHL..','.L.HH.L.','B..LL..B','...BB...','B..HH..B','.LL..LL.','..LHHL..','.B.LL.B.','S..BB..S'],
    ['.SS.','.LL.','LHHL','.BB.','....','HHHH','BSSB','....','.LL.','LHHL','.BB.','.SS.'], true,
    { extra: { head: [crown], right_arm: [pauldron], left_arm: [mirror(pauldron)] } });
})();
