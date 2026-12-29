"use client";

import { useMemo, useState } from "react";
import Link from "next/link";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus, TriangleAlert, Upload } from "lucide-react";
import { toast } from "sonner";
import { ChoiceGroup } from "@/components/Student/choice-group";
import { EditStudentDialog } from "@/components/Student/edit-student-dialog";
import { StudiesFields, completeStudies, emptyStudies } from "@/components/Student/studies-fields";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { NativeSelect } from "@/components/ui/native-select";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { PROGRAMMES, programmeInfo, YEAR_LABELS, yearLabel, CYCLE_LABELS } from "@/lib/students/studies";
import type { CreateUserRequest, ManagedRole, User } from "@/lib/types/user.types";
import { emptyUserFilter, filterUsers, needsStudies, type UserFilter } from "@/lib/students/user-filter";
import { userService } from "@/services/user.service";

const PAGE_SIZE = 25;
const ROLES: { value: ManagedRole; label: string }[] = [{ value: "STUDENT", label: "Student" }, { value: "TEACHER", label: "Teacher" }];
const initialForm: CreateUserRequest = { fullName: "", email: "", temporaryPassword: "", role: "STUDENT" };

function ProgrammeCell({ user }: { user: User }) {
  if (user.role !== "STUDENT") return <span className="text-muted-foreground">–</span>;
  if (!user.programme || !user.studyYear) return <Badge variant="warning">Not set</Badge>;
  const { cycle } = programmeInfo(user.programme);
  const year = yearLabel(user.programme, user.studyYear);
  return <><span className="font-medium">{cycle === "PREPARATORY" ? year : user.programme}</span>
    <span className="block text-xs text-muted-foreground">{cycle === "PREPARATORY" ? "Preparatory cycle" : cycle === "ENGINEERING" ? year : `${CYCLE_LABELS[cycle]}, ${year}`}</span></>;
}

function StatusBadge({ user }: { user: User }) {
  if (user.enrolment === "EXPELLED") return <Badge variant="destructive">Expelled</Badge>;
  if (user.enrolment === "GRADUATED") return <Badge variant="secondary">Graduated</Badge>;
  return <Badge variant={user.enabled ? "success" : "outline"}>{user.enabled ? "Enabled" : "Disabled"}</Badge>;
}

