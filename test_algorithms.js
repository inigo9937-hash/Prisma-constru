const assert = require("assert");
const A = require("../public/algorithms.js");

const rebaBase = {
  trunk: 2,
  neck: 1,
  legs: 1,
  upper_arm: 2,
  lower_arm: 1,
  wrist: 1,
  load: 0,
  coupling: 0,
};

const activity0 = A.calcREBA({ ...rebaBase, activity: 0 });
const activity1 = A.calcREBA({ ...rebaBase, activity: 1 });
assert.notStrictEqual(activity0.finalScore, activity1.finalScore, "REBA actividad 0 no debe equivaler a 1");
assert.match(activity0.summary, /Act=\+0/);

const nioshBase = {
  weight: 18,
  lc: 23,
  h: 44,
  d: 55,
  a: 35,
  freq: 3.5,
  duration: "2-8h",
  coupling: "malo",
};
const v0 = A.calcNIOSH({ ...nioshBase, v: 0 });
const v75 = A.calcNIOSH({ ...nioshBase, v: 75 });
assert.notStrictEqual(v0.rwl, v75.rwl, "NIOSH V=0 no debe sustituirse por V=75");

assert.throws(() => A.calcREBA({ ...rebaBase, activity: 1.5 }), /entero/);
assert.throws(() => A.calcOWAS({ back: 1.5, arms: 1, legs: 1, load: 1 }), /entero/);
assert.strictEqual(A.calcROSA, undefined, "La edición Construcción no debe exponer ROSA");
assert.strictEqual(A.calcPVD, undefined, "La edición Construcción no debe exponer PVD");
assert.strictEqual(A.calcISO14738, undefined, "La edición Construcción no debe exponer antropometría de oficina");

console.log("Pruebas de algoritmos: OK");
