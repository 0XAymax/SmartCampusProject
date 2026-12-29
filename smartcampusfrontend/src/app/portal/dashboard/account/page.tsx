"use client";

import { useState } from "react";
import Link from "next/link";
import { signOut } from "next-auth/react";
import { useMutation, useQueryClient } from "@tanstack/react-query";
import { AlertDialog, AlertDialogCancel, AlertDialogContent, AlertDialogDescription, AlertDialogFooter, AlertDialogHeader, AlertDialogTitle } from "@/components/ui/alert-dialog";
import { GraduationCap } from "lucide-react";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from "@/components/ui/card";
import { CYCLE_LABELS, programmeInfo, yearLabel } from "@/lib/students/studies";
import { useCurrentUser } from "@/hooks/use-current-user";
import { userService } from "@/services/user.service";

export default function AccountPage() {
  const { data: user } = useCurrentUser();
  const client = useQueryClient();
  const [open, setOpen] = useState(false);
  const deletion = useMutation({ mutationFn: userService.deleteMe });

  const programme = user?.programme ? programmeInfo(user.programme) : null;

  async function deleteAccount() {
    try {
      await deletion.mutateAsync();
      client.clear();
      await signOut({ callbackUrl: "/sign-in" });
    } catch {
      // The shared mutation handler displays the error; keep the dialog open to retry.
    }
  }

  return <main className="flex flex-1 flex-col gap-6 p-6">
    <div><h2 className="text-display-sm">My account</h2><p className="mt-1 text-sm text-muted-foreground">Your account details and security.</p></div>
    <Card className="max-w-2xl"><CardHeader><CardTitle>Profile</CardTitle><CardDescription>Your account details.</CardDescription></CardHeader><CardContent><dl className="grid gap-4 text-sm sm:grid-cols-2">
      <div><dt className="text-muted-foreground">Name</dt><dd className="mt-1 break-words">{user?.fullName}</dd></div>
      <div><dt className="text-muted-foreground">Email</dt><dd className="mt-1 break-words">{user?.email}</dd></div>
      <div><dt className="text-muted-foreground">Role</dt><dd className="mt-1">{user?.role === "TEACHER" ? "Teacher" : "Student"}{user?.clubManager && " · Club manager"}</dd></div>
      <div className="sm:col-span-2"><dt className="text-muted-foreground">User ID</dt><dd className="mt-1 select-all break-all font-mono">{user?.id}</dd></div>
    </dl></CardContent></Card>
    {user?.role === "STUDENT" && <Card className="max-w-2xl"><CardHeader><CardTitle>Studies</CardTitle><CardDescription>Set by the administration. Contact them if something is wrong.</CardDescription></CardHeader><CardContent className="space-y-5 text-sm">
      {programme && user.studyYear ? <div className="flex items-center gap-4 rounded-xl border bg-muted/50 p-4"><GraduationCap aria-hidden="true" className="size-8 shrink-0 text-clay" strokeWidth={1.4} /><div><p className="font-heading text-xl font-medium">{programme.name}</p><p className="mt-0.5 text-muted-foreground">{programme.code} · {yearLabel(programme.code, user.studyYear)}</p></div></div> : <p className="text-muted-foreground">Your programme has not been set yet.</p>}
      <dl className="grid gap-4 sm:grid-cols-2">
        {programme && <div><dt className="text-muted-foreground">Cycle</dt><dd className="mt-1">{CYCLE_LABELS[programme.cycle]}</dd></div>}
        {programme?.department && <div><dt className="text-muted-foreground">Department</dt><dd className="mt-1">{programme.department}</dd></div>}
        <div><dt className="text-muted-foreground">Massar code</dt><dd className="mt-1 tabular-nums">{user.massarCode ?? "Not set"}</dd></div>
      </dl></CardContent></Card>}
    <Card className="max-w-2xl"><CardHeader><CardTitle>Security</CardTitle><CardDescription>Update your password or delete your account.</CardDescription></CardHeader><CardContent className="flex flex-wrap gap-3"><Button asChild variant="outline"><Link href="/change-password">Change password</Link></Button><Button variant="destructive" onClick={() => setOpen(true)}>Delete account</Button></CardContent></Card>
    <AlertDialog open={open} onOpenChange={value => { if (!deletion.isPending) setOpen(value); }}><AlertDialogContent><AlertDialogHeader><AlertDialogTitle>Delete your account?</AlertDialogTitle><AlertDialogDescription>Your account, reservations you organized, and your invitations will be deleted. This cannot be undone.</AlertDialogDescription></AlertDialogHeader><AlertDialogFooter><AlertDialogCancel disabled={deletion.isPending}>Keep account</AlertDialogCancel><Button variant="destructive" disabled={deletion.isPending} onClick={deleteAccount}>{deletion.isPending ? "Deleting…" : "Delete account"}</Button></AlertDialogFooter></AlertDialogContent></AlertDialog>
  </main>;
}
