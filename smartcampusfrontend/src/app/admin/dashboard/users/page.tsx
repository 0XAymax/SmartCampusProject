"use client";

import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { Plus } from "lucide-react";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import type { CreateUserRequest, ManagedRole } from "@/lib/types/user.types";
import { userService } from "@/services/user.service";

const initialForm: CreateUserRequest = { fullName: "", email: "", temporaryPassword: "", role: "STUDENT" };

export default function UsersPage() {
  const queryClient = useQueryClient();
  const [open, setOpen] = useState(false);
  const [form, setForm] = useState(initialForm);
  const users = useQuery({ queryKey: ["users"], queryFn: userService.list });
  const refresh = () => queryClient.invalidateQueries({ queryKey: ["users"] });
  const create = useMutation({ mutationFn: userService.create, onSuccess: () => { refresh(); setOpen(false); setForm(initialForm); toast.success("Account created. Share the temporary password with the user."); } });
  const role = useMutation({ mutationFn: ({ id, value }: { id: string; value: ManagedRole }) => userService.setRole(id, value), onSuccess: () => { refresh(); toast.success("Role updated"); }, onError: error => toast.error(error instanceof Error ? error.message : "Could not update role") });
  const status = useMutation({ mutationFn: ({ id, enabled }: { id: string; enabled: boolean }) => userService.setEnabled(id, enabled), onSuccess: () => { refresh(); toast.success("Account status updated"); } });

  function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!form.fullName.trim()) return;
    create.mutate({ ...form, fullName: form.fullName.trim(), email: form.email.trim() });
  }

  return <div className="flex flex-1 flex-col gap-6 p-6">
    <div className="flex flex-wrap items-center justify-between gap-4">
      <div><h2 className="text-display-sm">Users</h2><p className="mt-1 text-sm text-muted-foreground">Create and manage student and teacher accounts.</p></div>
      <Button onClick={() => setOpen(true)}><Plus className="size-4" /> Add user</Button>
    </div>
    {users.isPending ? <p>Loading users…</p> : users.isError ? <div className="space-y-3"><p>Could not load users.</p><Button variant="outline" onClick={() => users.refetch()}>Try again</Button></div> : <div className="rounded-xl border"><Table>
      <TableHeader><TableRow><TableHead>Name</TableHead><TableHead>Email</TableHead><TableHead>Role</TableHead><TableHead>Status</TableHead><TableHead>Password</TableHead><TableHead>Actions</TableHead></TableRow></TableHeader>
      <TableBody>{users.data.length === 0 ? <TableRow><TableCell colSpan={6}>No users found.</TableCell></TableRow> : users.data.map(user => {
        const manageable = user.role === "STUDENT" || user.role === "TEACHER" || user.role === "PENDING";
        return <TableRow key={user.id}>
          <TableCell className="font-medium">{user.fullName}{user.clubManager && <span className="ml-2 text-xs font-normal text-muted-foreground">Club manager</span>}</TableCell>
          <TableCell className="text-muted-foreground">{user.email}</TableCell>
          <TableCell>{manageable ? <Select value={user.role} disabled={role.isPending} onValueChange={value => role.mutate({ id: user.id, value: value as ManagedRole })}><SelectTrigger aria-label={`Role for ${user.fullName}`}><SelectValue /></SelectTrigger><SelectContent>{user.role === "PENDING" && <SelectItem value="PENDING" disabled>Pending</SelectItem>}<SelectItem value="STUDENT">Student</SelectItem><SelectItem value="TEACHER">Teacher</SelectItem></SelectContent></Select> : user.role === "SUPERADMIN" ? "Superadmin" : "Administrator"}</TableCell>
          <TableCell><Badge variant={user.enabled ? "success" : "outline"}>{user.enabled ? "Enabled" : "Disabled"}</Badge></TableCell>
          <TableCell className="text-muted-foreground">{user.mustChangePassword ? "Change required" : "Set"}</TableCell>
          <TableCell>{manageable && <Button variant="outline" size="sm" disabled={status.isPending} onClick={() => status.mutate({ id: user.id, enabled: !user.enabled })}>{user.enabled ? "Disable" : "Enable"}</Button>}</TableCell>
        </TableRow>;
      })}</TableBody>
    </Table></div>}
    <Dialog open={open} onOpenChange={value => { setOpen(value); if (!value) setForm(initialForm); }}>
      <DialogContent><DialogHeader><DialogTitle>Add user</DialogTitle><DialogDescription>Create a student or teacher account. The user must change the temporary password after signing in.</DialogDescription></DialogHeader>
        <form onSubmit={submit} className="space-y-4">
          <div className="space-y-1.5"><Label htmlFor="fullName">Full name</Label><Input id="fullName" required maxLength={100} value={form.fullName} onChange={e => setForm({ ...form, fullName: e.target.value })} /></div>
          <div className="space-y-1.5"><Label htmlFor="email">Email</Label><Input id="email" type="email" required maxLength={255} value={form.email} onChange={e => setForm({ ...form, email: e.target.value })} /></div>
          <div className="space-y-1.5"><Label htmlFor="temporaryPassword">Temporary password</Label><Input id="temporaryPassword" type="password" autoComplete="new-password" required minLength={8} maxLength={72} value={form.temporaryPassword} onChange={e => setForm({ ...form, temporaryPassword: e.target.value })} /><p className="text-xs text-muted-foreground">Use 8 to 72 characters and share it with the user.</p></div>
          <div className="space-y-1.5"><Label htmlFor="role">Role</Label><Select value={form.role} onValueChange={value => setForm({ ...form, role: value as ManagedRole })}><SelectTrigger id="role" className="w-full"><SelectValue /></SelectTrigger><SelectContent><SelectItem value="STUDENT">Student</SelectItem><SelectItem value="TEACHER">Teacher</SelectItem></SelectContent></Select></div>
          <Button type="submit" className="w-full" disabled={create.isPending}>{create.isPending ? "Creating…" : "Create account"}</Button>
        </form>
      </DialogContent>
    </Dialog>
  </div>;
}
