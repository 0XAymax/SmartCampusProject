"use client";

import Link from "next/link";
import { Button } from "@/components/ui/button";
import { Card, CardContent, CardHeader, CardTitle } from "@/components/ui/card";
import { useCurrentUser } from "@/hooks/use-current-user";
import { useMyClubs } from "@/hooks/use-clubs";

export default function MyClubsPage() {
  const { data: user, isPending: userPending, isError: userError, refetch: refetchUser } = useCurrentUser();
  const clubs = useMyClubs(user?.id ?? "", user?.role === "STUDENT");
  return <main className="flex flex-1 flex-col gap-6 p-6"><div><h2 className="text-display-sm">My clubs</h2><p className="mt-1 text-sm text-muted-foreground">Active clubs you manage.</p></div>
    {userPending ? <p>Loading…</p> : userError ? <div role="alert"><p>Could not load your account.</p><Button variant="outline" onClick={() => refetchUser()}>Retry</Button></div> : user?.role !== "STUDENT" ? <p>Club managers must be students.</p> : clubs.isPending ? <p>Loading clubs…</p> : clubs.isError ? <div role="alert"><p>Could not load clubs.</p><Button variant="outline" onClick={() => clubs.refetch()}>Retry</Button></div> : clubs.data.length === 0 ? <p>You are not assigned to an active club.</p> : <div className="grid gap-4 sm:grid-cols-2">{clubs.data.map(club => <Card key={club.id}><CardHeader><CardTitle>{club.name}</CardTitle></CardHeader><CardContent><Button asChild variant="outline"><Link href="/portal/dashboard/reservations/new">Request a room</Link></Button></CardContent></Card>)}</div>}
  </main>;
}
