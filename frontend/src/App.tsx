import { Navigate, Outlet, Route, Routes } from 'react-router-dom';
import { useAuth } from '@/hooks/useAuth';
import { ClientSiteLayout, DashboardLayout, AuthLayout } from '@/components/layout';
import Login from '@/pages/Login';
import Dashboard from '@/pages/Dashboard';
import AssistantChat from '@/pages/AssistantChat';
import AlertDesk from '@/pages/AlertDesk';
import { ClientAccounts, ClientCards, ClientKyc, ClientLoans, ClientNotifications, ClientProfile, ClientTransfers } from '@/pages/ClientPages';
import { AgentHome, AgentKycQueue, AgentLoanDesk, AgentOperations, AgentNotifications } from '@/pages/Staff';
import { AdminHome, AdminLoanProducts, AdminCardTypes, AdminNotificationOps, AdminNotificationTemplates, AdminLoanOperations, AdminRecords } from '@/pages/Admin';
import type { UserRole } from '@/types';
import { LoaderCircle } from 'lucide-react';

function SessionGate({ roles }: { roles?: UserRole[] }) {
  const { isAuthenticated, isLoading, user } = useAuth();
  if (isLoading) {
    return <div className="grid min-h-screen place-items-center bg-[#f5f7fb]"><LoaderCircle className="h-7 w-7 animate-spin text-indigo-600" /></div>;
  }
  if (!isAuthenticated) return <Navigate to="/login" replace />;
  if (roles && !roles.some((role) => user?.roles.includes(role))) return <Navigate to="/home" replace />;
  return <Outlet />;
}

function HomeRedirect() {
  const { user } = useAuth();
  const role = user?.roles[0];
  if (role === 'BANK_AGENT') return <Navigate to="/team" replace />;
  if (role === 'ADMINISTRATOR') return <Navigate to="/admin" replace />;
  if (role !== 'CLIENT') return <NoRoleAccess />;
  return <Navigate to="/dashboard" replace />;
}

function NoRoleAccess() {
  const { logout } = useAuth();
  return <div className="mx-auto mt-16 max-w-md rounded-2xl border border-slate-200 bg-white p-7 text-center shadow-sm"><h1 className="text-lg font-bold text-slate-900">We couldn’t open your banking space</h1><p className="mt-2 text-sm leading-6 text-slate-500">Please contact DigiBank support so we can help restore access to your account.</p><button onClick={logout} className="mt-5 rounded-full bg-[#285c3c] px-5 py-2.5 text-sm font-semibold text-white">Sign out</button></div>;
}

function RoleLayout() {
  const { user } = useAuth();
  return user?.roles.includes('CLIENT') ? <ClientSiteLayout /> : <DashboardLayout />;
}

export default function App() {
  return (
    <Routes>
      <Route element={<AuthLayout />}>
        <Route path="/login" element={<Login />} />
      </Route>

      <Route element={<SessionGate />}>
        <Route element={<RoleLayout />}>
          <Route path="/" element={<HomeRedirect />} />
          <Route path="/home" element={<HomeRedirect />} />
          <Route path="/profile" element={<ClientProfile />} />
        </Route>
      </Route>

      <Route element={<SessionGate roles={['CLIENT']} />}>
        <Route element={<ClientSiteLayout />}>
          <Route path="/dashboard" element={<Dashboard />} />
          <Route path="/assistant" element={<AssistantChat />} />
          <Route path="/accounts" element={<ClientAccounts />} />
          <Route path="/transfers" element={<ClientTransfers />} />
          <Route path="/cards" element={<ClientCards />} />
          <Route path="/loans" element={<ClientLoans />} />
          <Route path="/kyc" element={<ClientKyc />} />
          <Route path="/notifications" element={<ClientNotifications />} />
        </Route>
      </Route>

      <Route element={<SessionGate roles={['BANK_AGENT']} />}>
        <Route element={<DashboardLayout />}>
          <Route path="/team" element={<AgentHome />} />
          <Route path="/team/kyc" element={<AgentKycQueue />} />
          <Route path="/team/loans" element={<AgentLoanDesk />} />
          <Route path="/team/accounts" element={<AgentOperations />} />
          <Route path="/team/notifications" element={<AgentNotifications />} />
          <Route path="/team/alerts" element={<AlertDesk />} />
        </Route>
      </Route>

      <Route element={<SessionGate roles={['ADMINISTRATOR']} />}>
        <Route element={<DashboardLayout />}>
          <Route path="/admin" element={<AdminHome />} />
          <Route path="/admin/loan-products" element={<AdminLoanProducts />} />
          <Route path="/admin/card-types" element={<AdminCardTypes />} />
          <Route path="/admin/notifications" element={<AdminNotificationOps />} />
          <Route path="/admin/alerts" element={<AlertDesk />} />
          <Route path="/admin/notification-templates" element={<AdminNotificationTemplates />} />
          <Route path="/admin/loan-operations" element={<AdminLoanOperations />} />
          <Route path="/admin/records" element={<AdminRecords />} />
        </Route>
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}
