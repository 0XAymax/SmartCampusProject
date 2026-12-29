import assert from "node:assert/strict";
import { readFileSync } from "node:fs";
import { test } from "node:test";
import vm from "node:vm";
import ts from "typescript";

function load(file, imports = {}) {
  const source = readFileSync(new URL(`../${file}`, import.meta.url), "utf8");
  const compiled = ts.transpileModule(source, { compilerOptions: { module: ts.ModuleKind.CommonJS, jsx: ts.JsxEmit.ReactJSX } }).outputText;
  const exports = {};
  vm.runInNewContext(compiled, { exports, require: name => {
    if (!(name in imports)) throw new Error(`Unexpected import: ${name}`);
    return imports[name];
  }, Date, Map });
  return exports;
}
const { availabilityWindow } = load("src/lib/reservations/availability.ts");
const now = Date.parse("2030-01-01T00:00:00Z");
test("availability accepts role duration boundaries and normalizes offsets", () => {
  const result = availabilityWindow("2030-01-02T10:00:00+02:00", "2030-01-02T12:00:00+02:00", 2, now);
  assert.equal(result.kind, "ready");
  assert.equal(result.startTime, "2030-01-02T08:00:00.000Z");
  assert.equal(result.endTime, "2030-01-02T10:00:00.000Z");
  assert.equal(availabilityWindow("2030-01-02T10:00Z", "2030-01-02T14:00Z", 4, now).kind, "ready");
});
test("invalid intervals never produce a search window", () => {
  for (const [start, end] of [
    ["", "2030-01-02T12:00Z"], ["invalid", "2030-01-02T12:00Z"],
    ["2029-12-31T10:00Z", "2030-01-02T12:00Z"],
    ["2030-01-02T10:00Z", "2030-01-02T10:00Z"],
    ["2030-01-02T10:00Z", "2030-01-02T09:00Z"],
    ["2030-01-02T10:00:01Z", "2030-01-02T12:00Z"],
    ["2030-01-02T10:00Z", "2030-01-02T12:01Z"],
  ]) assert.notEqual(availabilityWindow(start, end, 2, now).kind, "ready");
});