export default function UsersPage() {
  const queryClient = useQueryClient();
  const [open, setOpen] = useState(false);
  const [form, setForm] = useState(initialForm);
  const [studies, setStudies] = useState(emptyStudies);
  const [editing, setEditing] = useState<User | null>(null);
  const [filter, setFilter] = useState(emptyUserFilter);
  const [page, setPage] = useState(0);
  const users = useQuery({ queryKey: ["users"], queryFn: userService.list });
  const refresh = () => queryClient.invalidateQueries({ queryKey: ["users"] });
  const create = useMutation({ mutationFn: userService.create, onSuccess: () => { refresh(); changeOpen(false); toast.success("Account created. Share the temporary password with the user."); } });
  const role = useMutation({ mutationFn: ({ id, value }: { id: string; value: ManagedRole }) => userService.setRole(id, value), onSuccess: () => { refresh(); toast.success("Role updated"); }, onError: error => toast.error(error instanceof Error ? error.message : "Could not update role") });
  const status = useMutation({ mutationFn: ({ id, enabled }: { id: string; enabled: boolean }) => userService.setEnabled(id, enabled), onSuccess: () => { refresh(); toast.success("Account status updated"); } });

  const found = useMemo(() => filterUsers(users.data ?? [], filter), [users.data, filter]);
  const withoutStudies = users.data?.filter(needsStudies).length ?? 0;
  // The list can become shorter than the current page after a change.
  const currentPage = Math.min(page, Math.max(0, Math.ceil(found.length / PAGE_SIZE) - 1));
  const visible = found.slice(currentPage * PAGE_SIZE, (currentPage + 1) * PAGE_SIZE);
  const newStudies = form.role === "STUDENT" ? completeStudies(studies) : null;

  function changeFilter(change: Partial<UserFilter>) {
    setFilter((current) => ({ ...current, ...change }));
    setPage(0);
  }

  function changeOpen(value: boolean) {
    setOpen(value);
    if (!value) { setForm(initialForm); setStudies(emptyStudies); }
  }

  function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!form.fullName.trim() || (form.role === "STUDENT" && !newStudies)) return;
    create.mutate({ ...form, fullName: form.fullName.trim(), email: form.email.trim(), ...newStudies });
  }

  return <div className="flex flex-1 flex-col gap-6 p-6">
    <div className="flex flex-wrap items-center justify-between gap-4">
      <div><h2 className="text-display-sm">Users</h2><p className="mt-1 text-sm text-muted-foreground">Create and manage student and teacher accounts.</p></div>
      <div className="flex flex-wrap gap-2"><Button asChild variant="outline"><Link href="/admin/dashboard/users/import"><Upload className="size-4" /> Update from file</Link></Button><Button onClick={() => setOpen(true)}><Plus className="size-4" /> Add user</Button></div>
    </div>
    {users.isPending ? <p>Loading users…</p> : users.isError ? <div className="space-y-3"><p>Could not load users.</p><Button variant="outline" onClick={() => users.refetch()}>Try again</Button></div> : <>
      <div className="grid gap-3 sm:grid-cols-2 lg:grid-cols-[minmax(0,2fr)_repeat(4,minmax(0,1fr))]">
        <div className="space-y-1.5"><Label htmlFor="user-search" className="text-xs text-muted-foreground">Search</Label><Input id="user-search" type="search" placeholder="Name, email or Massar code" value={filter.search} onChange={e => changeFilter({ search: e.target.value })} /></div>
        <div className="space-y-1.5"><Label htmlFor="user-programme" className="text-xs text-muted-foreground">Programme</Label><NativeSelect id="user-programme" value={filter.programme} onChange={e => changeFilter({ programme: e.target.value as UserFilter["programme"] })}><option value="">All programmes</option>{PROGRAMMES.map(({ code, name }) => <option key={code} value={code}>{code} · {name}</option>)}<option value="NONE">Not set</option></NativeSelect></div>
        <div className="space-y-1.5"><Label htmlFor="user-year" className="text-xs text-muted-foreground">Year</Label><NativeSelect id="user-year" value={filter.year} onChange={e => changeFilter({ year: e.target.value })}><option value="">All years</option>{YEAR_LABELS.map((label, index) => <option key={label} value={index + 1}>{label}</option>)}</NativeSelect></div>
        <div className="space-y-1.5"><Label htmlFor="user-role" className="text-xs text-muted-foreground">Role</Label><NativeSelect id="user-role" value={filter.role} onChange={e => changeFilter({ role: e.target.value as UserFilter["role"] })}><option value="">All roles</option><option value="STUDENT">Student</option><option value="TEACHER">Teacher</option><option value="ADMINISTRATOR">Administrator</option><option value="SUPERADMIN">Superadmin</option></NativeSelect></div>
        <div className="space-y-1.5"><Label htmlFor="user-status" className="text-xs text-muted-foreground">Status</Label><NativeSelect id="user-status" value={filter.status} onChange={e => changeFilter({ status: e.target.value as UserFilter["status"] })}><option value="">All statuses</option><option value="ENABLED">Enabled</option><option value="DISABLED">Disabled</option><option value="GRADUATED">Graduated</option><option value="EXPELLED">Expelled</option></NativeSelect></div>
      </div>
      {withoutStudies > 0 && filter.programme !== "NONE" && <div className="flex flex-wrap items-center gap-3 rounded-xl border border-warning/40 bg-warning-muted/50 px-4 py-3 text-sm"><TriangleAlert aria-hidden="true" className="size-4 shrink-0 text-warning" /><p className="min-w-0 flex-1"><span className="font-medium">{withoutStudies === 1 ? "1 student has" : `${withoutStudies} students have`} no programme yet.</span> Set it to complete the account.</p><Button variant="outline" size="sm" onClick={() => { setFilter({ ...emptyUserFilter, programme: "NONE" }); setPage(0); }}>Show</Button></div>}
      <div className="rounded-xl border"><Table>
        <TableHeader><TableRow><TableHead>Name and email</TableHead><TableHead>Massar code</TableHead><TableHead>Role</TableHead><TableHead>Programme</TableHead><TableHead>Status</TableHead><TableHead>Actions</TableHead></TableRow></TableHeader>
        <TableBody>{visible.length === 0 ? <TableRow><TableCell colSpan={6}>No users found.</TableCell></TableRow> : visible.map(user => {
          const manageable = user.role === "STUDENT" || user.role === "TEACHER" || user.role === "PENDING";
          const left = user.enrolment === "EXPELLED" || user.enrolment === "GRADUATED";
          return <TableRow key={user.id}>
            <TableCell><span className="font-medium">{user.fullName}</span>{user.clubManager && <span className="ml-2 text-xs text-muted-foreground">Club manager</span>}<span className="block text-xs text-muted-foreground">{user.email}</span></TableCell>
            <TableCell className="text-muted-foreground tabular-nums">{user.massarCode ?? "–"}</TableCell>
            <TableCell>{manageable ? <Select value={user.role} disabled={role.isPending || left} onValueChange={value => role.mutate({ id: user.id, value: value as ManagedRole })}><SelectTrigger aria-label={`Role for ${user.fullName}`}><SelectValue /></SelectTrigger><SelectContent>{user.role === "PENDING" && <SelectItem value="PENDING" disabled>Pending</SelectItem>}<SelectItem value="STUDENT">Student</SelectItem><SelectItem value="TEACHER">Teacher</SelectItem></SelectContent></Select> : user.role === "SUPERADMIN" ? "Superadmin" : "Administrator"}</TableCell>
            <TableCell><ProgrammeCell user={user} /></TableCell>
            <TableCell><StatusBadge user={user} />{user.mustChangePassword && !left && <span className="mt-1 block text-xs text-muted-foreground">Temporary password</span>}</TableCell>
            <TableCell><div className="flex gap-2">{user.role === "STUDENT" && <Button variant="outline" size="sm" aria-label={`Edit ${user.fullName}`} onClick={() => setEditing(user)}>Edit</Button>}{manageable && !left && <Button variant="outline" size="sm" disabled={status.isPending} onClick={() => status.mutate({ id: user.id, enabled: !user.enabled })}>{user.enabled ? "Disable" : "Enable"}</Button>}</div></TableCell>
          </TableRow>;
        })}</TableBody>
      </Table></div>
      <div className="flex flex-wrap items-center justify-between gap-3 text-sm"><p role="status" className="text-muted-foreground tabular-nums">{found.length ? `Showing ${currentPage * PAGE_SIZE + 1}–${currentPage * PAGE_SIZE + visible.length} of ${found.length} users` : "0 users"}</p>
        {found.length > PAGE_SIZE && <div className="flex gap-2"><Button variant="outline" size="sm" disabled={currentPage === 0} onClick={() => setPage(currentPage - 1)}>Previous</Button><Button variant="outline" size="sm" disabled={(currentPage + 1) * PAGE_SIZE >= found.length} onClick={() => setPage(currentPage + 1)}>Next</Button></div>}</div>
    </>}
    {editing && <EditStudentDialog student={editing} onClose={() => setEditing(null)} />}
    <Dialog open={open} onOpenChange={changeOpen}>
      <DialogContent className="max-h-[calc(100dvh-2rem)] overflow-y-auto sm:max-w-lg"><DialogHeader><DialogTitle>Add user</DialogTitle><DialogDescription>Create a student or teacher account. The user must change the temporary password after signing in.</DialogDescription></DialogHeader>
        <form onSubmit={submit} className="space-y-4">
          <div className="space-y-1.5"><Label htmlFor="fullName">Full name</Label><Input id="fullName" required maxLength={100} value={form.fullName} onChange={e => setForm({ ...form, fullName: e.target.value })} /></div>
          <div className="space-y-1.5"><Label htmlFor="email">Email</Label><Input id="email" type="email" required maxLength={255} value={form.email} onChange={e => setForm({ ...form, email: e.target.value })} /></div>
          <div className="space-y-1.5"><Label htmlFor="temporaryPassword">Temporary password</Label><Input id="temporaryPassword" type="password" autoComplete="new-password" required minLength={8} maxLength={72} value={form.temporaryPassword} onChange={e => setForm({ ...form, temporaryPassword: e.target.value })} /><p className="text-xs text-muted-foreground">Use 8 to 72 characters and share it with the user.</p></div>
          <ChoiceGroup label="Role" options={ROLES} value={form.role} onChange={value => setForm({ ...form, role: value })} />
          {form.role === "STUDENT" && <StudiesFields value={studies} onChange={setStudies} />}
          <Button type="submit" className="w-full" disabled={create.isPending || (form.role === "STUDENT" && !newStudies)}>{create.isPending ? "Creating…" : "Create account"}</Button>
        </form>
      </DialogContent>
    </Dialog>
  </div>;
}
