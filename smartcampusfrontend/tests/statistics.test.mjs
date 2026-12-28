import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { test } from "node:test";
import vm from "node:vm";
import ts from "typescript";

const source = readFileSync(new URL("../src/lib/statistics/period.ts", import.meta.url), "utf8");
const period = {};
vm.runInNewContext(ts.transpileModule(source, { compilerOptions: { module: ts.ModuleKind.CommonJS } }).outputText, { exports: period, Intl, Date });
const plain = value => JSON.parse(JSON.stringify(value));

test("presets cover complete days and the API receives an exclusive end", () => {
  const last30 = period.lastDays(30, "2026-12-28");
  assert.deepEqual(plain(last30), { from: "2026-11-28", to: "2026-12-27" });
  assert.deepEqual(plain(period.toApiPeriod(last30)), { from: "2026-11-28", to: "2026-12-28" });
  assert.deepEqual(plain(period.toApiPeriod({ from: "2028-02-28", to: "2028-02-28" })), { from: "2028-02-28", to: "2028-02-29" });
});

test("today follows the campus timezone", () => {
  assert.equal(period.campusToday(Date.parse("2026-07-01T23:30:00Z")), "2026-07-02");
});

test("periods must be complete, ordered and within the API limit", () => {
  assert.equal(period.periodError({ from: "2026-01-01", to: "2026-01-01" }), null);
  assert.equal(period.periodError({ from: "2026-01-01", to: "2027-01-01" }), null);
  assert.ok(period.periodError({ from: "2026-01-01", to: "2027-01-02" }));
  assert.ok(period.periodError({ from: "2026-01-02", to: "2026-01-01" }));
  assert.ok(period.periodError({ from: "", to: "2026-01-01" }));
});
