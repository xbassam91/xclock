// Checks that the JavaScript engine inside mizwala.html still agrees with the Kotlin one
// in :core. The reference file is produced from the Kotlin itself, so this catches the
// preview drifting away from the app.
//
//     node preview/verify-preview.mjs
//
import { readFileSync } from "node:fs";
import { dirname, join } from "node:path";
import { fileURLToPath } from "node:url";

const here = dirname(fileURLToPath(import.meta.url));
const html = readFileSync(join(here, "mizwala.html"), "utf8");
const reference = JSON.parse(readFileSync(join(here, "reference-boundaries.json"), "utf8"));

const START = "/* ===== ENGINE START";
const END = "/* ===== ENGINE END";
const from = html.indexOf(START);
const to = html.indexOf(END);
if (from < 0 || to < 0) {
  console.error("could not find the engine markers in mizwala.html");
  process.exit(1);
}

const engineSource = html.slice(from, to);
const engine = new Function(`${engineSource}\nreturn { cycleAt, segmentIndexAt };`)();

// The dial redraws every second, so a boundary that is a second out would be visible.
// The two implementations differ only in Long vs double rounding, so hold them to 1s.
const TOLERANCE_MS = 1000;

let checked = 0;
const failures = [];

for (const row of reference) {
  const place = { lat: row.lat, lon: row.lon, elevation: row.elevation };
  const cycle = engine.cycleAt(row.at, place);

  if (cycle.quality !== row.quality) {
    failures.push(`${row.place} @ ${new Date(row.at).toISOString()}: quality ${cycle.quality} != ${row.quality}`);
    continue;
  }

  for (const [label, mine, theirs] of [
    ["sunrise", cycle.sunrise, row.sunrise],
    ["sunset", cycle.sunset, row.sunset],
    ["transit", cycle.transit, row.transit],
    ["nadir", cycle.nadir, row.nadir],
  ]) {
    checked++;
    if (Math.abs(mine - theirs) > TOLERANCE_MS) {
      failures.push(
        `${row.place} @ ${new Date(row.at).toISOString()}: ${label} off by ${mine - theirs} ms`,
      );
    }
  }

  for (let i = 0; i <= 24; i++) {
    checked++;
    const delta = cycle.boundaries[i] - row.boundaries[i];
    if (Math.abs(delta) > TOLERANCE_MS) {
      failures.push(
        `${row.place} @ ${new Date(row.at).toISOString()}: boundary ${i} off by ${delta} ms`,
      );
    }
  }
}

if (failures.length > 0) {
  console.error(`${failures.length} disagreement(s) with the Kotlin engine:`);
  for (const failure of failures.slice(0, 20)) console.error("  " + failure);
  process.exit(1);
}

console.log(`preview engine matches :core on ${checked} values across ${reference.length} cases`);
