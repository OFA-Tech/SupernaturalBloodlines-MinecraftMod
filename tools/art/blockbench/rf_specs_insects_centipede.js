// Long, jointed feelers; the shell is horizontal two-pixel segment bands, and the default back is a ridge of segment plates with crawling legs.
(function () {
  const { B, C, add, both, antennae, overlay, wings } = window.RF.insectKit;
  antennae('centipede', '#879aed', [[3, -30, 45], [4, -20, 25], [3, -32, 19], [2, -28, 22]]);
  const band = (face, seam) => Array.from({ length: 6 }, () => [face, seam]).flat();
  overlay('chitin_centipede', '#7e84f3', band('HLLHHLLB', 'SSSSSSSS'), band('HLLB', 'SSSS'));
  wings('centipede', '#a0aeff', [
    [31, 23, 22, 3, ['HHHHHHHHHHHHHLLL','LhlBlhlBlhlBlhlBS','BlbBlhbBlhbBlhbS','.SbSbbBSbbBSbbS','..S.SbS.SbS.SS','.....S...S']],
    [-4, 32, 20, 3.4, ['HHHHHHHHHLLL','LhlBlhlBlhlBS','BlbBlhbBlhbS','.SbSbbBSbbS','..S.SbS.SS']],
    [-40, 38, 18, 3.8, ['HHHHHHLLL','LhlBlhlBlS','BlbBlhbBS','.SbSbbBS','..S.SS']],
  ]);
  // Six stacked plates down the spine and, behind each, a pair of legs that go out, then down.
  const plates = Array.from({ length: 6 }, (_, i) => C([-3.5 + (i % 2) * 0.5, 12.5 + 2 * i, 2.1], [7 - (i % 2), 1.6, 1.4], i % 2 ? 'ins_dark' : 'ins_plate'));
  const spine = C([-0.5, 12, 3.4], [1, 12, 1], 'ins_rod');
  const legs = Array.from({ length: 6 }, (_, i) => B('fringe_r' + i, [-4, 13 + 2 * i, 2.7], [
    C([-8, 13 + 2 * i, 2.2], [4, 1, 1], 'ins_rod'), C([-9, 11.2 + 2 * i, 2.2], [1, 2.8, 1], 'ins_rod'),
  ]));
  const spineBone = B('ridge', [0, 24, 0], [...plates, spine]);
  add('ridge_centipede', [64, 32], '#7e84f3', { body: [spineBone, ...legs.flatMap((leg) => both(leg))] });
})();
