import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { accountsApi, assistantApi, loansApi, notificationsApi } from '@/services/bank';
import { useAuth } from '@/hooks/useAuth';
import type { Account, AssistantInsightResponse, LoanApplication } from '@/types';
import { ArrowRight, BadgeCheck, Banknote, Bell, CircleAlert, CreditCard, Landmark, Lightbulb, Plus, Send } from 'lucide-react';
import { formatCurrency } from '@/utils/format';

type LoadState = { loading: boolean; error?: string };
type AssistantSnapshot = { availableBalance: number; accountCount: number; activeAccountCount: number; openLoanApplications: number; unreadNotifications: number; currency: string; last30DayDebits: number; last30DayCredits: number };
export default function Dashboard() {
  const { user } = useAuth();
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [applications, setApplications] = useState<LoanApplication[]>([]);
  const [unread, setUnread] = useState(0);
  const [assistant, setAssistant] = useState<AssistantInsightResponse | null>(null);
  const [assistantSnapshot, setAssistantSnapshot] = useState<AssistantSnapshot | null>(null);
  const [assistantQuestion, setAssistantQuestion] = useState('');
  const [assistantBusy, setAssistantBusy] = useState(false);
  const [assistantLoading, setAssistantLoading] = useState(true);
  const [state, setState] = useState<LoadState>({ loading: true });

  useEffect(() => {
    let active = true;
    Promise.allSettled([accountsApi.mine(), loansApi.applications(), notificationsApi.unreadCount()]).then(async (results) => {
      if (!active) return;
      const [accountResult, loanResult, notificationResult] = results;
      const errors: string[] = [];
      if (accountResult.status === 'fulfilled') setAccounts(accountResult.value); else errors.push(`Accounts: ${accountResult.reason?.message ?? 'unavailable'}`);
      if (loanResult.status === 'fulfilled') setApplications(loanResult.value.content ?? []); else errors.push(`Loans: ${loanResult.reason?.message ?? 'unavailable'}`);
      if (notificationResult.status === 'fulfilled') setUnread(notificationResult.value.unreadCount ?? 0);
      setState({ loading: false, error: errors.length ? errors.join(' · ') : undefined });
      try {
        const snapshotAccounts = accountResult.status === 'fulfilled' ? accountResult.value : [];
        const snapshotLoans = loanResult.status === 'fulfilled' ? loanResult.value.content ?? [] : [];
        const snapshotUnread = notificationResult.status === 'fulfilled' ? notificationResult.value.unreadCount ?? 0 : 0;
        const from = new Date(Date.now() - 30 * 24 * 60 * 60 * 1000).toISOString();
        const ledgerResults = await Promise.allSettled(snapshotAccounts.map((account) => accountsApi.ledger(account.id, { from, size: 100 })));
        const activity = ledgerResults.flatMap((result) => result.status === 'fulfilled' ? result.value.content : []);
        const snapshot: AssistantSnapshot = {
          availableBalance: snapshotAccounts.reduce((sum, account) => sum + Number(account.availableBalance), 0),
          accountCount: snapshotAccounts.length,
          activeAccountCount: snapshotAccounts.filter((account) => account.status === 'ACTIVE').length,
          openLoanApplications: snapshotLoans.filter((item) => ['PENDING', 'SUBMITTED', 'UNDER_REVIEW'].includes(item.status)).length,
          unreadNotifications: snapshotUnread,
          currency: snapshotAccounts[0]?.currency ?? 'TND',
          last30DayDebits: activity.filter((entry) => entry.type === 'DEBIT').reduce((sum, entry) => sum + Number(entry.amount), 0),
          last30DayCredits: activity.filter((entry) => entry.type === 'CREDIT').reduce((sum, entry) => sum + Number(entry.amount), 0),
        };
        if (active) setAssistantSnapshot(snapshot);
        const insight = await assistantApi.insights({
          ...snapshot,
        });
        if (active) setAssistant(insight);
      } catch {
        if (active) setAssistant(null);
      } finally {
        if (active) setAssistantLoading(false);
      }
    });
    return () => { active = false; };
  }, []);

  const askAssistant = async (question = assistantQuestion) => {
    if (!assistantSnapshot || !question.trim()) return;
    setAssistantBusy(true);
    setAssistantQuestion(question);
    try { setAssistant(await assistantApi.insights({ ...assistantSnapshot, question: question.trim() })); }
    catch { setAssistant((current) => current ? { ...current, answer: 'I couldn’t load that answer right now. Please try again.' } : current); }
    finally { setAssistantBusy(false); }
  };

  const total = accounts.reduce((sum, account) => sum + Number(account.availableBalance), 0);
  const firstName = user?.firstName || user?.username || 'there';
  return <div className="space-y-10">
    <section className="grid gap-8 border-b border-[#e5e8df] pb-8 md:grid-cols-[1fr_auto] md:items-end">
      <div><p className="mb-3 text-xs font-semibold uppercase tracking-[.17em] text-[#657b68]">Your personal banking</p><h1 className="font-display text-3xl font-semibold tracking-[-.045em] text-[#17251d] sm:text-[40px]">Good {greeting()}, {firstName}.</h1><p className="mt-3 max-w-xl text-sm leading-6 text-[#68756b]">Your financial life, in good balance. Here’s what’s happening with your DigiBank accounts.</p></div>
      <div className="flex flex-wrap gap-2"><Link to="/transfers" className="inline-flex items-center gap-2 rounded-full bg-[#285c3c] px-5 py-3 text-xs font-semibold text-white hover:bg-[#1d3b2a]"><Send className="h-4 w-4" />Make a transfer</Link><Link to="/accounts" className="inline-flex items-center gap-2 rounded-full border border-[#ccd8cc] bg-white px-5 py-3 text-xs font-semibold text-[#285c3c] hover:bg-[#f3f7f1]"><Plus className="h-4 w-4" />Open an account</Link></div>
    </section>
    {state.error && <div role="status" className="flex gap-3 rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-xs leading-5 text-amber-900"><CircleAlert className="mt-0.5 h-4 w-4 shrink-0" /><div><p className="font-bold">Some information could not be loaded</p><p className="mt-0.5 opacity-80">{state.error}</p></div></div>}

    <section className="grid overflow-hidden rounded-[28px] border border-[#d9e4d8] bg-[#eaf2e8] lg:grid-cols-[1.15fr_.85fr]">
      <div className="relative flex min-h-[275px] flex-col justify-between overflow-hidden p-7 sm:p-9"><div aria-hidden="true" className="absolute -bottom-36 -right-20 h-[410px] w-[410px] rounded-full border border-[#477b55]/15" /><div aria-hidden="true" className="absolute -bottom-24 -right-8 h-[290px] w-[290px] rounded-full border border-[#477b55]/15" /><div className="relative"><div className="flex items-center gap-2 text-xs font-semibold uppercase tracking-[.13em] text-[#55765a]"><Landmark className="h-4 w-4" />Total available balance</div><p className="mt-4 font-display text-4xl font-semibold tracking-[-.045em] text-[#193a2a] sm:text-[52px]">{state.loading ? '—' : formatCurrency(total, accounts[0]?.currency ?? 'TND')}</p><p className="mt-2 text-xs text-[#647566]">Across {accounts.length} {accounts.length === 1 ? 'account' : 'accounts'}</p></div><Link to="/accounts" className="relative mt-8 inline-flex w-fit items-center gap-2 text-xs font-semibold text-[#285c3c]">See account details <ArrowRight className="h-4 w-4" /></Link></div>
      <div className="relative flex flex-col justify-between border-t border-[#d6e1d5] bg-white/55 p-6 sm:p-8 lg:border-l lg:border-t-0"><div><p className="text-xs font-semibold uppercase tracking-[.14em] text-[#738073]">At a glance</p><div className="mt-5 grid grid-cols-2 gap-x-5 gap-y-6"><div><p className="text-2xl font-display font-semibold text-[#20372a]">{state.loading ? '—' : accounts.length}</p><p className="mt-1 text-xs text-[#748075]">Accounts</p></div><div><p className="text-2xl font-display font-semibold text-[#20372a]">{state.loading ? '—' : applications.filter((item) => ['PENDING', 'UNDER_REVIEW'].includes(item.status)).length}</p><p className="mt-1 text-xs text-[#748075]">Loan requests in progress</p></div></div></div><div className="mt-6 border-t border-[#dfe6dc] pt-4"><Link to="/notifications" className="flex items-center justify-between gap-3 text-xs"><span className="flex items-center gap-2 text-[#526256]"><Bell className="h-4 w-4 text-[#648a69]" />Your messages</span><span className="font-semibold text-[#285c3c]">{state.loading ? '—' : unread ? `${unread} unread` : 'View inbox'} <ArrowRight className="ml-1 inline h-3.5 w-3.5" /></span></Link></div></div>
    </section>

    <section className="rounded-[24px] border border-[#dce7dc] bg-white p-5 shadow-[0_10px_30px_rgba(25,55,35,.04)] sm:p-6">
      <div className="flex items-start gap-3"><span className="grid h-10 w-10 shrink-0 place-items-center rounded-2xl bg-[#eaf2e8] text-[#39704b]"><Lightbulb className="h-5 w-5" /></span><div><p className="text-[10px] font-semibold uppercase tracking-[.16em] text-[#64826a]">Digi assistant</p><h2 className="mt-1 font-display text-xl font-semibold text-[#20372a]">Your banking snapshot</h2><p className="mt-1 text-xs leading-5 text-slate-500">A quick read of your accounts and current requests.</p></div></div>
      {assistantLoading ? <div className="mt-5 h-20 animate-pulse rounded-2xl bg-[#f5f7f3]" /> : assistant ? <><p className="mt-5 rounded-2xl bg-[#f5f8f3] px-4 py-3 text-sm leading-6 text-[#405945]">{assistant.summary}</p><div className="mt-4 grid gap-3 sm:grid-cols-2 xl:grid-cols-4">{assistant.statistics.map((stat) => <div key={stat.label} className="rounded-2xl border border-[#e8eee6] px-4 py-3"><p className="text-[10px] font-medium text-slate-500">{stat.label}</p><p className="mt-1 text-lg font-semibold text-[#20372a]">{stat.unit ? formatCurrency(stat.value, stat.unit) : stat.value}</p></div>)}</div><div className="mt-4 grid gap-3 md:grid-cols-2">{assistant.insights.map((insight) => <div key={insight.title} className={`rounded-2xl border px-4 py-3 ${insight.tone === 'attention' ? 'border-amber-100 bg-amber-50/60' : 'border-[#e8eee6] bg-white'}`}><p className="text-xs font-semibold text-[#283b2d]">{insight.title}</p><p className="mt-1 text-xs leading-5 text-slate-500">{insight.detail}</p></div>)}</div><div className="mt-5 border-t border-[#e8eee6] pt-4"><p className="text-xs font-semibold text-[#304934]">Ask about your banking</p><div className="mt-3 flex flex-wrap gap-2">{['What is my available balance?', 'How much did I spend recently?', 'Any loans in progress?', 'Do I have unread messages?'].map((question) => <button key={question} type="button" disabled={assistantBusy} onClick={() => void askAssistant(question)} className="rounded-full border border-[#dce7dc] bg-white px-3 py-2 text-[10px] font-medium text-[#45634a] transition hover:bg-[#f2f7f0] disabled:opacity-50">{question}</button>)}</div><form onSubmit={(event) => { event.preventDefault(); void askAssistant(); }} className="mt-3 flex gap-2"><input value={assistantQuestion} onChange={(event) => setAssistantQuestion(event.target.value)} className="h-10 min-w-0 flex-1 rounded-xl border border-[#dce7dc] bg-white px-3 text-xs outline-none focus:border-[#94b89a] focus:ring-2 focus:ring-[#eaf2e8]" placeholder="Ask about balance, activity, loans, or messages" /><button type="submit" disabled={assistantBusy || !assistantQuestion.trim()} className="inline-flex h-10 shrink-0 items-center gap-2 rounded-xl bg-[#285c3c] px-4 text-xs font-semibold text-white hover:bg-[#1d3b2a] disabled:opacity-50">{assistantBusy ? 'Thinking…' : <><Send className="h-3.5 w-3.5" />Ask</>}</button></form><div role="status" aria-live="polite" className="mt-3 rounded-xl bg-[#f5f8f3] px-4 py-3 text-xs leading-5 text-[#405945]">{assistant.answer}</div></div></> : <p className="mt-5 rounded-2xl bg-[#f5f8f3] px-4 py-3 text-xs text-slate-500">Your assistant is temporarily unavailable. Your banking pages are still available.</p>}
    </section>

    <section className="grid gap-10 lg:grid-cols-[1.35fr_.65fr]">
      <div><div className="mb-4 flex items-end justify-between"><div><p className="text-xs font-semibold uppercase tracking-[.15em] text-[#718071]">Your money</p><h2 className="mt-1 font-display text-2xl font-semibold tracking-tight text-[#17251d]">Accounts</h2></div><Link to="/accounts" className="text-xs font-semibold text-[#285c3c]">All accounts <ArrowRight className="ml-1 inline h-3.5 w-3.5" /></Link></div>
        {state.loading ? <div className="space-y-3">{[1, 2].map((n) => <div key={n} className="h-[76px] animate-pulse rounded-2xl bg-white" />)}</div> : accounts.length === 0 ? <div className="rounded-[22px] border border-[#e1e7de] bg-white px-6 py-10 text-center"><Landmark className="mx-auto h-7 w-7 text-[#719179]" /><h3 className="mt-3 font-display text-lg font-semibold">A good place to begin</h3><p className="mx-auto mt-2 max-w-sm text-xs leading-5 text-[#748075]">Choose an account for everyday spending, saving, or longer term plans.</p><Link to="/accounts" className="mt-5 inline-flex rounded-full bg-[#285c3c] px-5 py-2.5 text-xs font-semibold text-white">Explore accounts</Link></div> : <div className="divide-y divide-[#e5e9e2] border-y border-[#e5e9e2]">{accounts.slice(0, 5).map((account) => <Link key={account.id} to="/accounts" className="group flex items-center justify-between gap-4 py-5"><span className="flex min-w-0 items-center gap-4"><span className="grid h-11 w-11 shrink-0 place-items-center rounded-full bg-[#eaf2e8] text-[#47764f]"><Landmark className="h-[18px] w-[18px]" /></span><span className="min-w-0"><span className="block truncate text-sm font-semibold text-[#23372a]">{account.type} account</span><span className="mt-1 block text-xs text-[#829084]">•••• {account.accountNumber.slice(-4)} · {account.status.toLowerCase()}</span></span></span><span className="flex items-center gap-3 text-right"><span><span className="block text-sm font-semibold text-[#23372a]">{formatCurrency(Number(account.availableBalance), account.currency)}</span><span className="mt-1 block text-xs text-[#829084]">Available</span></span><ArrowRight className="hidden h-4 w-4 text-[#9bad9d] transition group-hover:translate-x-0.5 sm:block" /></span></Link>)}</div>}</div>
      <aside className="lg:border-l lg:border-[#e5e8df] lg:pl-8"><p className="text-xs font-semibold uppercase tracking-[.15em] text-[#718071]">Made for you</p><h2 className="mt-1 font-display text-2xl font-semibold tracking-tight text-[#17251d]">Banking, simply</h2><div className="mt-5 divide-y divide-[#e5e9e2] border-y border-[#e5e9e2]">{[{ icon: CreditCard, title: 'Your cards', note: 'Manage your cards and payment settings', to: '/cards' }, { icon: Banknote, title: 'Borrowing', note: 'Explore options and track applications', to: '/loans' }, { icon: BadgeCheck, title: 'Your identity', note: 'Keep your profile ready for services', to: '/kyc' }].map(({ icon: Icon, title, note, to }) => <Link key={to} to={to} className="group flex items-start gap-3 py-4"><span className="mt-0.5 text-[#62836a]"><Icon className="h-[18px] w-[18px]" /></span><span className="min-w-0 flex-1"><span className="block text-xs font-semibold text-[#26392c]">{title}</span><span className="mt-1 block text-xs leading-5 text-[#819084]">{note}</span></span><ArrowRight className="mt-1 h-4 w-4 text-[#a0afa0] transition group-hover:translate-x-0.5" /></Link>)}</div><div className="mt-5 rounded-2xl bg-[#edf1e9] p-4"><p className="text-xs font-semibold text-[#304934]">Here when you need us</p><p className="mt-1 text-xs leading-5 text-[#718071]">Find account updates and messages in your inbox.</p><Link to="/notifications" className="mt-3 inline-flex items-center gap-1 text-xs font-semibold text-[#285c3c]">Open inbox <ArrowRight className="h-3.5 w-3.5" /></Link></div></aside>
    </section>
  </div>;
}

function greeting() { const hour = new Date().getHours(); return hour < 12 ? 'morning' : hour < 18 ? 'afternoon' : 'evening'; }
