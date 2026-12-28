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
        <div className="mx-auto flex w-full max-w-(--ds-page-width) flex-1 flex-col md:px-4 md:py-3">{children}</div>
      </SidebarInset>
    </SidebarProvider>
    </DashboardGuard>
  );
}