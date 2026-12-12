// Low forked palps, overlapping abdominal plates and scale wings with an amber ocellus.
(function () {
  const { antennae, overlay, wings } = window.RF.insectKit;
  antennae('scorpion', '#ad7458', [[3, -22, 59], [2, -16, -47]], [[-1, 0, -1, 2, 2, 2], [-1, 2, -1, 1, 1, 1]]);
  overlay('chitin_scorpion', '#be8456',
    ['HHHLLHHL','HLLBBLLB','HBBSSBBS','BSBLLBSB','SLHHHHLS','HBBLLBBS','BSBSSBSB','SLHHHHLS','HBBLLBBS','BSBSSBSB','SLHHHHLS','SBBBBBSS'],
    ['HHHL','HLBS','BLBS','SSBS','LHHL','HLLB','BBBS','SSBS','LHHL','HLLB','BBBS','SSBS']);
  wings('scorpion', '#e9af74', [
    [24, 28, 22, 3, ['HHHHHLLLLLLBB','LHHLLLBBHHBBS','BLLLLLBHLLHBS','.BBLLLBHSSHBS','..SBBLBBHHBBS','...SBBBLLLLBS','....SSBBBBBS','......SSSSS']],
    [-24, 24, 20, 3.6, ['HHHHHLLLLB','LHLHLLHLBBS','BLLLHLLHLBS','.BBBLHLLBS','..SSBBHBS','....SSBS','......BS','......S']],
  ]);
})();
