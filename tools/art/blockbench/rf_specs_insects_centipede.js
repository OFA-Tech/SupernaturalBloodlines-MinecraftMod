// Long, jointed feelers and combs of paired vanes echo the segmented trunk.
(function () {
  const { antennae, overlay, wings } = window.RF.insectKit;
  antennae('centipede', '#879aed', [[3, -30, 45], [4, -20, 25], [3, -32, 19], [2, -28, 22]]);
  overlay('chitin_centipede', '#7e84f3',
    ['HHHLLHHL','BLLBBLLS','SBBSSBBS','HHHLLHHL','BLLBBLLS','SBBSSBBS','HHHLLHHL','BLLBBLLS','SBBSSBBS','HHHLLHHL','BLLBBLLS','SBBSSBBS'],
    ['HHHL','HLLB','SBBS','HHHL','HLLB','SBBS','HHHL','HLLB','SBBS','HHHL','HLLB','SBBS']);
  wings('centipede', '#a0aeff', [
    [31, 23, 22, 3, ['HHHHHHHHHHHHHLLL','LhlBlhlBlhlBlhlBS','BlbBlhbBlhbBlhbS','.SbSbbBSbbBSbbS','..S.SbS.SbS.SS','.....S...S']],
    [-4, 32, 20, 3.4, ['HHHHHHHHHLLL','LhlBlhlBlhlBS','BlbBlhbBlhbS','.SbSbbBSbbS','..S.SbS.SS']],
    [-40, 38, 18, 3.8, ['HHHHHHLLL','LhlBlhlBlS','BlbBlhbBS','.SbSbbBS','..S.SS']],
  ]);
})();
