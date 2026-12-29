import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { test } from "node:test";
import vm from "node:vm";
import ts from "typescript";

function load(file, imports = {}) {
  const source = readFileSync(new URL(`../${file}`, import.meta.url), "utf8");
  const exports = {};
  vm.runInNewContext(ts.transpileModule(source, { compilerOptions: { module: ts.ModuleKind.CommonJS } }).outputText, {
    exports, require: name => { if (!(name in imports)) throw new Error(`Unexpected import: ${name}`); return imports[name]; },
  });
  return exports;
}
const plain = value => JSON.parse(JSON.stringify(value));
const studies = load("src/lib/students/studies.ts");
const groups = load("src/lib/reservations/groups.ts", { "@/lib/students/studies": studies });
const files = load("src/lib/students/import-file.ts");
const { toCsv } = load("src/lib/csv.ts");
const { filterUsers, emptyUserFilter } = load("src/lib/students/user-filter.ts", { "@/lib/reservations/groups": groups });

const person = (id, programme, studyYear, role = "STUDENT") => ({ id, fullName: id, role, programme, studyYear });
const people = [person("gi1", "GI", 1), person("gi2", "GI", 2), person("iid2", "IID", 2), person("api2", "API", 2), person("none", null, null), person("teacher", null, null, "TEACHER")];
const members = filter => people.filter(p => groups.isInGroups(p, filter)).map(p => p.id);

test("only people from the chosen programmes and years are listed", () => {
  assert.deepEqual(members({ groups: [], years: [] }), []);
  assert.deepEqual(members({ groups: ["GI"], years: [] }), ["gi1", "gi2"]);
  assert.deepEqual(members({ groups: ["GI", "IID"], years: [2] }), ["gi2", "iid2"]);
  assert.deepEqual(members({ groups: ["TEACHERS", "GI"], years: [1] }), ["gi1", "teacher"]);
});

test("years that the chosen programmes do not have are dropped", () => {
  assert.equal(groups.lastYear(["TEACHERS"]), 0);
  assert.deepEqual(plain(groups.normalizeFilter({ groups: ["API"], years: [2, 3] })), { groups: ["API"], years: [2] });
  assert.deepEqual(plain(groups.normalizeFilter({ groups: ["API", "STI"], years: [2, 4] })).years, [2, 4]);
});

test("file cells become rows with their line number, whatever the column order", () => {
  const rows = files.toImportRows([
    ["\u00a0Year ", "Massar Code", "LAST_NAME", "first-name", "email", "programme", "status"],
    [2, " X000000001 ", "Sebti", "Rim", "rim@x.ma", "API", "enrolled"],
    ["", null, "", undefined, "", "", ""],
    [null, "X000000002", "Tazi", "Omar", "omar@x.ma", "MGSI", "graduated"],
  ]);
  assert.deepEqual(plain(rows), [
    { line: 2, massarCode: "X000000001", lastName: "Sebti", firstName: "Rim", email: "rim@x.ma", programme: "API", year: "2", status: "enrolled" },
    { line: 4, massarCode: "X000000002", lastName: "Tazi", firstName: "Omar", email: "omar@x.ma", programme: "MGSI", year: "", status: "graduated" },
  ]);
  assert.throws(() => files.toImportRows([["massar_code", "email"]]), /Missing columns: last_name, first_name, programme, year, status/);
  assert.throws(() => files.toImportRows([files.IMPORT_COLUMNS]), /no students/);
  assert.throws(() => files.toImportRows([]), /Missing columns/);
});

test("exported CSV quotes values and neutralises formulas", () => {
  assert.equal(toCsv([["a", 'b"c'], ["=1+1", -3]]), '"a","b""c"\r\n"\'=1+1","\'-3"');
});

test("users are found by accent-free name, Massar code, programme and status", () => {
  const user = (fullName, extra) => ({ fullName, email: "a@x.ma", role: "STUDENT", enabled: true, enrolment: "ENROLLED", massarCode: null, programme: "GI", studyYear: 1, ...extra });
  const users = [user("Éléa Tazi", { massarCode: "X000000001" }), user("Omar", { programme: null, studyYear: null }), user("Mehdi", { enrolment: "EXPELLED", enabled: false }), user("Nadia", { role: "TEACHER", enrolment: null, programme: null, studyYear: null })];
  const find = filter => filterUsers(users, { ...emptyUserFilter, ...filter }).map(u => u.fullName);
  assert.deepEqual(find({ search: "elea" }), ["Éléa Tazi"]);
  assert.deepEqual(find({ search: "x000000001" }), ["Éléa Tazi"]);
  assert.deepEqual(find({ programme: "NONE" }), ["Omar"]);
  assert.deepEqual(find({ status: "EXPELLED" }), ["Mehdi"]);
  assert.deepEqual(find({ status: "DISABLED" }), []);
  assert.equal(find({}).length, 4);
});
