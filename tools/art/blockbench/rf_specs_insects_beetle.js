// Lamellate clubs and convex, partially opened elytra with a raised central ridge; the shell is inflated heavier than the other lines' so the front is broad.
(function () {
  const { B, C, add, both, antennae, overlay } = window.RF.insectKit;
  antennae('beetle', '#95a6c3', [[3, -20, 33], [1, 17, 9]], [[-1, 0, -1, 2, 3, 2], [-2, 1, -1, 1, 2, 2]]);
  overlay('chitin_beetle', '#8fa2c0',
    ['HHHHHHHL','HLLBSLLB','HHLLSLBS','HHLBSLBS','HLLBSLBS','LLLBSLBS','BLLBSLBS','SBBBSBBS','HSBBSBSH','LHSBSSHB','BLHSSHBS','SBBBBBSS'],
    ['HHHL','HHLB','HLBS','HLBS','HLBS','BLBS','SBBS','HHHL','HLBS','HLBS','BLBS','SBBS'], false, { inf: 0.75 });
  add('wings_beetle', [128, 64], '#7b91b6', { body: both(B('wing_case_r', [-1, 22, 3], [
    C([-5, 10, 2.5], [4, 13, 2], 'ins_plate'), C([-6, 12, 3], [1, 9, 1], 'ins_rod'),
    C([-5, 12, 4.5], [3, 10, 1], 'ins_plate'), C([-4, 14, 5.5], [1, 7, 1], 'ins_rod'),
    C([-4, 8, 3], [3, 2, 1], 'ins_plate'), C([-3, 7, 3], [2, 1, 1], 'ins_plate'),
    C([-4, 23, 3], [3, 1, 1], 'ins_plate'),
  ], [], [16, -12, 28])) });
})();