test("changing time clears the room; loading and failed availability prevent submission", async () => {
  const state = [];
  let cursor = 0;
  let submissions = 0;
  let lastSubmission;
  let requestedWindow;
  const room = { id: "room-1", name: "Room", department: "IT", type: "REGULAR", capacity: 10, equipment: ["PROJECTOR"] };
  const classrooms = { data: [room], isSuccess: true, isFetching: false, isError: false };
  const jsx = (type, props) => ({ type, props: props ?? {} });
  class ApiError extends Error {}
  const imports = {
    react: { useMemo: fn => fn(), useState: initial => { const index = cursor++; if (!(index in state)) state[index] = initial; return [state[index], value => { state[index] = typeof value === "function" ? value(state[index]) : value; }]; } },
    "react/jsx-runtime": { jsx, jsxs: jsx },
    "next/link": { default: "Link" }, "next/navigation": { useRouter: () => ({ push() {} }) },
    "lucide-react": { ArrowLeft: "ArrowLeft", ChevronDown: "ChevronDown", X: "X" },
    "@/components/Reservation/classroom-details": { ClassroomDetails: "ClassroomDetails" },
    "@/components/Reservation/group-attendee-picker": { GroupAttendeePicker: "GroupAttendeePicker" },
    "@/hooks/use-current-user": { useCurrentUser: () => ({ data: { id: "user", role: "STUDENT" } }) },
    "@/hooks/use-clubs": { useMyClubs: () => ({ data: [{ id: "club-1", name: "Chess" }] }) },
    "@/hooks/use-current-time": { useCurrentTime: () => now },
    "@/hooks/use-personal-reservations": {
      usePersonalActions: () => ({ create: { mutateAsync: async value => { submissions++; lastSubmission = value; return { id: "reservation" }; } } }),
      useReservationOptions: (...args) => { requestedWindow = args; return { classrooms, attendees: { data: [] } }; },
    },
    "@/lib/api/client": { ApiError },
    "@/lib/reservations/availability": { availabilityWindow },
    "@/lib/types/classroom.types": { CLASSROOM_TYPE_LABELS: { REGULAR: "Regular" }, CLASSROOM_EQUIPMENT_LABELS: { PROJECTOR: "Projector" } },
  };
  for (const [file, names] of Object.entries({ button: ["Button"], card: ["Card", "CardContent", "CardDescription", "CardHeader", "CardTitle"], checkbox: ["Checkbox"], input: ["Input"], label: ["Label"], popover: ["Popover", "PopoverContent", "PopoverTrigger"], select: ["Select", "SelectContent", "SelectItem", "SelectTrigger", "SelectValue"], textarea: ["Textarea"] })) {
    imports[`@/components/ui/${file}`] = Object.fromEntries(names.map(name => [name, name]));
  }
  const Page = load("src/app/portal/dashboard/reservations/new/page.tsx", imports).default;
  function render() { cursor = 0; return Page(); }
  function find(node, predicate) {
    if (!node || typeof node !== "object") return;
    if (predicate(node)) return node;
    for (const child of [node.props?.children].flat(Infinity)) { const found = find(child, predicate); if (found) return found; }
  }
  function input(id, value) { find(render(), n => n.props.id === id).props.onChange({ target: { value } }); }
  input("start", "2030-01-02T10:00"); input("end", "2030-01-02T11:00"); input("title", "Study");
  find(render(), n => n.type === "Select").props.onValueChange(room.id);
  assert.equal(find(render(), n => n.type === "Select").props.value, room.id);
  assert.equal(find(render(), n => n.type === "ClassroomDetails").props.classroom, room);
  input("end", "2030-01-02T12:00");
  assert.equal(find(render(), n => n.type === "Select").props.value, "");
  assert.equal(find(render(), n => n.type === "ClassroomDetails"), undefined);
  assert.equal(requestedWindow[2], new Date("2030-01-02T12:00").toISOString());
  find(render(), n => n.type === "Select").props.onValueChange(room.id);
  for (const mode of ["loading", "failed"]) {
    classrooms.isFetching = mode === "loading"; classrooms.isSuccess = mode !== "failed"; classrooms.isError = mode === "failed";
    const tree = render();
    assert.equal(find(tree, n => n.props.type === "submit").props.disabled, true);
    await find(tree, n => n.type === "form").props.onSubmit({ preventDefault() {} });
    assert.equal(submissions, 0);
  }
  classrooms.isFetching = false; classrooms.isSuccess = true; classrooms.isError = false;
  await find(render(), n => n.type === "form").props.onSubmit({ preventDefault() {} });
  assert.equal(submissions, 1);
  find(render(), n => n.type === "Select" && find(n, child => child.props.id === "reservation-type")).props.onValueChange("CLUB_MEETING");
  await find(render(), n => n.type === "form").props.onSubmit({ preventDefault() {} });
  assert.equal(submissions, 1);
  find(render(), n => n.type === "Select" && find(n, child => child.props.id === "club")).props.onValueChange("club-1");
  await find(render(), n => n.type === "form").props.onSubmit({ preventDefault() {} });
  assert.equal(submissions, 2);
  assert.equal(lastSubmission.clubId, "club-1");
});

