// Curled tips, warning stripes and narrow transparent membranes with closed vein cells.
(function () {
  const { B, C, add, antennae, overlay, wings } = window.RF.insectKit;
  antennae('wasp', '#b27532', [[4, -14, 37], [3, -20, -30], [2, -28, -33], [2, -36, -25]]);
  overlay('chitin_wasp', '#ffcc38',
    ['HHLLLLHL','HHLBBLHB','BBHLLHBS','SSBBBBSS','BSSSSSSB','HHHLLHHL','BLLHHLLB','SSBBBBSS','BSSSSSSB','HHHLLHHL','BLLHHLLB','SSBBBBSS'],
    ['HHHL','HLLB','BBBS','SSSS','HHHL','HLLB','BBBS','SSSS','HHHL','HLLB','BBBS','SSSS']);
  wings('wasp', '#fff4c8', [
    [33, 26, 22, 3, ['HHHHHHHHHHHHHHHHLLBB','LhhhhBhhhhhBhhhhhhlbB','BlllhhBhhhhBhhhhhhlbS','.BBLLLBBBBBBLLLLBBBS','...BbbllBlllBlllbBS','....SSBBBBBBBBBSS']],
    [1, 33, 20, 3.6, ['HHHHHHHHHLLL','LhhBhhhhBhhhlB','BllhBhhhBlllbS','.BbbbBBBBbbBS','..SSBBBBBSS']],
  ]);
  add('wasp_sting', [128, 32], '#ffce42', { body: [B('tail_sting', [0, 13, 2], [
    C([-1, 12, 2], [2, 2, 2], 'ins_plate'), C([-2, 11, 4], [4, 4, 3], 'ins_plate'),
    C([-1.5, 11.5, 7], [3, 3, 2], 'ins_plate'), C([-1, 12, 9], [2, 2, 1], 'ins_plate'),
    C([-0.5, 12.5, 10], [1, 1, 4], 'ins_rod'),
  ], [], [37, 0, 0])] });
})();
