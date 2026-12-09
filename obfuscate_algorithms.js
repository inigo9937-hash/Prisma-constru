/**
 * Empaquetador del motor PRISMA-ERGO Construcción.
 * Compacta el código maestro y lo emite sin eval/new Function para que sea
 * compatible con una CSP estricta. La protección real reside en el servidor,
 * la autenticación, las licencias y las condiciones de uso.
 */
const fs = require("fs");
const path = require("path");
const vm = require("vm");

const srcPath = path.join(__dirname, "..", "src_private", "algorithms.master.js");
const outPath = path.join(__dirname, "..", "public", "algorithms.js");
const raw = fs.readFileSync(srcPath, "utf8");

const compact = raw
  .replace(/\/\*[\s\S]*?\*\//g, "")
  .split("\n")
  .map((line) => line.replace(/^\s*\/\/.*$/, "").trim())
  .filter(Boolean)
  .join("\n")
  .replace(/window\.PrismaAlgorithms\s*=/, "_g.PrismaAlgorithms =");

const header = `/*!
 * PRISMA-ERGO Construcción v2.2.1 — motor de evaluación ergonómica.
 * Copyright (c) 2026. Todos los derechos reservados.
 * Uso profesional autorizado. Consulta LICENSE, NOTICE.md y TERMS.md.
 */
`;

const bundle = `${header}(function (_g) {\n${compact}\nif (typeof module !== "undefined" && module.exports) { module.exports = _g.PrismaAlgorithms; }\n})(typeof window !== "undefined" ? window : globalThis);\n`;
fs.writeFileSync(outPath, bundle, "utf8");

const fakeWin = {};
vm.runInNewContext(bundle, { window: fakeWin, globalThis: fakeWin, module: { exports: {} } });
const A = fakeWin.PrismaAlgorithms;
if (!A || typeof A.calcNIOSH !== "function" || typeof A.calcOWAS !== "function" || typeof A.calcREBA !== "function") {
  throw new Error("Falló la verificación del bundle empaquetado");
}
const niosh = A.calcNIOSH({ weight: 18.5, lc: 23, h: 44, v: 22, d: 55, a: 35, freq: 3.5, duration: "2-8h", coupling: "malo" });
const owas = A.calcOWAS({ back: 4, arms: 1, legs: 4, load: 2 });
console.log("Bundle generado OK:", outPath, "Bytes:", fs.statSync(outPath).size, "NIOSH LI:", niosh.li, "OWAS:", owas.code, "Cat:", owas.category);
