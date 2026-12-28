"use client";

import { useState } from "react";
import { useMutation, useQuery, useQueryClient } from "@tanstack/react-query";
import { toast } from "sonner";
import { Badge } from "@/components/ui/badge";
import { Button } from "@/components/ui/button";
import { Dialog, DialogContent, DialogDescription, DialogHeader, DialogTitle } from "@/components/ui/dialog";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from "@/components/ui/select";
import { Table, TableBody, TableCell, TableHead, TableHeader, TableRow } from "@/components/ui/table";
import { clubService, type Club, type ClubInput } from "@/services/club.service";
import { userService } from "@/services/user.service";
import { ApiError } from "@/lib/api/client";

const empty: ClubInput = { name: "", managerId: null, active: true };

export default function ClubsPage() {
  const client = useQueryClient();
  const clubs = useQuery({ queryKey: ["clubs", "admin"], queryFn: clubService.list });
  const users = useQuery({ queryKey: ["users"], queryFn: userService.list });
  const [open, setOpen] = useState(false);
  const [editing, setEditing] = useState<Club | null>(null);
  const [form, setForm] = useState<ClubInput>(empty);
  const [error, setError] = useState("");
  const save = useMutation({
    mutationFn: (input: ClubInput) => editing ? clubService.update(editing.id, input) : clubService.create(input),
    onSuccess: () => {
      client.invalidateQueries({ queryKey: ["clubs"] });
      client.invalidateQueries({ queryKey: ["users"] });
      client.invalidateQueries({ queryKey: ["current-user"] });
      setOpen(false); toast.success("Club saved");
    },
    onError: failure => setError(failure instanceof ApiError ? failure.userMessage : "Could not save the club."),
  });
  function show(club: Club | null) {
    setEditing(club); setForm(club ? { name: club.name, managerId: club.managerId, active: club.active } : empty);
    setError(""); setOpen(true);
  }
  const eligible = users.data?.filter(user => user.role === "STUDENT" && (user.enabled || user.id === editing?.managerId)) ?? [];
  return <main className="flex flex-1 flex-col gap-6 p-6">
    <div className="flex flex-wrap items-center justify-between gap-4"><div><h2 className="text-display-sm">Clubs</h2><p className="mt-1 text-sm text-muted-foreground">Manage clubs and assign student managers.</p></div><Button onClick={() => show(null)}>Add club</Button></div>
    {clubs.isPending ? <p>Loading clubs…</p> : clubs.isError ? <div role="alert"><p>Could not load clubs.</p><Button variant="outline" onClick={() => clubs.refetch()}>Retry</Button></div> : <div className="rounded-xl border"><Table><TableHeader><TableRow><TableHead>Name</TableHead><TableHead>Manager</TableHead><TableHead>Status</TableHead><TableHead>Actions</TableHead></TableRow></TableHeader><TableBody>
      {clubs.data.length ? clubs.data.map(club => <TableRow key={club.id}><TableCell className="font-medium">{club.name}</TableCell><TableCell>{club.managerName ?? "Unassigned"}</TableCell><TableCell><Badge variant={club.active ? "success" : "outline"}>{club.active ? "Active" : "Inactive"}</Badge></TableCell><TableCell><Button variant="outline" size="sm" onClick={() => show(club)}>Edit</Button></TableCell></TableRow>) : <TableRow><TableCell colSpan={4}>No clubs yet.</TableCell></TableRow>}
    </TableBody></Table></div>}
    <Dialog open={open} onOpenChange={value => { if (!save.isPending) setOpen(value); }}><DialogContent><DialogHeader><DialogTitle>{editing ? "Edit club" : "Add club"}</DialogTitle><DialogDescription>Only students can manage clubs. Inactive clubs cannot make new reservations.</DialogDescription></DialogHeader>
      <form className="space-y-4" onSubmit={event => { event.preventDefault(); if (form.name.trim()) save.mutate({ ...form, name: form.name.trim() }); }}>
        <div className="space-y-1.5"><Label htmlFor="club-name">Name</Label><Input id="club-name" required maxLength={100} value={form.name} onChange={event => setForm({ ...form, name: event.target.value })} /></div>
        <div className="space-y-1.5"><Label htmlFor="manager">Student manager</Label><Select value={form.managerId ?? "none"} onValueChange={value => setForm({ ...form, managerId: value === "none" ? null : value })} disabled={users.isPending || users.isError}><SelectTrigger id="manager" className="w-full"><SelectValue /></SelectTrigger><SelectContent><SelectItem value="none">Unassigned</SelectItem>{eligible.map(user => <SelectItem value={user.id} key={user.id}>{user.fullName} · {user.email}{!user.enabled && " · disabled"}</SelectItem>)}</SelectContent></Select>{users.isError && <p role="alert" className="text-sm text-destructive">Could not load students. <Button type="button" variant="outline" size="sm" onClick={() => users.refetch()}>Retry</Button></p>}</div>
        <div className="space-y-1.5"><Label htmlFor="club-status">Status</Label><Select value={form.active ? "active" : "inactive"} onValueChange={value => setForm({ ...form, active: value === "active" })}><SelectTrigger id="club-status" className="w-full"><SelectValue /></SelectTrigger><SelectContent><SelectItem value="active">Active</SelectItem><SelectItem value="inactive">Inactive</SelectItem></SelectContent></Select></div>
        {error && <p role="alert" className="text-sm text-destructive">{error}</p>}
        <Button type="submit" disabled={save.isPending || users.isPending || users.isError}>{save.isPending ? "Saving…" : "Save club"}</Button>
      </form>
    </DialogContent></Dialog>
  </main>;
}
