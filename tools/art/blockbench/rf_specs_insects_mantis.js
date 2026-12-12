// Tall filaments, a leaf-vein cuirass and folded green tegmina over pleated hind fans.
(function () {
  const { antennae, overlay, wings } = window.RF.insectKit;
  antennae('mantis', '#97d568', [[6, -9, 14], [5, 28, 10]]);
  overlay('chitin_mantis', '#79cc68',
    ['HHLBBLHH','LHLBBLHB','BLHBBHLS','SBLHHLBS','HBBLLBBH','LHBLLBHB','BLHLLHLS','SBLHHLBS','HBBLLBBH','LHBLLBHB','BLHLLHLS','SBBLLBBS'],
    ['HHLL','LHHB','BLHS','SBBL','HHLL','LHHB','BLHS','SBBL','HHLL','LHHB','BLHS','SBBS']);
  wings('mantis', '#a0ed82', [
    [-53, 33, 22, 3.2, ['HHHHHHHHHHHLLLLL','HLHLLLHLLLHLLLLBB','BLLHLLLHLLLHLBBBS','.BBBHBBBHBBBHSSS','...SSSSSSSSS']],
    [-12, 25, 21, 4, ['HHHHHHHHHLLL','LhhLhhhLhhhlB','BlhlLhhlLhhlbB','.BlhlLhhlLhlbS','..BlllLlllLlS','...BbbbBbbbS','....SSS.SS']],
  ]);
})();
