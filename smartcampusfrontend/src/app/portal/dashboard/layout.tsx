import { AppSidebar } from "@/components/Dashboard/app-sidebar";
import { DashboardGuard } from "@/components/Dashboard/dashboard-guard";
import { SiteHeader } from "@/components/Dashboard/SiteHeader";
import { SidebarInset, SidebarProvider } from "@/components/ui/sidebar";

export default function MemberDashboardLayout({ children }: { children: React.ReactNode }) {
  return <DashboardGuard audience="member"><SidebarProvider>
    <AppSidebar audience="member" />
    <SidebarInset><SiteHeader /><div className="mx-auto flex w-full max-w-(--ds-page-width) flex-1 flex-col md:px-4 md:py-3">{children}</div></SidebarInset>
  </SidebarProvider></DashboardGuard>;
}
