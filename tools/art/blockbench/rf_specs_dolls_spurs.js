// The chaos dolls' spurs: a ridge down the back, a pair on each shoulder, one on each elbow and one on each knee, in the plating's grey ramp. Needs rf_specs_dolls.js (the shared kit).
(function () {
  const RF = window.RF;
  const { B, C, pair, add, HI, LI, BA, SH, px } = RF.dollKit;
  const M = RF.materials;
  M.doll_spur_base = (x, y, w, h, r, face) => px(x === 0 ? (y < h / 2 ? HI : LI) : y < h / 2 ? BA : SH);
  M.doll_spur_tip = (x, y, w, h, r, face) => px(y < h / 2 ? HI : LI);
  // a spur: a base block and a thinner tip on top of it, leaning where rot says (about the base's foot)
  const spur = (name, o, rot, hb, ht) => B(name, o, [C([o[0] - 1, o[1], o[2] - 1], [2, hb, 2], 'doll_spur_base')], [
    B(name + '_tip', [o[0], o[1] + hb, o[2]], [C([o[0] - 0.5, o[1] + hb, o[2] - 0.5], [1, ht, 1], 'doll_spur_tip')], [], [0, 0, 0])], rot);
  // the right side's spurs hang from a bone of the arm or leg (pair() makes the left)
  const [armR, armL] = pair('spur_arm', [-5, 22, 0], [0, 0, 0], [], [spur('shoulder_r', [-6.4, 25.3, 0], [0, 0, 20], 3, 2), spur('side_r', [-8.6, 23.8, 0], [0, 0, 80], 2, 2), spur('elbow_r', [-6, 17.9, 2.6], [85, 0, 0], 2, 2)]);
  const [legR, legL] = pair('spur_leg', [-1.9, 12, 0], [0, 0, 0], [], [spur('knee_r', [-1.9, 5.6, -3.3], [-85, 0, 0], 2, 2)]);
  add('doll_spikes', [64, 32], '#4a4658', {
    body: [spur('ridge_0', [0, 21.6, 2.6], [50, 0, 0], 3, 2), spur('ridge_1', [0, 18, 2.6], [50, 0, 0], 2, 2), spur('ridge_2', [0, 14.4, 2.6], [50, 0, 0], 2, 1)],
    right_arm: [armR], left_arm: [armL], right_leg: [legR], left_leg: [legL],
  });
})();
