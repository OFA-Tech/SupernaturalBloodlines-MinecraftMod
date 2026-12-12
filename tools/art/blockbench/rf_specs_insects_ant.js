// Straight scapes with an elbow at the last segment; pinched petiole between two glossy plates.
(function () {
  const { B, C, add, antennae, overlay, wings } = window.RF.insectKit;
  antennae('ant', '#8d4726', [[5, -14, 24], [3, -61, 4]]);
  overlay('chitin_ant', '#ffb539',
    ['HHHHHHHL','HHHLLLLB','HHLLLLBS','HLLLLLBS','BLLLLBBS','SBBBBBSS','SSSBBSSS','SSHHHLSS','SSBBBSSS','HHHHHHHL','HHLLLLBS','SBBBBBSS'],
    ['HHHL','HHLB','HLBS','HLBS','BLBS','SBBS','SSSS','HHHL','HHBS','HLBS','BLBS','SBBS']);
  // Broad flat queen wings: a solid leading edge and rim, the rest translucent cells between thin veins.
  wings('ant', '#ffe8af', [
    [19, 24, 22, 3, ['HHHHHHHHHHHHHHHLB','LhhhBhhhhBhhhhlbS','BllhhBhhhhhBhhlbS','.BhhhhBhhhhBhhlbS','..BlhhhBhhhhBhlbS','...BllhhBbhhhBbS','....BbllhBbbhhBS','......SBbbBbbSS','........SSSSS']],
    [-14, 30, 20, 3.5, ['HLLLLLLLLLLB','LhhBhhhhBhlbS','BllhBhhhhBlbS','.BhhhBhhhhBbS','..BbhhBbhhBS','....SBbbBSS','......SSSS']],
  ]);
  add('ant_gaster', [128, 32], '#e88734', { body: [B('tail_node', [0, 13, 2], [
    C([-1, 12, 2], [2, 2, 3], 'ins_plate'),
  ], [B('tail_gaster', [0, 13, 5], [
    C([-2, 11, 4], [4, 4, 2], 'ins_plate'), C([-3, 10, 6], [6, 6, 3], 'ins_plate'),
    C([-2.5, 10.5, 9], [5, 5, 2], 'ins_plate'), C([-1.5, 11.5, 11], [3, 3, 1], 'ins_plate'),
  ], [], [22, 0, 0])])] });
})();
