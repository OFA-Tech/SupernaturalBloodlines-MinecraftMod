// Low forked palps, overlapping abdominal plates and scale wings with an amber ocellus; the default look carries pincers on the hands instead.
(function () {
  const { B, C, add, both, antennae, overlay, wings } = window.RF.insectKit;
  antennae('scorpion', '#ad7458', [[3, -22, 59], [2, -16, -47]], [[-1, 0, -1, 2, 2, 2], [-1, 2, -1, 1, 1, 1]]);
  overlay('chitin_scorpion', '#be8456',
    ['HHHLLHHL','HLLBBLLB','HBBSSBBS','BSBLLBSB','SLHHHHLS','HBBLLBBS','BSBSSBSB','SLHHHHLS','HBBLLBBS','BSBSSBSB','SLHHHHLS','SBBBBBSS'],
    ['HHHL','HLBS','BLBS','SSBS','LHHL','HLLB','BBBS','SSBS','LHHL','HLLB','BBBS','SSBS']);
  wings('scorpion', '#e9af74', [
    [24, 28, 22, 3, ['HHHHHLLLLLLBB','LHHLLLBBHHBBS','BLLLLLBHLLHBS','.BBLLLBHSSHBS','..SBBLBBHHBBS','...SBBBLLLLBS','....SSBBBBBS','......SSSSS']],
    [-24, 24, 20, 3.6, ['HHHHHLLLLB','LHLHLLHLBBS','BLLLHLLHLBS','.BBBLHLLBS','..SSBBHBS','....SSBS','......BS','......S']],
  ]);
  // A fat bulb at each wrist with a fixed finger and a moving finger turned in to meet it, pointing forward.
  const pincer = B('pincer_r', [-5, 22, 0], [
    C([-8.5, 9.5, -3.5], [5, 3.5, 4], 'ins_plate'), C([-8.5, 10, -7], [1.5, 2.5, 3.5], 'ins_plate'), C([-8, 10.5, -9], [1, 1.5, 2], 'ins_tip'),
  ], [B('pincer_r_jaw', [-4.5, 11, -3.5], [
    C([-5.5, 10, -7], [1.5, 2.5, 3.5], 'ins_plate'), C([-5.5, 10.5, -9], [1, 1.5, 2], 'ins_tip'),
  ], [], [0, 20, 0])]);
  const [right, left] = both(pincer);
  add('pincers_scorpion', [64, 32], '#ad7458', { right_arm: [right], left_arm: [left] });
})();
