// Werewolves' human form, drawn by us (docs/superpowers/specs/2026-12-18-own-werewolf-forms-design.md): the ears and claws every werewolf wears in that form, and the
// Teen Wolf shift (docs/art/canon/teen-wolf-werewolf.md) as starred options: pointed ears, fangs, a ridged brow, sideburns. The default ears and claws are the shapes of
// beast_ears and wolf_claws under their own names, so a werewolf's choice never changes a race's own beast ears or wolf claws. One grey ramp each, tinted by code.
// Coordinates are Blockbench's (y up, front at -z, the head box 24..32). Load after rf_lib.js, rf_specs_pieces.js and rf_specs_apex.js.
(function () {
  const RF = window.RF;
  RF.specs = RF.specs || {};
  const alias = (name, from) => (RF.specs[name] = Object.assign({}, RF.specs[from], { name }));
  alias('werewolf_ears', 'beast_ears');
  alias('werewolf_claws', 'wolf_claws');
  alias('werewolf_claws_long', 'wolf_claws_long');
  alias('werewolf_claws_rough', 'wolf_claws_rough');

  const B = (n, o, cubes, kids, r) => ({ n, o, cubes, kids: kids || [], r });
  const C = (x, y, z, w, h, d, mat) => ({ f: [x, y, z], s: [w, h, d], mat });
  // the shift's ears: the player's own ears drawn out to a point that sweeps up and back (skin-toned in game)
  const ear = (s) => {
    const n = s < 0 ? 'r' : 'l';
    const x = s < 0 ? -4.8 : 3.8;
    return B('ear_' + n, [4 * s, 28, 0.5], [C(x, 26.8, -0.6, 1, 2, 2, 'skin')], [B('ear_tip_' + n, [4.3 * s, 28.8, 0.6], [C(x, 28.6, 0, 1, 2, 1, 'skin'), C(x, 30.4, 0.5, 1, 1, 1, 'skin')], [], [-28, 0, 0])],
      [-12, 0, 8 * -s]);
  };
  RF.specs.werewolf_ears_pointed = { name: 'werewolf_ears_pointed', kind: 'piece', tex: [32, 16], tint: '#f2d6b8', mounts: { head: [ear(-1), ear(1)] } };
  // the upper canines, one either side of the middle two mouth pixels, standing just off the face at the mouth row (moved to the skin's own mouth row in game)
  RF.specs.werewolf_fangs = { name: 'werewolf_fangs', kind: 'piece', tex: [16, 16], tint: '#f2eee4',
    mounts: { head: [B('fang_r', [-1.1, 25, -4], [C(-1.6, 24.2, -4.2, 1, 2, 1, 'apLight'), C(-2.1, 26, -3.9, 2, 1, 1, 'apDark')]),
      B('fang_l', [1.1, 25, -4], [C(0.6, 24.2, -4.2, 1, 2, 1, 'apLight'), C(0.1, 26, -3.9, 2, 1, 1, 'apDark')])] } };
  // the ridged brow: a heavy ledge over both eyes with a dip at the nose, the skin pushed out (skin-toned in game)
  RF.specs.werewolf_brow = { name: 'werewolf_brow', kind: 'piece', tex: [32, 16], tint: '#c8a080',
    mounts: { head: [B('brow', [0, 28, -4], [C(-4, 28, -4.6, 3, 1, 1, 'apMid'), C(1, 28, -4.6, 3, 1, 1, 'apMid'), C(-1, 27.6, -4.5, 2, 1, 1, 'apDark'),
      C(-4, 29, -4.4, 8, 1, 1, 'apLight')])] } };
  // large sideburns down the cheeks to the jaw, fur on both sides of the face
  RF.specs.werewolf_sideburns = { name: 'werewolf_sideburns', kind: 'piece', tex: [32, 16], tint: '#3a2a20',
    mounts: { head: [B('burn_r', [-4, 27, -2], [C(-4.4, 24.5, -4.2, 1, 4, 2, 'apLight'), C(-4.2, 24, -4.4, 1, 2, 1, 'apDark')]),
      B('burn_l', [4, 27, -2], [C(3.4, 24.5, -4.2, 1, 4, 2, 'apLight'), C(3.2, 24, -4.4, 1, 2, 1, 'apDark')])] } };
})();
