import { NavLink, Outlet, useLocation } from 'react-router-dom';
import { useEffect, useState } from 'react';
import { useAuth } from '@/hooks/useAuth';
import { kycApi } from '@/services/bank';
import type { UserRole } from '@/types';
import {
  Activity, AlertTriangle, ArrowLeftRight, BadgeCheck, Banknote, Bell, BriefcaseBusiness,
  CreditCard, FileClock, Gauge, Landmark, LogOut,
  Menu, Shield, UserRound, X, CircleAlert,
} from 'lucide-react';

type NavItem = { label: string; to: string; icon: typeof Gauge };
const clientNav: NavItem[] = [
  { label: 'Overview', to: '/dashboard', icon: Gauge },
  { label: 'My accounts', to: '/accounts', icon: Landmark },
  { label: 'Transfers', to: '/transfers', icon: ArrowLeftRight },
  { label: 'Cards', to: '/cards', icon: CreditCard },
  { label: 'Loans', to: '/loans', icon: Banknote },
  { label: 'Identity check', to: '/kyc', icon: BadgeCheck },
  { label: 'Inbox', to: '/notifications', icon: Bell },
];
const agentNav: NavItem[] = [
  { label: 'Work overview', to: '/team', icon: Gauge },
  { label: 'Identity reviews', to: '/team/kyc', icon: BadgeCheck },
  { label: 'Loan applications', to: '/team/loans', icon: FileClock },
  { label: 'Account & transfer desk', to: '/team/accounts', icon: Landmark },
  { label: 'Notifications', to: '/team/notifications', icon: Bell },
  { label: 'Alert review', to: '/team/alerts', icon: AlertTriangle },
];
const adminNav: NavItem[] = [
  { label: 'Control center', to: '/admin', icon: Gauge },
  { label: 'Loan products', to: '/admin/loan-products', icon: Banknote },
  { label: 'Card catalogue', to: '/admin/card-types', icon: CreditCard },
  { label: 'Notification ops', to: '/admin/notifications', icon: Activity },
  { label: 'Banking alerts', to: '/admin/alerts', icon: AlertTriangle },
  { label: 'Message templates', to: '/admin/notification-templates', icon: Bell },
  { label: 'Loan operations', to: '/admin/loan-operations', icon: Banknote },
  { label: 'Record review', to: '/admin/records', icon: FileClock },
];

const roleInfo: Record<UserRole, { label: string; workspace: string; nav: NavItem[]; icon: typeof Gauge }> = {
  CLIENT: { label: 'Personal banking', workspace: 'Your money, made clearer.', nav: clientNav, icon: UserRound },
  BANK_AGENT: { label: 'Bank agent', workspace: 'Client service workspace', nav: agentNav, icon: BriefcaseBusiness },
  ADMINISTRATOR: { label: 'Administrator', workspace: 'Platform control center', nav: adminNav, icon: Shield },
};

function Brand() {
  return <div className="flex items-center gap-3"><div className="grid h-10 w-10 place-items-center rounded-[14px] bg-[#26784d] text-sm font-black tracking-tight text-white shadow-lg shadow-emerald-200">DB</div><div><div className="font-display text-[17px] font-bold tracking-tight text-slate-950">DigiBank</div><div className="text-[11px] font-medium text-slate-400">PRIVATE BANKING</div></div></div>;
}

