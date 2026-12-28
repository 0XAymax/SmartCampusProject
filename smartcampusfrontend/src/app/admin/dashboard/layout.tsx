import { DashboardGuard } from "@/components/Dashboard/dashboard-guard";
import { AppSidebar } from "@/components/Dashboard/app-sidebar";
import { SiteHeader } from "@/components/Dashboard/SiteHeader";
import { SidebarInset, SidebarProvider } from "@/components/ui/sidebar";


export default function DashboardLayout({children}: {children: React.ReactNode}) {
  return (
    <DashboardGuard>
    <SidebarProvider>
      <AppSidebar />
      <SidebarInset>
        <SiteHeader />
        {children}
      </SidebarInset>
    </SidebarProvider>
    </DashboardGuard>
  );
}