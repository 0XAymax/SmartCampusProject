import { AppSidebar } from "@/components/Dashboard/app-sidebar";
import { DashboardGuard } from "@/components/Dashboard/dashboard-guard";
import { SiteHeader } from "@/components/Dashboard/SiteHeader";
import { SidebarInset, SidebarProvider } from "@/components/ui/sidebar";

export default function MemberDashboardLayout({ children }: { children: React.ReactNode }) {
  return <DashboardGuard audience="member"><SidebarProvider>
    <AppSidebar audience="member" />
    <SidebarInset><SiteHeader />{children}</SidebarInset>
  </SidebarProvider></DashboardGuard>;
}