test("administrator move validates dates and sends the selected room and local times", () => {
  const state = [];
  let cursor = 0;
  let submitted;
  const jsx = (type, props) => ({ type, props: props ?? {} });
  const reservation = { id: "reservation", classroomId: "room-1", startTime: "2099-01-02T10:00:00Z", endTime: "2099-01-02T11:00:00Z" };
  class ApiError extends Error {}
  const imports = {
    react: { useState: initial => { const i = cursor++; if (!(i in state)) state[i] = typeof initial === "function" ? initial() : initial; return [state[i], value => { state[i] = typeof value === "function" ? value(state[i]) : value; }]; } },
    "react/jsx-runtime": { jsx, jsxs: jsx },
    sonner: { toast: { success() {} } },
    "@/hooks/use-classrooms": { useClassrooms: () => ({ data: [{ id: "room-1", name: "One", department: "IT", type: "REGULAR", capacity: 10 }, { id: "room-2", name: "Two", department: "IT", type: "REGULAR", capacity: 10 }] }) },
    "@/hooks/use-reservations": { useMoveReservation: () => ({ mutate: (value, callbacks) => { submitted = value; callbacks.onSuccess(); } }) },
    "@/lib/api/client": { ApiError },
    "@/lib/reservations/availability": { availabilityWindow },
    "@/lib/types/classroom.types": { CLASSROOM_TYPE_LABELS: { REGULAR: "Regular" } },
  };
  for (const [file, names] of Object.entries({ button: ["Button"], dialog: ["Dialog", "DialogContent", "DialogDescription", "DialogFooter", "DialogHeader", "DialogTitle"], input: ["Input"], label: ["Label"], select: ["Select", "SelectContent", "SelectItem", "SelectTrigger", "SelectValue"] })) {
    imports[`@/components/ui/${file}`] = Object.fromEntries(names.map(name => [name, name]));
  }
  const Component = load("src/components/Reservation/move-reservation-dialog.tsx", imports).MoveReservationDialog;
  function render() { cursor = 0; return Component({ reservation, onClose() {} }); }
  function find(node, predicate) {
    if (!node || typeof node !== "object") return;
    if (predicate(node)) return node;
    for (const child of [node.props?.children].flat(Infinity)) { const result = find(child, predicate); if (result) return result; }
  }
  find(render(), n => n.props.id === "move-end").props.onChange({ target: { value: "2099-01-01T10:00" } });
  find(render(), n => n.type === "form").props.onSubmit({ preventDefault() {} });
  assert.equal(submitted, undefined);
  assert.ok(find(render(), n => n.props.role === "alert"));
  find(render(), n => n.props.id === "move-end").props.onChange({ target: { value: "2099-01-02T13:00" } });
  find(render(), n => n.type === "Select").props.onValueChange("room-2");
  find(render(), n => n.type === "form").props.onSubmit({ preventDefault() {} });
  assert.equal(submitted.classroomId, "room-2");
  assert.equal(submitted.startTime, reservation.startTime.replace("Z", ".000Z"));
  assert.equal(submitted.endTime, new Date("2099-01-02T13:00").toISOString());
});

test("notification inbox links to the right dashboard and marks notifications read", () => {
  let marked;
  let markedAll = 0;
  const state = [];
  let cursor = 0;
  const jsx = (type, props) => ({ type, props: props ?? {} });
  const inbox = { data: { items: [{ id: "n1", reservationId: "r1", title: "Reservation moved", body: "Details", read: false, createdAt: "2099-01-01T10:00:00Z" }], hasNext: true, unreadCount: 1 } };
  const imports = {
    react: { useState: initial => { const i = cursor++; if (!(i in state)) state[i] = initial; return [state[i], value => { state[i] = value; }]; } },
    "react/jsx-runtime": { jsx, jsxs: jsx },
    "next/link": { default: "Link" },
    "@/components/ui/badge": { Badge: "Badge" },
    "@/components/ui/button": { Button: "Button" },
    "@/components/Reservation/reservation-display": { formatReservationDate: value => value },
    "@/hooks/use-current-user": { useCurrentUser: () => ({ data: { id: "user-1" } }) },
    "@/hooks/use-notifications": { useNotifications: () => inbox, useNotificationActions: () => ({ markRead: { mutate: id => { marked = id; } }, markAllRead: { mutate: () => { markedAll++; } } }) },
  };
  const Component = load("src/components/Notification/notification-inbox.tsx", imports).NotificationInbox;
  const render = audience => { cursor = 0; return Component({ audience }); };
  function find(node, predicate) {
    if (!node || typeof node !== "object") return;
    if (predicate(node)) return node;
    for (const child of [node.props?.children].flat(Infinity)) { const result = find(child, predicate); if (result) return result; }
  }
  const member = render("member");
  assert.equal(find(member, n => n.type === "Link").props.href, "/portal/dashboard/reservations/r1");
  find(member, n => n.type === "Button" && n.props.children === "Mark as read").props.onClick();
  assert.equal(marked, "n1");
  find(member, n => n.type === "Button" && n.props.children === "Mark all as read").props.onClick();
  assert.equal(markedAll, 1);
  assert.equal(find(render("admin"), n => n.type === "Link").props.href, "/admin/dashboard/reservations/r1");
  inbox.data.items[0].reservationId = null;
  assert.equal(find(render("member"), n => n.type === "Link"), undefined);
});

