// The pieces: what a race wears on the player. Coordinates are Blockbench's (y up, front at -z, the player's right at -x, head box 24..32, body box 12..24).
// Every texture is light and neutral; `tint` is the colour the game multiplies it by unless a race asks for another. Run through rf_lib.js.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const B = (n, o, cubes, kids, r) => ({ n, o, cubes: cubes || [], kids: kids || [], r });
  const C = (f, s, mat, x) => Object.assign({ f, s, mat }, x || {});
  const mirrorX = (v) => [-v[0], v[1], v[2]];
  // a cube and its twin on the other side (x mirrored about the middle)
  const pair = (name, o, r, cubes, kids) => {
    const flip = (c) => Object.assign({}, c, { f: [-(c.f[0] + c.s[0]), c.f[1], c.f[2]] });
    const flipBone = (b) => B(b.n.replace(/_r(?=_|$)/, '_l'), mirrorX(b.o), (b.cubes || []).map(flip), (b.kids || []).map(flipBone), b.r ? [b.r[0], -b.r[1], -b.r[2]] : undefined);
    const right = B(name + '_r', o, cubes, kids, r);
    return [right, flipBone(right)];
  };
  const add = (name, tex, tint, mounts, extra) => (RF.specs[name] = Object.assign({ name, kind: 'piece', tex, tint, mounts }, extra || {}));
  const overlay = (name, mat, tint, inf, faces, tex) => {
    const arm = (side) => C([side < 0 ? -8 : 4, 12, -2], [4, 12, 4], mat, { inf, uv: [40, 16], faces: faces && faces.arm });
    return add(name, tex || [64, 32], tint, {
      body: [B('body_' + name, [0, 24, 0], [C([-4, 12, -2], [8, 12, 4], mat, { inf, uv: [16, 16], faces: faces && faces.body })])],
      right_arm: [B('arm_r_' + name, [-5, 22, 0], [arm(-1)])],
      left_arm: [B('arm_l_' + name, [5, 22, 0], [arm(1)])],
      right_leg: [B('leg_r_' + name, [-1.9, 12, 0], [C([-3.9, 0, -2], [4, 12, 4], mat, { inf, uv: [0, 16], faces: faces && faces.leg })])],
      left_leg: [B('leg_l_' + name, [1.9, 12, 0], [C([-0.1, 0, -2], [4, 12, 4], mat, { inf, uv: [0, 16], faces: faces && faces.leg })])],
    });
  };

  // ---- head ----
  add('horns_small', [32, 32], '#d8d0c0', { head: pair('horn', [-3, 32, 0], [0, 0, 12], [C([-4, 32, -1.5], [2, 2.5, 3], 'horn')], [B('horn_tip_r', [-3.5, 34.5, 0], [C([-4, 34.5, -1], [1.5, 2.5, 2], 'horn')], [], [0, 0, 10])]) });
  add('horns_large', [64, 32], '#cfc4b0', {
    head: pair('horn', [-3.5, 32, 0], [0, 0, 18], [C([-5, 32, -2], [3, 3, 4], 'horn')], [
      B('horn_mid_r', [-4, 35, 0], [C([-5, 35, -1.5], [2.4, 3.5, 3], 'horn')], [B('horn_tip_r', [-4.4, 38.5, 0], [C([-5, 38.5, -1], [1.6, 3.5, 2], 'horn')], [], [-14, 0, 14])], [0, 0, 12])]),
  });
  add('horns_curved', [64, 32], '#6a3a3a', {
    head: pair('horn', [-3, 32, 0], [-18, 0, 14], [C([-4.2, 32, -1.5], [2.4, 3, 3], 'horn')], [
      B('horn_mid_r', [-3.2, 35, 0.8], [C([-4.2, 35, -0.7], [2, 3, 2.4], 'horn')], [B('horn_tip_r', [-3.4, 37.8, 2.4], [C([-4, 37.8, 1.2], [1.4, 2.8, 1.8], 'horn')], [], [-40, 0, 6])], [-34, 0, 10])]),
  });
  add('horn_single', [32, 32], '#d8c8a8', { head: [B('horn', [0, 31.5, -3], [C([-1.4, 31.5, -4], [2.8, 2.4, 2.8], 'horn')], [B('horn_tip', [0, 33.8, -3], [C([-0.9, 33.8, -3.6], [1.8, 2.8, 1.8], 'horn')], [], [-14, 0, 0])], [-6, 0, 0])] });
  add('crown', [64, 32], '#e8c458', {
    head: [B('crown', [0, 32, 0], [
      C([-4.4, 31.6, -4.4], [8.8, 1.6, 1], 'metal'), C([-4.4, 31.6, 3.4], [8.8, 1.6, 1], 'metal'), C([-4.4, 31.6, -3.4], [1, 1.6, 6.8], 'metal'), C([3.4, 31.6, -3.4], [1, 1.6, 6.8], 'metal'),
      C([-0.7, 33.2, -4.4], [1.4, 1.8, 1], 'metal'), C([-3.9, 33.2, -4.4], [1.1, 1.4, 1], 'metal'), C([2.8, 33.2, -4.4], [1.1, 1.4, 1], 'metal'),
      C([-0.7, 33.2, 3.4], [1.4, 1.8, 1], 'metal'), C([-3.9, 33.2, 3.4], [1.1, 1.4, 1], 'metal'), C([2.8, 33.2, 3.4], [1.1, 1.4, 1], 'metal')])],
  });
  add('halo', [32, 32], '#ffe890', {
    head: [B('halo', [0, 36, 0], [C([-4.5, 36, -5.5], [9, 0.6, 1.1], 'glow'), C([-4.5, 36, 4.4], [9, 0.6, 1.1], 'glow'), C([-5.5, 36, -4.5], [1.1, 0.6, 9], 'glow'), C([4.4, 36, -4.5], [1.1, 0.6, 9], 'glow'),
      C([-5.2, 36, -5.2], [1.6, 0.6, 1.6], 'glow'), C([3.6, 36, -5.2], [1.6, 0.6, 1.6], 'glow'), C([-5.2, 36, 3.6], [1.6, 0.6, 1.6], 'glow'), C([3.6, 36, 3.6], [1.6, 0.6, 1.6], 'glow')])],
  }, { glow: true });
  add('eye_stalk', [32, 32], '#e8d8f0', { head: [B('stalk', [0, 32, 0], [C([-0.6, 32, -0.6], [1.2, 4, 1.2], 'skin')], [B('stalk_eye', [0, 36, 0], [C([-1.6, 36, -1.6], [3.2, 3.2, 3.2], 'skin', { faces: { front: 'eye' } })], [], [-8, 0, 0])], [0, 0, 4])] });
  add('extra_eyes', [32, 32], '#ffe060', { head: [B('eyes', [0, 28, -4], [C([-3.2, 29.6, -4.5], [1.6, 1.4, 0.6], 'eye'), C([-0.8, 30.4, -4.5], [1.6, 1.4, 0.6], 'eye'), C([1.6, 29.6, -4.5], [1.6, 1.4, 0.6], 'eye'),
    C([-3.4, 31.2, -4.5], [1, 1, 0.6], 'eye'), C([2.4, 31.2, -4.5], [1, 1, 0.6], 'eye')])] }, { glow: true });
  // wolf_eyes is not a model: it is a mask over the player's own head, made by tools/art/wolf_eyes_face.py
  add('tusks', [32, 32], '#f0e8d0', { head: pair('tusk', [-2.6, 25, -4], [0, 0, 0], [C([-3.2, 24.6, -4.6], [1.2, 2, 1.2], 'horn')], [B('tusk_tip_r', [-2.6, 26.6, -4.2], [C([-3.1, 26.6, -4.5], [0.9, 1.6, 0.9], 'horn')], [], [-12, 0, -8])]) });
  add('mandibles', [32, 32], '#5a4a3a', { head: pair('mandible', [-2, 25.5, -4], [0, -18, 0], [C([-2.8, 25.2, -6.4], [1.2, 1.2, 2.6], 'chitin')], [B('mandible_tip_r', [-2.2, 25.8, -6.4], [C([-2.2, 25.2, -8.2], [0.9, 1, 2], 'chitin')], [], [0, 28, 0])]) });
  add('antennae', [32, 32], '#3a2a2a', { head: pair('antenna', [-1.5, 32, -2.5], [-30, 0, 12], [C([-2, 32, -3], [0.7, 3.5, 0.7], 'solid')], [B('antenna_tip_r', [-1.9, 35.4, -3.6], [C([-2.2, 35.4, -3.8], [0.7, 3, 0.7], 'solid'), C([-2.4, 38, -4], [1.1, 1.1, 1.1], 'glow')], [], [-26, 0, 6])]) });
  add('beast_ears', [32, 32], '#8a7a6a', { head: pair('ear', [-3, 32, 0], [0, 0, 8], [C([-4.2, 31.8, -1.2], [2.6, 2.4, 1.6], 'fur')], [B('ear_tip_r', [-3.4, 34, 0], [C([-4, 34, -0.9], [1.6, 1.6, 1.1], 'fur')], [], [0, 0, 6])]) });
  add('fox_ears', [32, 32], '#f0e0c8', { head: pair('ear', [-2.6, 32, 0], [0, 0, 8], [C([-3.9, 31.8, -1.2], [2.4, 3, 1.4], 'fur')], [B('ear_tip_r', [-3.2, 34.8, 0], [C([-3.6, 34.8, -0.9], [1.6, 2.6, 1], 'fur')], [], [0, 0, 4])]) });
  add('ears_pointed', [32, 32], '#f2d6b8', { head: pair('ear', [-4, 28, 0], [0, 0, -18], [C([-4.8, 27.2, -1], [1, 1.8, 2], 'skin')], [B('ear_tip_r', [-4.6, 28.6, 0], [C([-6.8, 28.2, -0.7], [2.4, 0.9, 1.4], 'skin')], [], [0, 0, -14])]) });
  add('gill_fins', [32, 32], '#50a8c8', { head: pair('fin', [-4, 27, 0], [0, 0, -25], [C([-4.7, 26.2, -1.8], [0.6, 2.8, 3.6], 'membrane')], [B('fin_b_r', [-4.4, 27, 0], [C([-5.2, 25.4, -1.2], [0.5, 2.4, 2.6], 'membrane')], [], [0, 0, -18])]) });
  add('skull_mask', [64, 32], '#e8e0d0', { head: [B('skull', [0, 28, -4], [C([-4.3, 23.8, -4.5], [8.6, 8.4, 0.7], 'bone', { faces: { front: 'skull' } }), C([-4.3, 31.8, -4.3], [8.6, 0.7, 8.6], 'bone'), C([-4.3, 23.8, -4.3], [0.7, 8, 8.6], 'bone'), C([3.6, 23.8, -4.3], [0.7, 8, 8.6], 'bone')])] });
  add('void_head', [32, 32], '#14141c', { head: [B('void', [0, 28, 0], [C([-4, 24, -4], [8, 8, 8], 'void', { inf: 0.7 })])] });
  const tentacle = (i) => {
    const x = (i - 2) * 1.6;
    return B('tentacle_' + i, [x, 24, -4.2], [C([x - 0.6, 20.5, -4.8], [1.2, 3.5, 1.2], 'tentacle')], [B('tentacle_tip_' + i, [x, 20.6, -4.2], [C([x - 0.45, 17.8, -4.7], [0.9, 2.8, 0.9], 'tentacle')], [], [-14 - i * 3, 0, (i - 2) * 6])], [-8, 0, (i - 2) * 4]);
  };
  add('tentacles_face', [32, 32], '#4a7a6a', { head: [B('beard', [0, 24, -4], [], [0, 1, 2, 3, 4].map(tentacle))] });
  add('leaf_crown', [32, 32], '#5a9a48', { head: [B('leaves', [0, 32, 0], [], [0, 1, 2, 3, 4, 5].map((i) => { const a = (i / 6) * 360; const x = Math.sin((a * Math.PI) / 180) * 4, z = -Math.cos((a * Math.PI) / 180) * 4; return B('leaf_' + i, [x, 32, z], [C([-1.4 + x, 32, z - 0.2], [2.8, 0.4, 3.2], 'leaf')], [], [-24, -a, 0]); }))] });

  // ---- back and tail ----
  // a wing as a fan of feathers hanging from the shoulder blade and swung outwards, two layers deep
  const featherWing = (s) => {
    const lens = [7, 9.5, 12, 14.5, 16, 15, 13, 10];
    const bones = [];
    lens.forEach((len, i) => {
      const ang = 8 + i * 11;
      for (const layer of [0, 1]) {
        const L = len - layer * 2.5, z = 2.4 + layer * 0.7;
        bones.push(B('feather_' + (s < 0 ? 'r' : 'l') + i + '_' + layer, [2.2 * s, 22, z], [C([2.2 * s - 1.1, 22 - L, z], [2.2, L, 0.5], 'feather')], [], [0, 0, s * (ang + layer * 5)]));
      }
    });
    return B(s < 0 ? 'wing_r' : 'wing_l', [2.2 * s, 22, 2.4], [], bones);
  };
  add('wings_feathered', [128, 64], '#f4f4f4', { body: [featherWing(-1), featherWing(1)] });  const leatherWing = (s) => B(s < 0 ? 'wing_r' : 'wing_l', [2 * s, 22, 2.5], [C([s < 0 ? -8 : 2, 21.2, 2.5], [6, 1.2, 1.2], 'bone')], [
    B(s < 0 ? 'wing_arm_r' : 'wing_arm_l', [8 * s, 21.8, 3], [C([s < 0 ? -15 : 8, 21.4, 2.6], [7, 1, 1], 'bone'), C([s < 0 ? -9 : 3, 12, 2.9], [6, 9, 0.3], 'membrane'), C([s < 0 ? -15 : 9, 13.5, 2.9], [6, 8, 0.3], 'membrane'),
      C([s < 0 ? -4 : 4, 12, 2.7], [0.8, 9.4, 0.8], 'bone'), C([s < 0 ? -10 : 10, 13, 2.7], [0.8, 8.6, 0.8], 'bone'), C([s < 0 ? -15.4 : 14.6, 14, 2.7], [0.8, 7.6, 0.8], 'bone')], [], [0, -s * 22, s * -6])], [0, -s * 16, s * -10]);
  add('wings_leather', [64, 64], '#6a5048', { body: [leatherWing(-1), leatherWing(1)] });
  const insectWing = (s) => B(s < 0 ? 'wing_r' : 'wing_l', [1.5 * s, 22.5, 2.3], [C([s < 0 ? -13 : 1.5, 22.3, 2.4], [11.5, 0.4, 4.6], 'membrane'), C([s < 0 ? -10.5 : 1.5, 21.5, 5.4], [9, 0.4, 3.4], 'membrane')], [], [0, -s * 14, s * -14]);
  add('wings_insect', [64, 32], '#d8f0f8', { body: [insectWing(-1), insectWing(1)] });
  const foxTail = (name, o, rot, k, tipShade) => B(name, o, [C([o[0] - 1.5 * k, o[1] - 1.5 * k, o[2]], [3 * k, 3 * k, 3.6 * k], 'fur')], [
    B(name + '_b', [o[0], o[1] - 0.6 * k, o[2] + 3.4 * k], [C([o[0] - 1.9 * k, o[1] - 2.4 * k, o[2] + 3.4 * k], [3.8 * k, 3.8 * k, 3.6 * k], 'fur')], [
      B(name + '_c', [o[0], o[1] - 1 * k, o[2] + 6.6 * k], [C([o[0] - 1.3 * k, o[1] - 2.2 * k, o[2] + 6.8 * k], [2.6 * k, 2.6 * k, 3 * k], 'fur', { shade: tipShade })], [], [-8, 0, 0])], [-18, 0, 0])], rot);
  add('tail_fox', [64, 64], '#e8a860', { body: [foxTail('tail', [0, 13, 2], [-4, 0, 0], 1.5, 1.1)] });
  const fan = (name, n, tint) => {
    const bones = [];
    for (let i = 0; i < n; i++) {
      const spread = n === 1 ? 0 : (i / (n - 1) - 0.5);
      bones.push(foxTail('tail' + i, [0, 13, 2], [-8 - Math.abs(spread) * 20, spread * 80, spread * 18], 0.8, 1.1));
    }
    return add(name, [64, 64], tint, { body: bones });
  };
  fan('tails_fox_three', 3, '#e8a860');
  fan('tails_fox_six', 6, '#e8a860');
  fan('tails_fox_nine', 9, '#e8a860');
  const chain = (name, start, n, w, len, dz, rot, mat) => {
    let node = null;
    for (let i = n - 1; i >= 0; i--) {
      const ww = w * (1 - 0.7 * (i / n)), z = start[2] + i * dz;
      node = B(name + i, [0, start[1], z], [C([-ww / 2, start[1] - ww / 2, z], [ww, ww, len], mat)], node ? [node] : [], i === 0 ? [rot, 0, 0] : [rot * 0.6, 0, 0]);
    }
    return node;
  };
  add('tail_lizard', [64, 32], '#6a9a5a', { body: [chain('tail', [0, 13, 2], 5, 3.4, 3.6, 3.4, 6, 'scale')] });
  add('tail_wolf', [64, 32], '#9a8a7a', { body: [chain('tail', [0, 13, 2], 3, 3.2, 3.4, 3.2, 14, 'fur')] });
  add('tail_monkey', [32, 32], '#8a6038', { body: [chain('tail', [0, 13, 2], 6, 1.2, 2.6, 2.6, -12, 'fur')] });
  add('tail_scorpion', [64, 32], '#c8a870', { body: [B('tail0', [0, 13, 2], [C([-1.6, 12, 2], [3.2, 3.2, 3.2], 'chitin')], [
    B('tail1', [0, 14, 5], [C([-1.5, 13, 5], [3, 3, 3.2], 'chitin')], [B('tail2', [0, 15.5, 8], [C([-1.4, 14.6, 8], [2.8, 3, 3], 'chitin')], [B('tail3', [0, 18, 10.4], [C([-1.3, 18, 10], [2.6, 3.4, 2.4], 'chitin')], [
      B('tail4', [0, 21, 10], [C([-1.2, 21, 8], [2.4, 3.4, 2.6], 'chitin')], [B('stinger', [0, 24, 8], [C([-0.6, 24, 6.6], [1.2, 1, 2.4], 'horn'), C([-0.3, 24.4, 5], [0.6, 0.6, 1.8], 'horn')], [], [-40, 0, 0])], [-45, 0, 0])], [-30, 0, 0])], [-25, 0, 0])], [-25, 0, 0])], [-12, 0, 0])] });
  const shard = (n, o, r, s) => B(n, o, [C([o[0] - s[0] / 2, o[1], o[2] - s[2] / 2], s, 'crystal')], [], r);
  add('crystal_shards', [64, 32], '#8ad8e8', {
    body: [shard('shard_back_0', [0, 22, 2.2], [-34, 0, 0], [2.4, 7, 2.4]), shard('shard_back_1', [-2.4, 20, 2.2], [-28, 0, 20], [2, 5, 2]), shard('shard_back_2', [2.4, 20, 2.2], [-28, 0, -20], [2, 5, 2]),
      shard('shard_back_3', [0, 17, 2.2], [-20, 0, 0], [1.8, 4, 1.8])],
    right_arm: [shard('shard_arm_r', [-6.5, 24, 0], [0, 0, 22], [2.2, 4.5, 2.2])], left_arm: [shard('shard_arm_l', [6.5, 24, 0], [0, 0, -22], [2.2, 4.5, 2.2])],
  }, { glow: true });
  const tongue = (n, o, r, s) => B(n, o, [C([o[0] - s[0] / 2, o[1], o[2] - s[2] / 2], s, 'flame')], [], r);
  add('flame_aura', [64, 32], '#ff7a30', {
    body: [tongue('flame_0', [-5, 13, 0], [0, 0, 10], [2.4, 10, 0.5]), tongue('flame_1', [5, 14, 0], [0, 0, -10], [2.4, 11, 0.5]), tongue('flame_2', [0, 12, 3.4], [-10, 0, 0], [3, 12, 0.5]),
      tongue('flame_3', [0, 12, -3.4], [10, 0, 0], [2.4, 8, 0.5]), tongue('flame_4', [-4, 16, 3], [-10, 0, 14], [2, 9, 0.5]), tongue('flame_5', [4, 16, 3], [-10, 0, -14], [2, 9, 0.5])],
    head: [tongue('flame_h0', [-3.5, 32, 0], [0, 0, 14], [2, 5, 0.5]), tongue('flame_h1', [3.5, 32, 0], [0, 0, -14], [2, 5, 0.5]), tongue('flame_h2', [0, 32, 3], [-14, 0, 0], [2.4, 6, 0.5])],
  }, { glow: true });
  add('ghost_lower', [64, 32], '#c8d8f0', { body: [B('wisp', [0, 12, 0], [C([-4.7, 6, -2.7], [9.4, 6.4, 5.4], 'ghost'), C([-3.8, 1, -2.2], [7.6, 5.6, 4.4], 'ghost'), C([-2.4, -1, -1.5], [4.8, 3, 3], 'ghost')], [
    B('wisp_tail', [0, 2, 1], [C([-1.6, -3, 0.2], [3.2, 3.2, 3.2], 'ghost'), C([-0.9, -5, 1.8], [1.8, 2.4, 1.8], 'ghost')], [], [26, 0, 0])])] }, { glow: false });
  add('serpent_lower', [64, 64], '#6a9a5a', { body: [B('coil', [0, 12, 0], [C([-4.5, 5, -2.6], [9, 7.5, 5.2], 'scale'), C([-4.3, 0, -2.5], [8.6, 5.2, 5], 'scale')], [
    B('coil_1', [0, 1.5, 2.4], [C([-3.4, 0, 2.4], [6.8, 3.6, 6], 'scale')], [B('coil_2', [0, 1.2, 8], [C([-2.6, 0, 8], [5.2, 2.8, 6], 'scale')], [B('coil_3', [0, 1, 14], [C([-1.8, 0, 14], [3.6, 2, 5.4], 'scale')], [B('coil_4', [0, 0.8, 19], [C([-1, 0, 19], [2, 1.4, 5], 'scale')], [], [0, -26, 0])], [0, 20, 0])], [0, -16, 0])], [0, 10, 0])])] });
  // The lower body of an arachne: the player's legs are left out (LowerBodyEvents), the torso's hips (y 12) stand on the thorax, the abdomen rises behind and four
  // legs a side spread from the thorax's flanks to the ground.
  const spiderLeg = (side, i) => {
    // the upper segment rises 18 degrees from the flank and fans front to back; the lower hangs from its end to the ground (its own turn is the parent's)
    const s = side, zz = -3 + i * 2.6, yaw = s * (32 - i * 21.3);
    const name = 'leg_' + (s < 0 ? 'r' : 'l') + (i + 1) + '_arach';
    const up = 6, down = 12.9;
    return B(name, [5 * s, 10.4, zz], [C([s < 0 ? -5 - up : 5, 9.8, zz - 0.6], [up, 1.2, 1.2], 'chitin')], [
      B(name + '_b', [(5 + up) * s, 10.4, zz], [C([s < 0 ? -(5 + up) - 0.6 : 5 + up - 0.6, 10.4 - down, zz - 0.6], [1.2, down, 1.2], 'chitin')])], [0, yaw, s * 18]);
  };
  add('spider_lower', [128, 64], '#3a2a2a', {
    body: [B('thorax', [0, 12, 0], [C([-5, 5.5, -4.5], [10, 7, 9.5], 'chitin')]), B('abdomen', [0, 12, 4.5], [C([-4.5, 4.5, 4.5], [9, 8.5, 9.5], 'chitin'), C([-2.6, 5.5, 13.5], [5.2, 5.5, 4], 'chitin')]),
      ...[0, 1, 2, 3].map((i) => spiderLeg(-1, i)), ...[0, 1, 2, 3].map((i) => spiderLeg(1, i))],
  });
  add('doll_joints', [64, 32], '#8a9ab0', {
    head: [B('neck', [0, 24, 0], [C([-2.4, 23.4, -2.4], [4.8, 1.2, 4.8], 'metal')])],
    body: [B('waist', [0, 24, 0], [C([-4.4, 12, -2.4], [8.8, 1.2, 4.8], 'metal')])],
    right_arm: [B('joint_arm_r', [-5, 22, 0], [C([-8.3, 17.2, -2.3], [4.6, 1.2, 4.6], 'metal'), C([-8.3, 22.2, -2.3], [4.6, 1.8, 4.6], 'metal')])],
    left_arm: [B('joint_arm_l', [5, 22, 0], [C([3.7, 17.2, -2.3], [4.6, 1.2, 4.6], 'metal'), C([3.7, 22.2, -2.3], [4.6, 1.8, 4.6], 'metal')])],
    right_leg: [B('joint_leg_r', [-1.9, 12, 0], [C([-4.2, 5.4, -2.3], [4.6, 1.2, 4.6], 'metal'), C([-4.2, 10.4, -2.3], [4.6, 1.6, 4.6], 'metal')])],
    left_leg: [B('joint_leg_l', [1.9, 12, 0], [C([-0.4, 5.4, -2.3], [4.6, 1.2, 4.6], 'metal'), C([-0.4, 10.4, -2.3], [4.6, 1.6, 4.6], 'metal')])],
  });

  // ---- over the whole body ----
  overlay('fur_overlay', 'fur', '#b08a5a', 0.35);
  overlay('scale_overlay', 'scale', '#5a8a5a', 0.35);
  overlay('bone_overlay', 'limbbone', '#e8e0d0', 0.3, { body: 'ribs' });
  overlay('chitin_overlay', 'chitin', '#5a3a2a', 0.35);
  overlay('stone_overlay', 'stone', '#8a8a8a', 0.4);
  overlay('bark', 'plates', '#6a4a30', 0.4);
  overlay('oni_skin', 'oni', '#c85a4a', 0.2);
  overlay('metal_overlay', 'metal', '#8a9ab0', 0.45);
})();
