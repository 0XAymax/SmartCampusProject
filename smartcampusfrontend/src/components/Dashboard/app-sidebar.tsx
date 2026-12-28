"use client";

import * as React from "react";
import { NavMain } from "@/components/Dashboard/nav-main";
import { NavSecondary } from "@/components/Dashboard/nav-secondary";
import { NavUser } from "@/components/Dashboard/nav-user";
import {
  Sidebar,
  SidebarContent,
  SidebarFooter,
  SidebarHeader,
  SidebarMenu,
  SidebarMenuButton,
  SidebarMenuItem,
} from "@/components/ui/sidebar";
import {
  School,
  LayoutDashboard,
  Users,
  KeyRound,
  CalendarCheck,
  MailOpen,
  UserRound,
  UsersRound,
  Bell,
  ChartColumn,
  ClipboardList,
} from "lucide-react";
import { useSession } from "next-auth/react";
import { useCurrentUser } from "@/hooks/use-current-user";
import Logo from "../features/Logo";

export function AppSidebar({ audience = "admin", ...props }: React.ComponentProps<typeof Sidebar> & { audience?: "admin" | "member" }) {
  const { data: session } = useSession();
  const { data: currentUser } = useCurrentUser();

  const navData = {
    user: {
      name: currentUser?.fullName || session?.user?.name || "User",
      email: session?.user?.email || "",
      avatar: session?.user?.image || "",
    },
    navMain: audience === "admin" ? [
      {
        title: "Dashboard",
        url: "/admin/dashboard",
        icon: LayoutDashboard,
      },
      {
        title: "Users",
        url: "/admin/dashboard/users",
        icon: Users,
      },
      {
        title: "Classrooms",
        url: "/admin/dashboard/classrooms",
        icon: School,
      },
      { title: "Notifications", url: "/admin/dashboard/notifications", icon: Bell },
      { title: "Problem reports", url: "/admin/dashboard/problem-reports", icon: ClipboardList },
      { title: "Clubs", url: "/admin/dashboard/clubs", icon: UsersRound },
      {
        title: "Reservations",
        url: "/admin/dashboard/reservations",
        icon: CalendarCheck,
      },
      { title: "Statistics", url: "/admin/dashboard/statistics", icon: ChartColumn },
    ] : [
      { title: "Dashboard", url: "/portal/dashboard", icon: LayoutDashboard },
      { title: "My reservations", url: "/portal/dashboard/reservations", icon: CalendarCheck },
      { title: "Notifications", url: "/portal/dashboard/notifications", icon: Bell },
      { title: "Problem reports", url: "/portal/dashboard/problem-reports", icon: ClipboardList },
      { title: "My clubs", url: "/portal/dashboard/clubs", icon: UsersRound },
      { title: "Invitations", url: "/portal/dashboard/invitations", icon: MailOpen },
      { title: "My account", url: "/portal/dashboard/account", icon: UserRound },
    ],
    navSecondary: [
      {
        title: "Change password",
        url: "/change-password",
        icon: KeyRound,
      },
    ],
  };

  return (
    <Sidebar collapsible="icon" {...props}>
      <SidebarHeader>
        <SidebarMenu>
          <SidebarMenuItem>
            <SidebarMenuButton
              asChild
              className="data-[slot=sidebar-menu-button]:p-1.5!"
            >
              <div className="mt-2">
                <Logo href={audience === "admin" ? "/admin/dashboard" : "/portal/dashboard"} />
              </div>
            </SidebarMenuButton>
          </SidebarMenuItem>
        </SidebarMenu>
      </SidebarHeader>
      <SidebarContent>
        <NavMain label={audience === "admin" ? "Administration" : "My campus"} items={navData.navMain} />
        <NavSecondary items={navData.navSecondary} className="mt-auto" />
      </SidebarContent>
      <SidebarFooter>
        <NavUser user={navData.user} />
      </SidebarFooter>
    </Sidebar>
  );
}
