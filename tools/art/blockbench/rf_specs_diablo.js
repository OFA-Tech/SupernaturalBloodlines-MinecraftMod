// Owner references in docs/art/canon/diablo-testarossa.md. Export the wings through part_ramps.py.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const cube = (x, y, z, w, h, d, mat) => ({f: [x, y, z], s: [w, h, d], mat});
  const pixel = c => [0, 255, [c >> 16, c >> 8 & 255, c & 255]];
  const ink = [0x524e61, 0x393644, 0x272634, 0x181822];
  const bone = [0x373345, 0x24212e, 0x171520, 0x0d0c14];
  const aura = [0xe0acff, 0xbc72ff, 0x8438da, 0x49217c];
  const slope = (x, y, w, h, r, face) => face === 'top' ? 0 : face === 'bottom' ? 3 : x + y < (w + h) / 2 ? 1 : 2;
  RF.materials.daemon_spar = (...p) => pixel(bone[slope(...p)]);
  RF.materials.daemon_edge = (...p) => pixel(aura[slope(...p)]);
  // A torn lower hem, with light coming through both faces of every rip.
  function wing(name, turn, glow, raised) {
    const width = 25, height = 36;
    const wrist = raised ? [8, 0] : [10, 3];
    const top = [[0, 15], wrist, [19, raised ? 4 : 7], [24, raised ? 11 : 15]];
    // finger tips only a little below the scallops between them, so the hem reads as a bat wing's and not as hanging strands
    const hem = [[0, 24], [3, 28], [5, 31], [8, 28], [10, 27], [12, 30], [14, 27], [16, 25], [19, 27], [20, 24], [22, 20], [24, top[3][1]]];
    const at = (points, x) => {
      const i = points.findIndex(p => p[0] > x);
      if (i < 0) return points.at(-1)[1];
      const [a, b] = points[i - 1], [c, d] = points[i];
      return Math.round(b + (d - b) * (x - a) / (c - a));
    };
    const torn = (x, y) => x < 0 || x >= width || y < at(top, x) || y > at(hem, x) - (x % 3 === 1 ? 1 : 0)
      || (x === 4 && y >= 17 && y <= 20) || (x === 5 && y >= 16 && y <= 18)
      || (x === 8 && y >= 24) || (x === 14 && y >= 15 && y <= 17)
      || (x === 15 && y >= 13 && y <= 16) || (x === 18 && y === 20) || (x === 20 && y === 13);
    const side = s => {
      const id = name + (s > 0 ? '_l' : '_r');
      RF.materials[id] = (u, y, w, h, r, face) => {
        const x = (face === 'back') !== (s < 0) ? width - u - 1 : u;
        if ((face !== 'front' && face !== 'back') || torn(x, y)) return [0, 0];
        const edge = torn(x - 1, y) || torn(x + 1, y) || torn(x, y - 1) || torn(x, y + 1);
        if (edge) return pixel(glow ? aura[y % 3 ? 1 : 0] : ink[3]);
        const fold = Math.floor((x - wrist[0]) * 32 / (y - wrist[1] + 2));
        const shade = (y < 12 ? 1 : 2) + (fold % 5 === 0 ? -1 : r() < .12 ? 1 : 0);
        return pixel(ink[shade]);
      };
      const cells = [cube(s > 0 ? 2 : -2 - width, 2, 3, width, height, 1, id)];
      const pos = u => s > 0 ? 2 + u : -3 - u;
      for (let x = 0; x < width; x++) {
        cells.push(cube(pos(x), 36 - at(top, x), 2.5, 1, 2, 2, glow ? 'daemon_edge' : 'daemon_spar'));
      }
      for (const [tx, ty] of [hem[2], hem[5], hem[8], hem[11]]) {
        for (let y = wrist[1] + 1; y <= ty; y++) {
          const x = Math.round(wrist[0] + (tx - wrist[0]) * (y - wrist[1]) / (ty - wrist[1]));
          cells.push(cube(pos(x), 37 - y, 2.8, 1, 1, 1.4, 'daemon_spar'));
        }
      }
      return {n: id, o: [s * 2, 21, 3], r: [0, s * turn, 0], cubes: cells};
    };
    RF.specs[name] = {name, kind: 'piece', tex: [256, 128], glow, mounts: {body: [side(-1), side(1)]}};
  }
  wing('diablo_wings', 23, false, false);
  wing('diablo_wings_violet', 23, true, false);
  wing('diablo_wings_swept', 53, false, true);

  const grey = [0xf7f7f7, 0xc9c9c9, 0x959595, 0x626262];
  RF.materials.daemon_steel = (...p) => pixel(grey[slope(...p)]);
  RF.materials.daemon_joint = (...p) => pixel(grey[Math.min(3, 2 + slope(...p))]);
  for (const metal of [false, true]) {
    const name = metal ? 'diablo_gauntlet' : 'diablo_claws';
    const cells = [];
    if (metal) {
      cells.push(cube(-8.2, 12, -2.2, 4.4, 5, 4.4, 'daemon_joint'));
      for (let i = 0; i < 3; i++) {
        cells.push(cube(-8.45, 12 + 1.85 * i, -2.45, 4.9, 1.5, 4.9, 'daemon_steel'));
      }
      cells.push(cube(-8.55, 14, -1.5, 1, 4, 3, 'daemon_steel'));
    }
    for (let i = 0; i < 4; i++) {
      const x = -8 + i * 1.08, tip = (i === 0 || i === 3 ? 6 : 5) - (metal ? 1 : 0);
      cells.push(cube(x, 10, -2.3, .85, 2, 1, 'daemon_joint'),
        cube(x, tip + 1, -2.6, metal ? .9 : .55, 10 - tip, 1, 'daemon_steel'),
        cube(x, tip, -3.1, .45, 2, .8, 'daemon_steel'));
    }
    RF.specs[name] = {name, kind: 'piece', tex: [128, 64], tint: metal ? '#d6e3ff' : '#503269',
      mounts: {right_arm: [{n: name, o: [-5, 22, 0], cubes: cells}]}};
  }
})();
