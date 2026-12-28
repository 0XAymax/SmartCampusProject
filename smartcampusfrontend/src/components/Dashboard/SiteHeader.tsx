"use client";

import { SidebarTrigger } from "@/components/ui/sidebar";
import { Separator } from "@/components/ui/separator";
import { usePathname } from "next/navigation";
import Link from "next/link";
import { Bell } from "lucide-react";
import { Button } from "@/components/ui/button";
import { useCurrentUser } from "@/hooks/use-current-user";
import { useNotifications } from "@/hooks/use-notifications";

const PAGE_TITLES: Record<string, string> = {
  "/admin/dashboard": "Dashboard",
  "/admin/dashboard/classrooms": "Classrooms",
  "/admin/dashboard/users": "Users",
  "/admin/dashboard/notifications": "Notifications",
  "/admin/dashboard/reservations": "Reservations",
  "/portal/dashboard": "Dashboard",
  "/portal/dashboard/reservations": "My reservations",
  "/portal/dashboard/reservations/new": "Request a reservation",
  "/portal/dashboard/invitations": "Invitations",
  "/portal/dashboard/account": "My account",
  "/portal/dashboard/notifications": "Notifications",
};

export function SiteHeader() {
  const pathname = usePathname();
  const { data: user } = useCurrentUser();
  const notifications = useNotifications(user?.id ?? "");
  const count = notifications.data?.unreadCount;
  const notificationsPath = pathname.startsWith("/admin/") ? "/admin/dashboard/notifications" : "/portal/dashboard/notifications";
  const title = PAGE_TITLES[pathname] ?? (pathname.includes("/reservations/") ? "Reservation details" : "Dashboard");

  return (
    <header className="flex h-12 shrink-0 items-center gap-2 border-b px-4">
      <SidebarTrigger className="-ml-1" />
      <Separator orientation="vertical" className="mr-2 !h-4" />
      <h1 className="text-sm font-medium">{title}</h1>
      <Button asChild variant="ghost" size="sm" className="ml-auto">
        <Link href={notificationsPath} aria-label={count ? `Notifications, ${count} unread` : "Notifications"}>
          <Bell aria-hidden="true" />{count ? <span>{count > 99 ? "99+" : count}</span> : null}
        </Link>
      </Button>
    </header>
  );
}
