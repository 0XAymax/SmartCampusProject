import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { test } from "node:test";
import vm from "node:vm";
import ts from "typescript";

test("the report form validates input and submits the selected classroom and category", () => {
  const state = [];
  let cursor = 0;
  let sent;
  const jsx = (type, props) => ({ type, props: props ?? {} });
  const imports = {
    react: { useState: initial => { const i = cursor++; if (!(i in state)) state[i] = initial; return [state[i], value => { state[i] = value; }]; } },
    "react/jsx-runtime": { jsx, jsxs: jsx }, sonner: { toast: { success() {} } },
    "@/components/ProblemReport/report-list": { ReportList: "ReportList" },
    "@/hooks/use-problem-reports": {
      useProblemClassrooms: () => ({ data: [{ id: "lab", name: "Lab", department: "IT" }] }),
      useProblemReportActions: () => ({ create: { mutate: value => { sent = value; } } }),
    },
    "@/lib/api/client": { ApiError: class ApiError extends Error {} },
    "@/components/ui/button": { Button: "Button" },
    "@/components/ui/card": { Card: "Card", CardContent: "CardContent", CardHeader: "CardHeader", CardTitle: "CardTitle" },
    "@/components/ui/label": { Label: "Label" }, "@/components/ui/native-select": { NativeSelect: "NativeSelect" }, "@/components/ui/textarea": { Textarea: "Textarea" },
  };
  const source = readFileSync(new URL("../src/app/portal/dashboard/problem-reports/page.tsx", import.meta.url), "utf8");
  const compiled = ts.transpileModule(source, { compilerOptions: { module: ts.ModuleKind.CommonJS, jsx: ts.JsxEmit.ReactJSX } }).outputText;
  const exports = {};
  vm.runInNewContext(compiled, { exports, require: name => { if (!(name in imports)) throw Error(name); return imports[name]; } });
  const render = () => { cursor = 0; return exports.default(); };
  function find(node, predicate) {
    if (!node || typeof node !== "object") return;
    if (predicate(node)) return node;
    for (const child of [node.props?.children].flat(Infinity)) { const result = find(child, predicate); if (result) return result; }
  }
  const change = (id, value) => find(render(), node => node.props.id === id).props.onChange({ target: { value } });
  const submit = () => find(render(), node => node.type === "form").props.onSubmit({ preventDefault() {} });
  submit();
  assert.equal(sent, undefined);
  assert.ok(find(render(), node => node.props.role === "alert"));
  change("report-room", "lab"); change("report-category", "NETWORK"); change("report-description", "  Wi-Fi down  ");
  submit();
  assert.equal(sent.classroomId, "lab");
  assert.equal(sent.category, "NETWORK");
  assert.equal(sent.description, "Wi-Fi down");
});