function Sidebar({ onNavigate }: { onNavigate?: () => void }) {
  const { user, logout } = useAuth();
  const role = user?.roles[0];
  const info = role ? roleInfo[role] : { label: 'Role not assigned', workspace: 'Access setup required', nav: [], icon: Shield };
  const RoleIcon = info.icon;
  return <div className="flex h-full flex-col bg-white">
    <div className="px-6 pb-7 pt-6"><Brand /></div>
    <div className="mx-4 mb-4 rounded-2xl bg-slate-50 px-3 py-3"><div className="flex items-center gap-2 text-xs font-semibold text-slate-500"><RoleIcon className="h-4 w-4 text-indigo-600" />{info.label}</div><p className="mt-1 pl-6 text-[11px] text-slate-400">{info.workspace}</p></div>
    <nav className="flex-1 space-y-1 px-3" aria-label={`${info.label} navigation`}>
      {info.nav.map((item) => { const Icon = item.icon; return <NavLink key={item.to} to={item.to} end onClick={onNavigate} className={({ isActive }) => `group flex items-center gap-3 rounded-xl px-3.5 py-3 text-[13px] font-semibold transition ${isActive ? 'bg-indigo-50 text-indigo-700' : 'text-slate-500 hover:bg-slate-50 hover:text-slate-900'}`}><Icon className="h-[18px] w-[18px] shrink-0" strokeWidth={1.8} /><span>{item.label}</span></NavLink>; })}
      <div className="my-4 border-t border-slate-100" />
      <NavLink to="/profile" onClick={onNavigate} className={({ isActive }) => `flex items-center gap-3 rounded-xl px-3.5 py-3 text-[13px] font-semibold transition ${isActive ? 'bg-indigo-50 text-indigo-700' : 'text-slate-500 hover:bg-slate-50 hover:text-slate-900'}`}><UserRound className="h-[18px] w-[18px]" strokeWidth={1.8} />My profile</NavLink>
    </nav>
    <div className="m-3 rounded-2xl border border-slate-100 bg-white p-3">
      <div className="flex items-center gap-3"><div className="grid h-9 w-9 place-items-center rounded-full bg-indigo-100 text-xs font-bold text-indigo-700">{(user?.username ?? 'U').slice(0, 1).toUpperCase()}</div><div className="min-w-0 flex-1"><p className="truncate text-xs font-bold text-slate-800">{user?.username ?? 'User'}</p><p className="text-[10px] font-medium uppercase tracking-[.12em] text-slate-400">{role?.replace('_', ' ') ?? 'NO ROLE'}</p></div><button title="Sign out" onClick={logout} className="rounded-lg p-2 text-slate-400 hover:bg-slate-100 hover:text-slate-800"><LogOut className="h-4 w-4" /></button></div>
    </div>
  </div>;
}

export function DashboardLayout() {
  const { user } = useAuth();
  const [menuOpen, setMenuOpen] = useState(false);
  const location = useLocation();
  const role = user?.roles[0];
  const info = role ? roleInfo[role] : { label: 'Role not assigned', workspace: 'Access setup required', nav: [], icon: Shield };
  const title = [...info.nav, { label: 'My profile', to: '/profile', icon: UserRound }].find((item) => item.to === location.pathname)?.label ?? info.label;
  return <div className="min-h-screen bg-[#f5f7f3] text-slate-900">
    <aside className="fixed inset-y-0 left-0 z-30 hidden w-[248px] border-r border-slate-200/80 bg-white lg:block"><Sidebar /></aside>
    {menuOpen && <div className="fixed inset-0 z-50 lg:hidden"><button aria-label="Close menu" onClick={() => setMenuOpen(false)} className="absolute inset-0 bg-slate-950/35" /><aside className="absolute inset-y-0 left-0 w-[280px] shadow-2xl"><div className="absolute right-3 top-4 z-10"><button aria-label="Close menu" onClick={() => setMenuOpen(false)} className="rounded-lg p-2 text-slate-500"><X className="h-5 w-5" /></button></div><Sidebar onNavigate={() => setMenuOpen(false)} /></aside></div>}
    <div className="lg:pl-[248px]">
      <header className="sticky top-0 z-20 flex h-[68px] items-center justify-between border-b border-[#e5e9e2] bg-[#fffefa]/95 px-4 backdrop-blur-xl sm:px-7 lg:px-10">
        <div className="flex items-center gap-3"><button aria-label="Open navigation" onClick={() => setMenuOpen(true)} className="rounded-lg p-2 text-slate-500 hover:bg-slate-100 lg:hidden"><Menu className="h-5 w-5" /></button><div><div className="text-[10px] font-bold uppercase tracking-[.16em] text-slate-400">{info.label}</div><div className="text-sm font-bold text-slate-800">{title}</div></div></div>
        <div className="flex items-center gap-3"><div className="hidden items-center gap-2 rounded-full border border-emerald-100 bg-emerald-50 px-3 py-1.5 text-[11px] font-semibold text-emerald-700 sm:flex"><Shield className="h-3.5 w-3.5" />Secure session</div><div className="hidden h-7 w-px bg-slate-200 sm:block" /><div className="grid h-9 w-9 place-items-center rounded-full border border-slate-200 bg-white text-xs font-bold text-slate-700">{(user?.username ?? 'U').slice(0, 1).toUpperCase()}</div></div>
      </header>
      <main className="mx-auto w-full max-w-[1440px] px-4 py-6 sm:px-7 sm:py-8 lg:px-10"><Outlet /></main>
    </div>
  </div>;
}

