"use client";

import { useState } from "react";
import { useRouter } from "next/navigation";
import { getSession, signOut } from "next-auth/react";
import { useQueryClient } from "@tanstack/react-query";
import { Button } from "@/components/ui/button";
import { Input } from "@/components/ui/input";
import { Label } from "@/components/ui/label";
import { API_BASE_URL } from "@/lib/api/client";
import { logout } from "@/lib/auth/logout";

export default function ChangePasswordPage() {
  const router = useRouter();
  const queryClient = useQueryClient();
  const [currentPassword, setCurrentPassword] = useState("");
  const [newPassword, setNewPassword] = useState("");
  const [confirmation, setConfirmation] = useState("");
  const [error, setError] = useState("");
  const [pending, setPending] = useState(false);

  async function submit(event: React.FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setError("");
    if (newPassword !== confirmation) return setError("New passwords do not match.");
    if (newPassword === currentPassword) return setError("Choose a different password.");
    setPending(true);
    try {
      const session = await getSession();
      if (!session?.accessToken) {
        await signOut({ callbackUrl: "/sign-in" });
        return;
      }
      const response = await fetch(`${API_BASE_URL}/api/users/me/password`, {
        method: "PATCH",
        headers: { "Content-Type": "application/json", Authorization: `Bearer ${session.accessToken}` },
        body: JSON.stringify({ currentPassword, newPassword }),
      });
      if (!response.ok) {
        const data = await response.json().catch(() => null);
        setError(response.status === 401 ? (data?.message || "Current password is incorrect, or your session has expired.") : (data?.message || "Could not change your password. Please try again."));
        return;
      }
      await queryClient.invalidateQueries({ queryKey: ["current-user"] });
      router.replace("/admin/dashboard");
    } catch {
      setError("Could not connect. Please try again.");
    } finally {
      setPending(false);
    }
  }

  return <div className="w-full max-w-sm">
    <h1 className="text-xl font-semibold">Change your password</h1>
    <p className="mt-2 text-sm text-muted-foreground">If you received a temporary password, change it before continuing.</p>
    <form onSubmit={submit} className="mt-6 space-y-4">
      <div className="space-y-1.5"><Label htmlFor="currentPassword">Current password</Label><Input id="currentPassword" type="password" autoComplete="current-password" required value={currentPassword} onChange={e => setCurrentPassword(e.target.value)} /></div>
      <div className="space-y-1.5"><Label htmlFor="newPassword">New password</Label><Input id="newPassword" type="password" autoComplete="new-password" required minLength={8} maxLength={72} value={newPassword} onChange={e => setNewPassword(e.target.value)} /><p className="text-xs text-muted-foreground">Use 8 to 72 characters.</p></div>
      <div className="space-y-1.5"><Label htmlFor="confirmation">Confirm new password</Label><Input id="confirmation" type="password" autoComplete="new-password" required value={confirmation} onChange={e => setConfirmation(e.target.value)} /></div>
      {error && <p role="alert" className="text-sm text-destructive">{error}</p>}
      <Button className="w-full" disabled={pending}>{pending ? "Saving…" : "Change password"}</Button>
      <Button type="button" variant="outline" className="w-full" onClick={() => logout(queryClient)}>Sign out</Button>
    </form>
  </div>;
}