test("classroom outage form checks dates, sends local times, and requires confirmation to remove", () => {
  const state = [];
  let cursor = 0;
  let created;
  let removed;
  const jsx = (type, props) => ({ type, props: props ?? {} });
  class ApiError extends Error {}
  const imports = {
    react: { useState: initial => { const i = cursor++; if (!(i in state)) state[i] = initial; return [state[i], value => { state[i] = value; }]; } },
    "react/jsx-runtime": { jsx, jsxs: jsx },
    "@/components/ui/button": { Button: "Button" },
    "@/components/ui/dialog": { Dialog: "Dialog", DialogContent: "DialogContent", DialogDescription: "DialogDescription", DialogHeader: "DialogHeader", DialogTitle: "DialogTitle" },
    "@/components/ui/input": { Input: "Input" },
    "@/components/ui/label": { Label: "Label" },
    "@/components/ui/textarea": { Textarea: "Textarea" },
    "@/components/Reservation/reservation-display": { formatReservationDate: value => value },
    "@/hooks/use-current-time": { useCurrentTime: () => Date.now() },
    "@/lib/api/client": { ApiError },
    "@/hooks/use-outages": {
      useOutages: () => ({ data: [{ id: "outage-1", reason: "Repair", startTime: "2099-01-01T10:00Z", endTime: "2099-01-01T11:00Z" }] }),
      useOutageActions: () => ({ create: { mutate: value => { created = value; } }, remove: { mutate: value => { removed = value; } } }),
    },
  };
  const Component = load("src/components/Classroom/outages-dialog.tsx", imports).OutagesDialog;
  function render() { cursor = 0; return Component({ classroom: { id: "room-1", name: "Room" }, onClose() {} }); }
  function find(node, predicate) {
    if (!node || typeof node !== "object") return;
    if (predicate(node)) return node;
    for (const child of [node.props?.children].flat(Infinity)) { const result = find(child, predicate); if (result) return result; }
  }
  const change = (id, value) => find(render(), node => node.props.id === id).props.onChange({ target: { value } });
  change("outage-start", "2099-01-02T10:00"); change("outage-end", "2099-01-02T09:00"); change("outage-reason", " Repairs ");
  find(render(), node => node.type === "form").props.onSubmit({ preventDefault() {} });
  assert.equal(created, undefined);
  change("outage-end", "2099-01-02T11:00");
  find(render(), node => node.type === "form").props.onSubmit({ preventDefault() {} });
  assert.equal(created.reason, "Repairs");
  assert.equal(created.startTime, new Date("2099-01-02T10:00").toISOString());
  assert.equal(created.endTime, new Date("2099-01-02T11:00").toISOString());
  find(render(), node => node.type === "Button" && node.props.children === "Remove").props.onClick();
  assert.equal(removed, undefined);
  find(render(), node => node.type === "Button" && node.props.children === "Remove outage").props.onClick();
  assert.equal(removed, "outage-1");
});