// Client banking uses a public-facing site shell; staff retain the denser workbench navigation.
export function ClientSiteLayout() {
  const { user, logout } = useAuth();
  const [menuOpen, setMenuOpen] = useState(false);
  const [kycStatus, setKycStatus] = useState<'CHECKING' | 'VERIFIED' | 'NOT_VERIFIED' | 'UNAVAILABLE'>('CHECKING');
  const location = useLocation();
  useEffect(() => {
    let active = true;
    kycApi.getMine().then((request) => { if (active) setKycStatus(request.status === 'VERIFIED' ? 'VERIFIED' : 'NOT_VERIFIED'); })
      .catch((error: { status?: number }) => { if (active) setKycStatus(error?.status === 404 ? 'NOT_VERIFIED' : 'UNAVAILABLE'); });
    return () => { active = false; };
  }, [location.pathname]);
  const links = [
    { label: 'Overview', to: '/dashboard' },
    { label: 'Accounts', to: '/accounts' },
    { label: 'Payments', to: '/transfers' },
    { label: 'Cards', to: '/cards' },
    { label: 'Borrowing', to: '/loans' },
    { label: 'Digi assistant', to: '/assistant' },
    { label: 'Identity check', to: '/kyc' },
  ];
  return <div className="min-h-screen bg-[#f7f7f2] text-[#17251d]">
    <div className="border-b border-[#e5e8df] bg-white"><div className="mx-auto flex h-11 max-w-[1320px] items-center justify-between px-5 text-[11px] text-[#657266] sm:px-8"><span>Personal banking</span><div className="flex items-center gap-5"><span className="hidden sm:inline">Here for you, every day</span><NavLink to="/notifications" className="hover:text-[#285c3c]">Help &amp; messages</NavLink></div></div></div>
    <header className="sticky top-0 z-30 border-b border-[#e5e8df] bg-[#fffefa]/95 backdrop-blur-sm">
      <div className="mx-auto flex h-[76px] max-w-[1320px] items-center justify-between gap-4 px-5 sm:px-8">
        <NavLink to="/dashboard" className="flex shrink-0 items-center gap-3" aria-label="DigiBank home"><span className="grid h-10 w-10 place-items-center rounded-full bg-[#285c3c] font-display text-xs font-bold text-white">DB</span><span><span className="block font-display text-[18px] font-bold tracking-tight">DigiBank</span><span className="block text-[9px] font-semibold uppercase tracking-[.17em] text-[#788579]">Private banking</span></span></NavLink>
        <nav className="hidden h-full items-center gap-1 lg:flex" aria-label="Banking navigation">{links.map((item) => <NavLink key={item.to} to={item.to} end className={({ isActive }) => `relative flex h-full items-center px-4 text-[13px] font-medium transition-colors ${isActive ? 'text-[#285c3c] after:absolute after:bottom-0 after:left-4 after:right-4 after:h-[3px] after:rounded-t-full after:bg-[#438e5c]' : 'text-[#536056] hover:text-[#285c3c]'}`}>{item.label}</NavLink>)}</nav>
        <div className="hidden items-center gap-3 lg:flex"><NavLink to="/profile" className="rounded-full border border-[#dce4db] px-4 py-2 text-xs font-semibold text-[#435347] hover:bg-[#f1f5ef]">My profile</NavLink><button onClick={logout} className="rounded-full bg-[#285c3c] px-5 py-2.5 text-xs font-semibold text-white transition-colors hover:bg-[#1d3b2a]">Sign out</button></div>
        <button className="rounded-full border border-[#dce4db] px-4 py-2 text-xs font-semibold text-[#435347] lg:hidden" aria-expanded={menuOpen} onClick={() => setMenuOpen(!menuOpen)}>{menuOpen ? 'Close' : 'Menu'}</button>
      </div>
      {menuOpen && <nav className="border-t border-[#e5e8df] bg-white px-5 py-3 lg:hidden" aria-label="Mobile banking navigation">{links.map((item) => <NavLink key={item.to} to={item.to} end onClick={() => setMenuOpen(false)} className={({ isActive }) => `block rounded-lg px-3 py-3 text-sm font-medium ${isActive ? 'bg-[#eff7f1] text-[#285c3c]' : 'text-slate-600'}`}>{item.label}</NavLink>)}<NavLink to="/profile" onClick={() => setMenuOpen(false)} className="block rounded-lg px-3 py-3 text-sm font-medium text-slate-600">My profile</NavLink><button onClick={logout} className="mt-1 w-full rounded-lg px-3 py-3 text-left text-sm font-medium text-rose-700">Sign out</button></nav>}
    </header>
    {kycStatus !== 'CHECKING' && kycStatus !== 'VERIFIED' && location.pathname !== '/kyc' && <div className="border-b border-amber-200 bg-amber-50"><div className="mx-auto flex max-w-[1320px] flex-col gap-3 px-5 py-3 text-sm sm:flex-row sm:items-center sm:justify-between sm:px-8"><p className="flex items-start gap-2 text-amber-900"><CircleAlert className="mt-0.5 h-4 w-4 shrink-0" />{kycStatus === 'UNAVAILABLE' ? 'We can’t check your identity status right now. Banking requests may be temporarily unavailable.' : 'Identity verification is required before opening accounts, sending transfers, requesting cards, making payments, or applying for loans.'}</p><NavLink to="/kyc" className="shrink-0 font-semibold text-[#285c3c] underline underline-offset-4">{kycStatus === 'UNAVAILABLE' ? 'Check verification' : 'Complete verification'}</NavLink></div></div>}
    <main key={location.pathname} className="site-page-enter mx-auto min-h-[calc(100vh-180px)] max-w-[1320px] px-5 py-8 sm:px-8 sm:py-10"><Outlet /></main>
    <footer className="border-t border-[#e5e8df] bg-white"><div className="mx-auto flex max-w-[1320px] flex-col gap-2 px-5 py-5 text-[11px] text-[#788579] sm:flex-row sm:items-center sm:justify-between sm:px-8"><span>© 2026 DigiBank · Banking made personal</span><span>Secure access for {user?.firstName || user?.username || 'your account'}</span></div></footer>
  </div>;
}

export function AuthLayout() {
  return <div className="min-h-screen bg-[#f5f7fb]"><Outlet /></div>;
}

export function WorkspaceHeading({ eyebrow, title, description, action }: { eyebrow: string; title: string; description: string; action?: React.ReactNode }) {
  return <div className="mb-8 flex flex-col gap-5 border-b border-[#e5e8df] pb-6 sm:flex-row sm:items-end sm:justify-between"><div><div className="mb-2 text-[10px] font-semibold uppercase tracking-[.18em] text-[#66816b]">{eyebrow}</div><h1 className="font-display text-[30px] font-semibold tracking-[-.045em] text-[#17251d] sm:text-[38px]">{title}</h1><p className="mt-2 max-w-2xl text-sm leading-6 text-[#6c796e]">{description}</p></div>{action}</div>;
}

export function PageCard({ children, className = '' }: { children: React.ReactNode; className?: string }) {
  return <section className={`rounded-[20px] border border-[#e1e7de] bg-white p-5 shadow-[0_8px_24px_-24px_rgba(35,58,40,.3)] sm:p-6 ${className}`}>{children}</section>;
}
