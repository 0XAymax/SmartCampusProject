"use client";

import { useQuery, useQueryClient } from "@tanstack/react-query";
import { useRouter } from "next/navigation";
import { signOut, useSession } from "next-auth/react";
import { useEffect } from "react";
import { Button } from "@/components/ui/button";
import { userService } from "@/services/user.service";
import { logout } from "@/lib/auth/logout";

export function DashboardGuard({ children, audience = "admin" }: { children: React.ReactNode; audience?: "admin" | "member" }) {
  const router = useRouter();
  const queryClient = useQueryClient();
  const { data: session, status } = useSession();
  const { data: user, isPending, isFetching, isError, refetch } = useQuery({
    queryKey: ["current-user", session?.user?.email],
    enabled: status === "authenticated",
    queryFn: userService.me,
    staleTime: 0,
    retry: false,
    refetchOnMount: "always",
  });

  useEffect(() => {
    if (!isFetching && !isError && user?.mustChangePassword) router.replace("/change-password");
    else if (!isFetching && !isError && user && user.role !== "PENDING") {
      const isAdmin = user.role === "ADMINISTRATOR" || user.role === "SUPERADMIN";
      if (audience === "admin" && !isAdmin) router.replace("/portal/dashboard");
      if (audience === "member" && isAdmin) router.replace("/admin/dashboard");
    }
  }, [user, isFetching, isError, router, audience]);

  if (status === "unauthenticated") return <div className="space-y-4 p-6"><p>Your session has ended.</p><Button onClick={() => signOut({ callbackUrl: "/sign-in" })}>Sign in again</Button></div>;
  if (status === "loading" || isPending || isFetching) return <p className="p-6">Loading account…</p>;
  if (isError || !user) return <div className="space-y-4 p-6"><p>Could not load your account.</p><Button onClick={() => refetch()}>Try again</Button><Button variant="outline" onClick={() => logout(queryClient)}>Sign out</Button></div>;
  if (user.mustChangePassword) return <p className="p-6">Loading account…</p>;
  if (user.role === "PENDING") return <div className="space-y-4 p-6"><p>Your account is awaiting a role assignment. Contact an administrator.</p><Button variant="outline" onClick={() => logout(queryClient)}>Sign out</Button></div>;
  const isAdmin = user.role === "ADMINISTRATOR" || user.role === "SUPERADMIN";
  if ((audience === "admin") !== isAdmin) return <p className="p-6">Opening your dashboard…</p>;
  return children;
}
