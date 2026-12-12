// The magisteel dolls (Mysticism's Greater, Arch, Chaos, Daemon and Devil Doll, the Chaos Metalloid) and the plate armour the undead and ogre captains wear:
// metal_overlay (lamellar plating with panel seams and rivets) and doll_joints (ball joints that stand proud of the plating) are here, doll_veins (the glowing inlay in
// the seams) in rf_specs_dolls_inlay.js and doll_spikes (the chaos dolls' spurs) in rf_specs_dolls_spurs.js. Run through rf_lib.js, or without the app through rf_offline.js.
// Every texture is the family's one grey ramp of four shades (highlight, light, base, shade) lit from the top left; the colour of each line of dolls is the tint a race
// asks for. Integer cube sizes everywhere so a texel is a texel.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const B = (n, o, cubes, kids, r) => ({ n, o, cubes: cubes || [], kids: kids || [], r });
  const C = (f, s, mat, x) => Object.assign({ f, s, mat }, x || {});
  const mirrorX = (v) => [-v[0], v[1], v[2]];
  // a bone and its twin on the other side (x mirrored about the middle): [right, left]
  const pair = (name, o, r, cubes, kids) => {
    const flip = (c) => Object.assign({}, c, { f: [-(c.f[0] + c.s[0]), c.f[1], c.f[2]] });
    const flipBone = (b) => B(b.n.replace(/_r(?=_|$)/, '_l'), mirrorX(b.o), (b.cubes || []).map(flip), (b.kids || []).map(flipBone), b.r ? [b.r[0], -b.r[1], -b.r[2]] : undefined);
    const right = B(name + '_r', o, cubes, kids, r);
    return [right, flipBone(right)];
  };
  const add = (name, tex, tint, mounts, extra) => (RF.specs[name] = Object.assign({ name, kind: 'piece', tex, tint, mounts }, extra || {}));

  // ---- the ramp: highlight, light, base, shade (grey; the tint gives the colour) ----
  const HI = 255, LI = 205, BA = 152, SH = 98;
  const px = (v) => [v, 255, [v, v, v]];
  const GAP = [0, 0, [0, 0, 0]];
  const lit = (v) => [v, 255, [v, v, v]];

  // a plate x0..x1 by y0..y1 (inclusive): the top and left edges catch the light, the bottom and right fall into shade
  function plate(x, y, x0, y0, x1, y1) {
    if (x < x0 || x > x1 || y < y0 || y > y1) return null;
    const w = x1 - x0 + 1, h = y1 - y0 + 1, dx = x - x0, dy = y - y0;
    if (h === 1) return BA;
    if (dy === 0) return dx === w - 1 && w > 1 ? LI : HI;
    if (dx === 0 && w > 1) return dy === h - 1 ? BA : HI;
    if (dy === h - 1) return SH;
    if (dx === w - 1 && w > 1) return SH;
    if (h >= 4 && dy === h - 2) return BA;
    if (w >= 4 && dx === w - 2) return BA;
    return LI;
  }
  // a rivet: a lit head and its shadow under it
  const rivets = (x, y, list) => {
    for (const [rx, ry] of list) { if (x === rx && y === ry) return HI; if (x === rx && y === ry + 1) return SH; }
    return null;
  };
  // three-row lames below the chest: lit edge, body, shaded lower edge
  const lame = (y, y0) => [HI, LI, SH][(y - y0) % 3];

  // a skin over the torso, both arms and both legs at the same cube sizes and uvs as the player's own (the overlays); glow pieces are drawn full bright
  const overlay = (name, tint, inf, matTorso, matLimb, extra) => add(name, [64, 32], tint, {
    body: [B('body_' + name, [0, 24, 0], [C([-4, 12, -2], [8, 12, 4], matTorso, { inf, uv: [16, 16] })])],
    right_arm: [B('arm_r_' + name, [-5, 22, 0], [C([-8, 12, -2], [4, 12, 4], matLimb, { inf, uv: [40, 16] })])],
    left_arm: [B('arm_l_' + name, [5, 22, 0], [C([4, 12, -2], [4, 12, 4], matLimb, { inf, uv: [40, 16] })])],
    right_leg: [B('leg_r_' + name, [-1.9, 12, 0], [C([-3.9, 0, -2], [4, 12, 4], matLimb, { inf, uv: [0, 16] })])],
    left_leg: [B('leg_l_' + name, [1.9, 12, 0], [C([-0.1, 0, -2], [4, 12, 4], matLimb, { inf, uv: [0, 16] })])],
  }, extra);
  RF.dollKit = { B, C, pair, add, HI, LI, BA, SH, px, GAP, lit, plate, overlay };

  const M = RF.materials;
  // ---- the plating over the torso (8 wide, 12 tall on the front and back, 4 wide on the sides, 8 by 4 on top and bottom) ----
  M.doll_torso = (x, y, w, h, r, face) => {
    if (face === 'top') return px(plate(x, y, 0, 0, w - 1, h - 1));
    if (face === 'bottom') return px(Math.min(plate(x, y, 0, 0, w - 1, h - 1), BA));
    let v;
    if (face === 'front') {
      v = x <= 2 ? plate(x, y, 0, 0, 2, 5) : x >= 5 ? plate(x, y, 5, 0, 7, 5) : null;
      if (y <= 5 && (x === 3 || x === 4)) v = x === 3 ? SH : BA;                  // the breastbone seam
      if (y >= 6) v = lame(y, 6);
      if (y >= 6 && y <= 8 && x === 3) v = SH;                                    // it runs on between the lames
      const rv = rivets(x, y, [[1, 1], [6, 1]]);
      if (rv !== null && y <= 5) v = rv;
      return px(v);
    }
    if (face === 'back') {
      v = x <= 2 ? plate(x, y, 0, 0, 2, 5) : x >= 5 ? plate(x, y, 5, 0, 7, 5) : (y % 2 === 1 ? SH : x === 3 ? HI : LI);   // two shoulder blades, a notched spine between them
      if (y >= 6) v = x === 3 || x === 4 ? (y % 2 === 1 ? SH : x === 3 ? HI : LI) : lame(y, 6);
      const rv = rivets(x, y, [[1, 1], [6, 1]]);
      if (rv !== null && y <= 5) v = rv;
      return px(v);
    }
    // the sides: one plate down the chest, then the same lames
    v = y <= 5 ? plate(x, y, 0, 0, w - 1, 5) : lame(y, 6);
    const rv = rivets(x, y, [[1, 1]]);
    if (rv !== null && y <= 5) v = rv;
    return px(v);
  };

  // ---- the plating over an arm or a leg (4 wide, 12 tall): upper plate, the hinge row, lower plate, the cuff row ----
  M.doll_limb = (x, y, w, h, r, face) => {
    if (face === 'top') return px(plate(x, y, 0, 0, w - 1, h - 1));
    if (face === 'bottom') return px(Math.min(plate(x, y, 0, 0, w - 1, h - 1), BA));
    let v;
    if (y <= 5) v = plate(x, y, 0, 0, w - 1, 5);
    else if (y === 6) v = x % 2 === 0 ? BA : SH;
    else if (y <= 10) v = plate(x, y, 0, 7, w - 1, 10);
    else v = x % 2 === 0 ? BA : SH;
    const rv = rivets(x, y, face === 'front' || face === 'back' ? [[1, 1], [1, 8]] : [[2, 2]]);
    if (rv !== null && (y <= 5 || (y >= 7 && y <= 10))) v = rv;
    if ((face === 'front' || face === 'back') && y >= 8 && y <= 9 && x === 2) v = HI;   // the ridge down a vambrace or a greave
    return px(v);
  };
  overlay('metal_overlay', '#a4b2c6', 0.45, 'doll_torso', 'doll_limb');

  // ---- the ball joints: collars that stand proud of the plating, with a bolt on the outer side ----
  M.doll_ring = (x, y, w, h, r, face) => {
    if (face === 'top') return px(plate(x, y, 0, 0, w - 1, h - 1));
    if (face === 'bottom') return px(SH);
    const knuckle = x % 3 === 2;
    if (y === 0) return px(knuckle ? LI : HI);
    return px(knuckle ? SH : y === h - 1 ? SH : BA);
  };
  M.doll_bolt = (x, y, w, h, r, face) => (w >= 2 && h >= 2 ? px([[HI, LI], [BA, SH]][Math.min(y, 1)][Math.min(x, 1)]) : px(BA));
  M.doll_cap = (x, y, w, h, r, face) => {
    const v = plate(x, y, 0, 0, w - 1, h - 1);
    if (face === 'top' && x === Math.floor(w / 2) && y === Math.floor(h / 2)) return px(HI);
    return px(face === 'bottom' ? SH : v);
  };
  M.doll_knee = (x, y, w, h, r, face) => {
    const v = plate(x, y, 0, 0, w - 1, h - 1);
    return px(face === 'front' && x === 1 && y === 1 ? HI : v);
  };
  M.doll_belt = (x, y, w, h, r, face) => {
    if (face === 'top') return px(plate(x, y, 0, 0, w - 1, h - 1));
    if (face === 'bottom') return px(SH);
    if (y === 0) return px(HI);
    if (y === h - 1) return px(SH);
    return px((x % 4 === 1 && face === 'front') ? HI : LI);                              // a row of rivets along the belt
  };
  // the cubes of one arm and one leg, written for the right side (pair() makes the left)
  const armJoints = [C([-9, 23.1, -3], [6, 2, 6], 'doll_ring'), C([-8, 25.1, -2], [4, 1, 4], 'doll_cap'),   // the shoulder cap
    C([-9, 17, -3], [6, 2, 6], 'doll_ring'), C([-10, 17, -1], [1, 2, 2], 'doll_bolt'),                       // the elbow and its bolt on the outer side
    C([-9, 11.6, -3], [6, 2, 6], 'doll_ring')];                                                              // the wrist cuff
  const legJoints = [C([-4.9, 5.2, -3], [5, 2, 6], 'doll_ring'), C([-3.4, 4.7, -3.6], [3, 3, 1], 'doll_knee'), C([-5.9, 5.2, -1], [1, 2, 2], 'doll_bolt'),   // the knee, kneecap and bolt
    C([-4.9, 0.3, -3], [5, 2, 6], 'doll_ring')];                                                                                                          // the ankle cuff
  const [armR, armL] = pair('joint_arm', [-5, 22, 0], [0, 0, 0], armJoints);
  const [legR, legL] = pair('joint_leg', [-1.9, 12, 0], [0, 0, 0], legJoints);
  add('doll_joints', [64, 64], '#7c8aa0', {
    head: [
      ...pair('jaw_bolt', [-4, 26.6, 0], [0, 0, 0], [C([-5, 25.6, -1], [1, 2, 2], 'doll_bolt')]),
      // the hinge seams of a ventriloquist's dummy, either side of the mouth
      ...pair('jaw_seam', [-2.5, 25, -4], [0, 0, 0], [C([-3, 24, -4.5], [1, 2, 1], 'doll_ring')]),
    ],
    body: [
      B('belt', [0, 24, 0], [C([-5, 11.4, -3], [10, 2, 6], 'doll_belt'), C([-1.5, 11.4, -3.6], [3, 2, 1], 'doll_cap')]),
      B('spine', [0, 24, 0], [C([-1, 20.6, 1.9], [2, 2, 1], 'doll_bolt'), C([-1, 17, 1.9], [2, 2, 1], 'doll_bolt'), C([-1, 13.4, 1.9], [2, 2, 1], 'doll_bolt')]),
    ],
    right_arm: [armR], left_arm: [armL], right_leg: [legR], left_leg: [legL],
  });
})();
