// Tall filaments, a shell of long vertical plates each with a raised midrib, folded green tegmina over pleated hind fans, and raptorial forelegs.
(function () {
  const { B, C, add, both, antennae, overlay, wings } = window.RF.insectKit;
  antennae('mantis', '#97d568', [[6, -9, 14], [5, 28, 10]]);
  const plates = (cap, rib, joint, foot) => [cap, ...Array(5).fill(rib), joint, ...Array(4).fill(rib), foot];
  overlay('chitin_mantis', '#79cc68', plates('HHHHHHHH', 'LHBSLHBS', 'BBBBBBBB', 'SSSSSSSS'), plates('HHHH', 'LHBS', 'BBBB', 'SSSS'));
  wings('mantis', '#a0ed82', [
    [-53, 33, 22, 3.2, ['HHHHHHHHHHHLLLLL','HLHLLLHLLLHLLLLBB','BLLHLLLHLLLHLBBBS','.BBBHBBBHBBBHSSS','...SSSSSSSSS']],
    [-12, 25, 21, 4, ['HHHHHHHHHLLL','LhhLhhhLhhhlB','BlhlLhhlLhhlbB','.BlhlLhhlLhlbS','..BlllLlllLlS','...BbbbBbbbS','....SSS.SS']],
  ]);
  // A blade along the outside of each forearm with four teeth on its front edge and a hooked end by the hand.
  const blade = B('blade_r', [-5, 22, 0], [
    C([-9.8, 13, -2.5], [1.6, 10, 2.5], 'ins_rod'),
    ...[14, 16.5, 19, 21.5].map((y) => C([-9.8, y, -4.5], [1.6, 1, 2], 'ins_plate')),
    C([-9.8, 9.5, -4], [1.6, 4, 1.5], 'ins_plate'), C([-9.4, 8.5, -5.2], [1, 1.5, 1.5], 'ins_tip'),
  ]);
  add('forelegs_mantis', [64, 32], '#97d568', { right_arm: [blade], left_arm: [both(blade)[1]] });
})();
