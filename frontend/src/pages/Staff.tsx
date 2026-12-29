import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import { accountsApi, kycApi, loansApi, notificationTemplatesApi, notificationsApi, transfersApi } from '@/services/bank';
import { useAuth } from '@/hooks/useAuth';
import type { KycRequest, LoanApplication } from '@/types';
import type { NotificationTemplate, Account, Transfer, TransferValidation } from '@/types';
import { ArrowRight, BadgeCheck, Banknote, BriefcaseBusiness, CircleAlert, Clock3, Download, FileClock, RefreshCw, ShieldCheck, UsersRound, Send, Search } from 'lucide-react';
import { Button } from '@/components/ui';
import { PageCard, WorkspaceHeading } from '@/components/layout';
import { formatCurrency, formatDate } from '@/utils/format';
import { toast } from 'react-hot-toast';

export function AgentHome() {
  const { user } = useAuth();
  const [kyc, setKyc] = useState<KycRequest[]>([]);
  const [loans, setLoans] = useState<LoanApplication[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  useEffect(() => {
    let active = true;
    Promise.allSettled([kycApi.list(), loansApi.allApplications()]).then(([kycResult, loanResult]) => {
      if (!active) return;
      const messages: string[] = [];
      if (kycResult.status === 'fulfilled') setKyc(kycResult.value); else messages.push(`Identity reviews: ${kycResult.reason?.message ?? 'unavailable'}`);
      if (loanResult.status === 'fulfilled') setLoans(loanResult.value.content ?? []); else messages.push(`Loan applications: ${loanResult.reason?.message ?? 'unavailable'}`);
      setError(messages.join(' · ')); setLoading(false);
    });
    return () => { active = false; };
  }, []);
  const pendingKyc = kyc.filter((item) => item.status === 'UNDER_REVIEW').length;
  const pendingLoans = loans.filter((item) => ['PENDING', 'UNDER_REVIEW'].includes(item.status)).length;
  return <div className="space-y-7">
    <WorkspaceHeading eyebrow="Service workspace" title={`Welcome back, ${user?.firstName || user?.username || 'team'}.`} description="A focused view of the client requests waiting for your attention." />
    {error && <div className="flex gap-2 rounded-xl border border-amber-200 bg-amber-50 p-3 text-xs text-amber-900"><CircleAlert className="h-4 w-4 shrink-0" />{error}</div>}
    <div className="grid gap-3 sm:grid-cols-3"><QueueMetric icon={BadgeCheck} label="Identity reviews" value={loading ? '—' : String(pendingKyc)} tone="indigo" /><QueueMetric icon={Banknote} label="Loan applications" value={loading ? '—' : String(pendingLoans)} tone="blue" /><QueueMetric icon={ShieldCheck} label="Your role" value="Agent" tone="green" /></div>
    <PageCard className="overflow-hidden p-0"><div className="flex flex-col gap-4 border-b border-slate-100 p-5 sm:flex-row sm:items-center sm:justify-between sm:p-6"><div><h2 className="text-sm font-bold text-slate-900">Review queues</h2><p className="mt-1 text-xs text-slate-400">Open a queue to inspect submissions and record a decision.</p></div><div className="rounded-xl bg-indigo-50 px-3 py-2 text-[10px] font-semibold text-indigo-700"><Clock3 className="mr-1.5 inline h-3.5 w-3.5" />Prioritize oldest submissions</div></div><div className="grid gap-px bg-slate-100 sm:grid-cols-2"><Link to="/team/kyc" className="group bg-white p-5 transition hover:bg-indigo-50/40 sm:p-6"><div className="flex items-center justify-between"><span className="grid h-11 w-11 place-items-center rounded-2xl bg-indigo-50 text-indigo-700"><BadgeCheck className="h-5 w-5" /></span><ArrowRight className="h-4 w-4 text-slate-300 transition group-hover:translate-x-1 group-hover:text-indigo-600" /></div><h3 className="mt-5 text-sm font-bold text-slate-900">Identity verification</h3><p className="mt-1 text-xs leading-5 text-slate-500">Review submitted documents and approve or return a decision with a reason.</p><div className="mt-4 text-xs font-bold text-indigo-700">{loading ? 'Loading queue…' : `${pendingKyc} ready for review`}</div></Link><Link to="/team/loans" className="group bg-white p-5 transition hover:bg-blue-50/40 sm:p-6"><div className="flex items-center justify-between"><span className="grid h-11 w-11 place-items-center rounded-2xl bg-blue-50 text-blue-700"><Banknote className="h-5 w-5" /></span><ArrowRight className="h-4 w-4 text-slate-300 transition group-hover:translate-x-1 group-hover:text-blue-600" /></div><h3 className="mt-5 text-sm font-bold text-slate-900">Loan applications</h3><p className="mt-1 text-xs leading-5 text-slate-500">Take ownership of an application, review the request, then record an approval decision.</p><div className="mt-4 text-xs font-bold text-blue-700">{loading ? 'Loading queue…' : `${pendingLoans} open applications`}</div></Link></div></PageCard>
    <PageCard><div className="flex items-start gap-3"><span className="grid h-9 w-9 place-items-center rounded-xl bg-slate-100 text-slate-600"><BriefcaseBusiness className="h-4 w-4" /></span><div><h2 className="text-xs font-bold text-slate-900">Client operations</h2><p className="mt-1 max-w-2xl text-[11px] leading-5 text-slate-500">Manage account service requests and send approved client notifications from the dedicated staff tools.</p></div></div><div className="mt-4 flex gap-2"><Link to="/team/accounts" className="rounded-full bg-[#285c3c] px-4 py-2 text-xs font-semibold text-white">Account &amp; transfer desk</Link><Link to="/team/notifications" className="rounded-full border border-slate-200 px-4 py-2 text-xs font-semibold text-slate-700">Client notifications</Link></div></PageCard>
  </div>;
}

export function AgentKycQueue() {
  const { user } = useAuth();
  const [items, setItems] = useState<KycRequest[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [busyId, setBusyId] = useState('');
  const [rejectId, setRejectId] = useState('');
  const [reason, setReason] = useState('');
  const refresh = useCallback(async () => {
    setLoading(true); setError('');
    try { setItems(await kycApi.list()); }
    catch (err) { setError(err instanceof Error ? err.message : 'Could not load identity requests.'); }
    finally { setLoading(false); }
  }, []);
  useEffect(() => { void refresh(); }, [refresh]);
  const approve = async (id: string) => { setBusyId(id); try { await kycApi.approve(id, user?.username ?? 'agent'); toast.success('Identity request approved.'); await refresh(); } catch (err) { toast.error(err instanceof Error ? err.message : 'Approval failed.'); } finally { setBusyId(''); } };
  const startReview = async (id: string) => { setBusyId(id); try { await kycApi.startAgentReview(id); toast.success('Identity review started.'); await refresh(); } catch (err) { toast.error(err instanceof Error ? err.message : 'Could not start identity review.'); } finally { setBusyId(''); } };
  const downloadDocument = async (requestId: string, index: number, fileName: string) => { try { const blob = await kycApi.downloadDocument(requestId, index); const url = URL.createObjectURL(blob); const anchor = document.createElement('a'); anchor.href = url; anchor.download = fileName; anchor.click(); URL.revokeObjectURL(url); } catch (err) { toast.error(err instanceof Error ? err.message : 'Could not download this document.'); } };
  const reject = async (id: string) => { if (reason.trim().length < 5) return; setBusyId(id); try { await kycApi.reject(id, user?.username ?? 'agent', reason.trim()); toast.success('Decision recorded.'); setRejectId(''); setReason(''); await refresh(); } catch (err) { toast.error(err instanceof Error ? err.message : 'Could not reject request.'); } finally { setBusyId(''); } };
  const reviewItems = items.filter((item) => ['PENDING', 'UNDER_REVIEW'].includes(item.status));
  return <div className="space-y-6"><WorkspaceHeading eyebrow="Client verification" title="Identity review queue" description="After receiving a client’s documents through the bank’s secure channel, start the review and record a clear decision." action={<Button variant="outline" onClick={() => void refresh()}><RefreshCw className="mr-2 h-4 w-4" />Refresh queue</Button>} />
    {error && <ErrorBanner message={error} />}
    <PageCard className="overflow-hidden p-0"><div className="flex items-center justify-between border-b border-slate-100 px-5 py-4 sm:px-6"><div><h2 className="text-sm font-bold text-slate-900">Open cases <span className="ml-1 rounded-full bg-indigo-50 px-2 py-0.5 text-[10px] text-indigo-700">{reviewItems.length}</span></h2><p className="mt-1 text-[10px] text-slate-400">Start review after documents have been received through the bank’s secure channel.</p></div><UsersRound className="h-5 w-5 text-slate-300" /></div>
      {loading ? <Loading /> : reviewItems.length === 0 ? <EmptyQueue label="No identity requests are waiting for review." /> : <div className="divide-y divide-slate-100">{reviewItems.map((item) => <div key={item.id} className="p-5 sm:px-6"><div className="flex flex-col gap-4 md:flex-row md:items-center md:justify-between"><div className="flex min-w-0 items-start gap-3"><div className="grid h-10 w-10 shrink-0 place-items-center rounded-xl bg-indigo-50 text-indigo-700"><BadgeCheck className="h-4 w-4" /></div><div className="min-w-0"><div className="flex flex-wrap items-center gap-2"><h3 className="text-xs font-bold text-slate-900">Client {item.userId}</h3><StatusPill value={item.status} /></div><p className="mt-1 text-[10px] text-slate-400">Case {item.id}{item.submittedAt ? ` · Submitted ${formatDate(item.submittedAt)}` : ''}</p><p className="mt-2 text-[11px] text-slate-600">{item.documents?.length ?? 0} supporting documents</p></div></div><div className="flex flex-wrap gap-2">{item.status === 'PENDING' && <Button size="sm" isLoading={busyId === item.id} onClick={() => void startReview(item.id)}>Start review</Button>}{item.status === 'UNDER_REVIEW' && <><Button size="sm" isLoading={busyId === item.id} onClick={() => void approve(item.id)} className="bg-emerald-600 hover:bg-emerald-700">Approve case</Button><Button size="sm" variant="outline" onClick={() => { setRejectId(rejectId === item.id ? '' : item.id); setReason(''); }}>Request changes</Button></>}</div></div>
        {item.documents?.length ? <div className="ml-13 mt-3 flex flex-wrap gap-2">{item.documents.map((document, index) => <button key={`${document.fileName}-${index}`} onClick={() => void downloadDocument(item.id, index, document.fileName)} className="inline-flex items-center gap-2 rounded-lg bg-slate-50 px-2.5 py-1.5 text-left text-[10px] text-slate-600 hover:bg-indigo-50 hover:text-indigo-700"><Download className="h-3 w-3" />{document.fileName} · {document.type}</button>)}</div> : null}
        {rejectId === item.id && <div className="mt-4 rounded-xl border border-amber-200 bg-amber-50 p-3"><label className="mb-2 block text-[11px] font-bold text-amber-950">Reason for requesting changes</label><div className="flex flex-col gap-2 sm:flex-row"><input value={reason} onChange={(event) => setReason(event.target.value)} minLength={5} className="h-10 flex-1 rounded-lg border border-amber-200 bg-white px-3 text-xs outline-none focus:ring-2 focus:ring-amber-300" placeholder="Explain what needs to be corrected" /><Button size="sm" disabled={reason.trim().length < 5} isLoading={busyId === item.id} onClick={() => void reject(item.id)}>Record decision</Button></div></div>}</div>)}</div>}
    </PageCard></div>;
}

export function AgentLoanDesk() {
  const [items, setItems] = useState<LoanApplication[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [busyId, setBusyId] = useState<number | null>(null);
  const [decisionId, setDecisionId] = useState<number | null>(null);
  const [comment, setComment] = useState('');
  const refresh = useCallback(async () => { setLoading(true); setError(''); try { const result = await loansApi.allApplications(); setItems(result.content ?? []); } catch (err) { setError(err instanceof Error ? err.message : 'Could not load loan applications.'); } finally { setLoading(false); } }, []);
  useEffect(() => { void refresh(); }, [refresh]);
  const startReview = async (id: number) => { setBusyId(id); try { await loansApi.startReview(id); toast.success('Application moved into review.'); await refresh(); } catch (err) { toast.error(err instanceof Error ? err.message : 'Could not start review.'); } finally { setBusyId(null); } };
  const decide = async (approved: boolean) => { if (decisionId == null) return; setBusyId(decisionId); try { await loansApi.decide(decisionId, approved, comment); toast.success(approved ? 'Loan application approved.' : 'Loan application declined.'); setDecisionId(null); setComment(''); await refresh(); } catch (err) { toast.error(err instanceof Error ? err.message : 'Decision could not be saved.'); } finally { setBusyId(null); } };
  return <div className="space-y-6"><WorkspaceHeading eyebrow="Credit operations" title="Loan applications" description="Review requests, check the requested terms, and record an agent decision." action={<Button variant="outline" onClick={() => void refresh()}><RefreshCw className="mr-2 h-4 w-4" />Refresh</Button>} />{error && <ErrorBanner message={error} />}
    <PageCard className="overflow-hidden p-0"><div className="border-b border-slate-100 px-5 py-4 sm:px-6"><h2 className="text-sm font-bold text-slate-900">Application pipeline</h2><p className="mt-1 text-[10px] text-slate-400">Status changes are applied by the loan service.</p></div>{loading ? <Loading /> : items.length === 0 ? <EmptyQueue label="No loan applications found." /> : <div className="divide-y divide-slate-100">{items.map((item) => <div key={item.id} className="p-5 sm:px-6"><div className="flex flex-col gap-4 xl:flex-row xl:items-center xl:justify-between"><div className="grid flex-1 gap-3 sm:grid-cols-2 lg:grid-cols-4"><DataPoint label="Applicant" value={`Client #${item.applicantId}`} /><DataPoint label="Product" value={item.productName || item.productCode || `Product #${item.productId}`} /><DataPoint label="Requested amount" value={formatCurrency(Number(item.requestedAmount), 'TND')} /><DataPoint label="Term / monthly" value={`${item.durationMonths} months${item.monthlyPayment ? ` · ${formatCurrency(Number(item.monthlyPayment), 'TND')}` : ''}`} /></div><div className="flex items-center gap-2"><StatusPill value={item.status} />{item.status === 'SUBMITTED' && <Button size="sm" isLoading={busyId === item.id} onClick={() => void startReview(item.id)}>Start review</Button>}{item.status === 'UNDER_REVIEW' && <Button size="sm" onClick={() => { setDecisionId(item.id); setComment(''); }}>Record decision</Button>}</div></div><div className="mt-3 text-[10px] text-slate-400">Submitted {formatDate(item.submittedAt)} · Account #{item.accountId} · {item.purpose}</div>{decisionId === item.id && <div className="mt-4 rounded-xl border border-indigo-100 bg-indigo-50/60 p-3"><label className="mb-2 block text-[11px] font-bold text-slate-800">Decision note <span className="font-normal text-slate-500">(optional)</span></label><div className="flex flex-col gap-2 sm:flex-row"><input value={comment} onChange={(event) => setComment(event.target.value)} maxLength={500} className="h-10 flex-1 rounded-lg border border-slate-200 bg-white px-3 text-xs outline-none focus:ring-2 focus:ring-indigo-200" placeholder="Add a short note for the application history" /><Button size="sm" isLoading={busyId === item.id} onClick={() => void decide(true)}>Approve</Button><Button size="sm" variant="outline" isLoading={busyId === item.id} onClick={() => void decide(false)}>Decline</Button><Button size="sm" variant="ghost" onClick={() => setDecisionId(null)}>Close</Button></div></div>}</div>)}</div>}</PageCard></div>;
}

export function AgentOperations() {
  const [accounts, setAccounts] = useState<Account[]>([]);
  const [transfers, setTransfers] = useState<Transfer[]>([]);
  const [accountSearch, setAccountSearch] = useState('');
  const [statusFilter, setStatusFilter] = useState('');
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');
  const [transferChecksById, setTransferChecksById] = useState<Record<number, TransferValidation[]>>({});
  const [expandedTransferChecks, setExpandedTransferChecks] = useState<number | null>(null);
  const [accountAction, setAccountAction] = useState<{ kind: 'money'; account: Account; mode: 'credit' | 'debit' | 'reserve' } | { kind: 'type'; account: Account } | { kind: 'reservation'; mode: 'capture' | 'release' } | { kind: 'close'; account: Account } | null>(null);
  const [actionValue, setActionValue] = useState('');
  const refresh = useCallback(async () => {
    setLoading(true); setError('');
    const [accountResult, transferResult] = await Promise.allSettled([accountsApi.search({ size: 50 }), transfersApi.list(statusFilter ? { status: statusFilter } : undefined)]);
    if (accountResult.status === 'fulfilled') setAccounts(accountResult.value.content ?? []);
    if (transferResult.status === 'fulfilled') setTransfers(transferResult.value);
    const failures = [accountResult.status === 'rejected' && 'accounts', transferResult.status === 'rejected' && 'transfers'].filter(Boolean);
    setError(failures.length ? `Could not load ${failures.join(' or ')}.` : ''); setLoading(false);
  }, [statusFilter]);
  useEffect(() => { void refresh(); }, [refresh]);
  const operation = async (work: () => Promise<unknown>, label: string) => { try { await work(); toast.success(label); await refresh(); } catch (err) { setError(err instanceof Error ? err.message : 'The operation could not be completed.'); } };
  const loadTransferChecks = async (id: number) => {
    setExpandedTransferChecks(id);
    try { const checks = await transfersApi.validations(id); setTransferChecksById((current) => ({ ...current, [id]: checks })); }
    catch (err) { setError(err instanceof Error ? err.message : 'Could not load the transfer review details.'); }
  };
  const validateTransfer = async (id: number) => {
    try {
      const result = await transfersApi.validate(id);
      if (result.status === 'REJECTED') {
        const checks = await transfersApi.validations(id);
        setTransferChecksById((current) => ({ ...current, [id]: checks }));
        setExpandedTransferChecks(id);
        toast.error('This transfer needs attention. Review the checks shown below it.');
      } else if (result.status === 'AWAITING_APPROVAL') {
        setTransferChecksById((current) => { const next = { ...current }; delete next[id]; return next; });
        toast.success('Transfer checks passed. A second approval is required.');
      } else {
        setTransferChecksById((current) => { const next = { ...current }; delete next[id]; return next; });
        toast.success('Transfer checks passed. It is ready to execute.');
      }
      await refresh();
    } catch (err) {
      setError(err instanceof Error ? err.message : 'We couldn’t review this transfer. Please refresh and try again.');
    }
  };
  const searchAccount = async () => { if (!accountSearch.trim()) { await refresh(); return; } try { const account = await accountsApi.byNumber(accountSearch.trim()); setAccounts([account]); } catch (err) { setError(err instanceof Error ? err.message : 'Account not found.'); } };
  const openMoneyDialog = (account: Account, mode: 'credit' | 'debit' | 'reserve') => { setActionValue(''); setAccountAction({ kind: 'money', account, mode }); };
  const openReservationDialog = (mode: 'capture' | 'release') => { setActionValue(''); setAccountAction({ kind: 'reservation', mode }); };
  const submitAccountAction = () => {
    const action = accountAction;
    if (!action) return;
    if (action.kind === 'money') {
      const amount = Number(actionValue);
      if (!Number.isFinite(amount) || amount <= 0) { setError('Enter an amount greater than zero.'); return; }
      const reference = `AGENT-${Date.now()}`;
      const { account, mode } = action;
      void operation(() => mode === 'credit' ? accountsApi.credit(account.id, { amount, reference, currency: account.currency }) : mode === 'debit' ? accountsApi.debit(account.id, { amount, reference, currency: account.currency }) : accountsApi.reserve(account.id, { amount, reference, currency: account.currency, ttlMinutes: 30 }), `${mode[0].toUpperCase()}${mode.slice(1)} recorded.`);
    } else if (action.kind === 'type') {
      if (!actionValue.trim()) { setError('Enter an account type.'); return; }
      void operation(() => accountsApi.update(action.account.id, { type: actionValue.trim() }), 'Account updated.');
    } else if (action.kind === 'reservation') {
      const reference = actionValue.trim();
      if (!reference) { setError('Enter a reservation reference.'); return; }
      void operation(() => action.mode === 'capture' ? accountsApi.captureReservation(reference) : accountsApi.releaseReservation(reference), `Reservation ${action.mode}d.`);
    } else {
      void operation(() => accountsApi.close(action.account.id, 'Closed by bank agent'), 'Account closed.');
    }
    setAccountAction(null);
  };
  const actionTitle = !accountAction ? '' : accountAction.kind === 'money' ? `${accountAction.mode[0].toUpperCase()}${accountAction.mode.slice(1)} account` : accountAction.kind === 'type' ? 'Change account type' : accountAction.kind === 'reservation' ? `${accountAction.mode === 'capture' ? 'Capture' : 'Release'} reservation` : 'Close account';
  return <div className="space-y-6"><WorkspaceHeading eyebrow="Client operations" title="Account & transfer desk" description="Find client accounts, assist with account operations, and review transfer processing." action={<Button variant="outline" onClick={() => void refresh()} isLoading={loading}><RefreshCw className="mr-2 h-4 w-4" />Refresh</Button>} />{error && <ErrorBanner message={error} />}
    <PageCard><div className="flex flex-col gap-3 sm:flex-row"><div className="flex flex-1 gap-2"><input value={accountSearch} onChange={(event) => setAccountSearch(event.target.value)} className="h-10 flex-1 rounded-xl border border-slate-200 px-3 text-sm" placeholder="Search by full account number" /><Button onClick={() => void searchAccount()}><Search className="mr-2 h-4 w-4" />Search</Button></div><select value={statusFilter} onChange={(event) => setStatusFilter(event.target.value)} className="h-10 rounded-xl border border-slate-200 bg-white px-3 text-sm"><option value="">All transfer statuses</option><option>PENDING</option><option>AWAITING_APPROVAL</option><option>VALIDATED</option><option>COMPLETED</option><option>FAILED</option><option>CANCELLED</option></select></div></PageCard>
    <PageCard className="overflow-hidden p-0"><div className="border-b border-slate-100 px-5 py-4"><h2 className="text-base font-semibold">Client accounts</h2><p className="mt-1 text-xs text-slate-500">Account search and service operations</p></div>{loading ? <Loading /> : accounts.length === 0 ? <EmptyQueue label="No accounts found." /> : <div className="divide-y divide-slate-100">{accounts.map((account) => <div key={account.id} className="flex flex-col gap-3 px-5 py-4 xl:flex-row xl:items-center xl:justify-between"><div><p className="text-sm font-semibold">{account.type} · {account.accountNumber}</p><p className="mt-1 text-xs text-slate-500">Client #{account.ownerId} · {account.status} · Available {formatCurrency(Number(account.availableBalance), account.currency)}</p></div><div className="flex flex-wrap gap-2"><Button size="sm" variant="outline" onClick={() => { setActionValue(account.type); setAccountAction({ kind: 'type', account }); }}>Change type</Button>{account.status === 'FROZEN' ? <Button size="sm" variant="outline" onClick={() => void operation(() => accountsApi.unfreeze(account.id, 'Reviewed by bank agent'), 'Account unfrozen.')}>Unfreeze</Button> : <Button size="sm" variant="outline" onClick={() => void operation(() => accountsApi.freeze(account.id, 'Agent review'), 'Account frozen.')}>Freeze</Button>}<Button size="sm" variant="outline" onClick={() => openMoneyDialog(account, 'credit')}>Credit</Button><Button size="sm" variant="outline" onClick={() => openMoneyDialog(account, 'debit')}>Debit</Button><Button size="sm" variant="outline" onClick={() => openMoneyDialog(account, 'reserve')}>Reserve funds</Button><Button size="sm" variant="outline" onClick={() => setAccountAction({ kind: 'close', account })}>Close account</Button></div></div>)}</div>}<div className="flex flex-wrap gap-2 border-t border-slate-100 px-5 py-4"><Button size="sm" variant="outline" onClick={() => openReservationDialog('capture')}>Capture reservation</Button><Button size="sm" variant="outline" onClick={() => openReservationDialog('release')}>Release reservation</Button></div></PageCard>
    <PageCard className="overflow-hidden p-0"><div className="border-b border-slate-100 px-5 py-4"><h2 className="text-base font-semibold">Transfer queue</h2><p className="mt-1 text-xs text-slate-500">Validate, approve high-value requests, and execute eligible transfers</p></div>{transfers.length ? <div className="divide-y divide-slate-100">{transfers.map((transfer) => <div key={transfer.id} className="px-5 py-4"><div className="flex flex-wrap items-center justify-between gap-3"><div><p className="text-sm font-semibold">{transfer.reference} · {formatCurrency(Number(transfer.amount), transfer.currency)}</p><p className="mt-1 text-xs text-slate-500">{transfer.status} · Client {transfer.clientId} · {formatDate(transfer.createdAt)}</p></div><div className="flex gap-2">{transfer.status === 'PENDING' && <Button size="sm" onClick={() => void validateTransfer(transfer.id)}>Validate</Button>}{transfer.status === 'AWAITING_APPROVAL' && <Button size="sm" onClick={() => void operation(() => transfersApi.approveHighValue(transfer.id), 'High-value transfer approved.')}>Approve transfer</Button>}{transfer.status === 'VALIDATED' && <Button size="sm" onClick={() => void operation(() => transfersApi.execute(transfer.id), 'Transfer executed.')}>Execute</Button>}{transfer.status === 'REJECTED' && <Button size="sm" variant="outline" onClick={() => { if (expandedTransferChecks === transfer.id) setExpandedTransferChecks(null); else void loadTransferChecks(transfer.id); }}>{expandedTransferChecks === transfer.id ? 'Hide checks' : 'View checks'}</Button>}{['PENDING', 'AWAITING_APPROVAL', 'VALIDATED'].includes(transfer.status) && <Button size="sm" variant="outline" onClick={() => void operation(() => transfersApi.cancel(transfer.id, 'Cancelled by bank agent'), 'Transfer cancelled.')}>Cancel</Button>}</div></div>{expandedTransferChecks === transfer.id && <div className="mt-3 rounded-xl border border-rose-100 bg-rose-50/60 px-4 py-3"><p className="mb-2 text-[11px] font-bold text-rose-900">Transfer review checks</p>{(transferChecksById[transfer.id] ?? []).map((check) => <p key={check.id} className={`py-1 text-[11px] ${check.passed ? 'text-emerald-800' : 'text-rose-800'}`}><span className="font-semibold">{check.passed ? 'Passed' : 'Needs attention'} · {check.checkType.replaceAll('_', ' ').toLowerCase()}</span>{check.reason ? ` — ${check.reason}` : ''}</p>)}</div>}</div>)}</div> : <EmptyQueue label="No transfers match this filter." />}</PageCard>
    {accountAction && <StaffModal title={actionTitle} onClose={() => setAccountAction(null)}><div className="space-y-4">{accountAction.kind === 'money' && <><p className="text-xs leading-5 text-slate-500">{accountAction.mode === 'reserve' ? 'Reserve funds for 30 minutes.' : `${actionTitle} in ${accountAction.account.currency}.`}</p><StaffField label={`Amount (${accountAction.account.currency})`}><input autoFocus type="number" min="0.01" step="0.01" value={actionValue} onChange={(event) => setActionValue(event.target.value)} className={staffInputClass} placeholder="0.00" /></StaffField></>}{accountAction.kind === 'type' && <StaffField label="Account type"><select autoFocus value={actionValue} onChange={(event) => setActionValue(event.target.value)} className={staffInputClass}>{['CHECKING', 'SAVINGS', 'INVESTMENT'].map((type) => <option key={type}>{type}</option>)}</select></StaffField>}{accountAction.kind === 'reservation' && <StaffField label="Reservation reference"><input autoFocus value={actionValue} onChange={(event) => setActionValue(event.target.value)} className={staffInputClass} placeholder="Enter the reservation reference" /></StaffField>}{accountAction.kind === 'close' && <p className="text-sm leading-6 text-slate-600">Close account {accountAction.account.accountNumber}? The account service requires its balance to be zero.</p>}<div className="flex justify-end gap-2 pt-2"><Button variant="outline" onClick={() => setAccountAction(null)}>Cancel</Button><Button onClick={submitAccountAction} className={accountAction.kind === 'close' ? 'bg-rose-700 hover:bg-rose-800' : ''}>{accountAction.kind === 'close' ? 'Close account' : 'Continue'}</Button></div></div></StaffModal>}
  </div>;
}

export function AgentNotifications() {
  const [templates, setTemplates] = useState<NotificationTemplate[]>([]);
  const [clientIds, setClientIds] = useState<string[]>([]);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [preview, setPreview] = useState<{ subject?: string; body?: string } | null>(null);
  const [form, setForm] = useState({ userId: '', templateCode: '', language: 'en', type: 'SYSTEM', priority: 'MEDIUM', variables: {} as Record<string, string> });
  const refresh = useCallback(async () => {
    setLoading(true); setError('');
    const [templateResult, clientResult] = await Promise.allSettled([
      notificationTemplatesApi.list({ active: true, size: 100 }),
      kycApi.list(),
    ]);
    if (templateResult.status === 'fulfilled') setTemplates(templateResult.value.content ?? []);
    else setError(templateResult.reason instanceof Error ? templateResult.reason.message : 'Could not load notification templates.');
    if (clientResult.status === 'fulfilled') setClientIds([...new Set(clientResult.value.map((item) => item.userId).filter(isUuid))]);
    else if (templateResult.status === 'fulfilled') setError('Could not load the client list. Refresh and try again.');
    setLoading(false);
  }, []);
  useEffect(() => { void refresh(); }, [refresh]);
  const selectedTemplate = templates.find((item) => item.code === form.templateCode);
  const templateFields = selectedTemplate ? [...new Set(`${selectedTemplate.subject ?? ''}\n${selectedTemplate.body ?? ''}`.matchAll(/\{\{\s*([\w.-]+)\s*\}\}/g))].map((match) => match[1]) : [];
  const send = async (event: React.FormEvent) => { event.preventDefault(); if (!selectedTemplate) return; setBusy(true); setError(''); try { await notificationsApi.send({ userId: form.userId, templateCode: form.templateCode, language: form.language, type: form.type, priority: form.priority, variables: form.variables }); toast.success('Notification sent to the delivery service.'); setPreview(null); } catch (err) { setError(err instanceof Error ? err.message : 'Could not send this notification.'); } finally { setBusy(false); } };
  const showPreview = async () => { if (!selectedTemplate) return; try { setPreview(await notificationTemplatesApi.preview(selectedTemplate.id, form.variables)); } catch (err) { setError(err instanceof Error ? err.message : 'Could not preview this template.'); } };
  return <div className="space-y-6"><WorkspaceHeading eyebrow="Client communications" title="Send a notification" description="Choose an approved message template, preview it, and send a client update." action={<Button variant="outline" onClick={() => void refresh()}><RefreshCw className="mr-2 h-4 w-4" />Refresh templates</Button>} />{error && <ErrorBanner message={error} />}
    <div className="grid gap-5 lg:grid-cols-[1fr_.8fr]"><PageCard><form onSubmit={(event) => void send(event)} className="space-y-4"><Field label="Client"><select className={inputClass} required value={form.userId} onChange={(event) => setForm({ ...form, userId: event.target.value })}><option value="">{clientIds.length ? 'Choose a client' : 'No client profiles available'}</option>{clientIds.map((id) => <option key={id} value={id}>Client · {id}</option>)}</select></Field>{!loading && clientIds.length === 0 && <p className="-mt-2 text-[10px] leading-4 text-amber-700">The available demo records use non-UUID IDs and cannot receive notifications. Select a client with a real DigiBank profile.</p>}<Field label="Approved template"><select className={inputClass} required value={form.templateCode} onChange={(event) => { const template = templates.find((item) => item.code === event.target.value); setForm({ ...form, templateCode: event.target.value, type: template?.notificationType ?? form.type, language: template?.language ?? form.language, variables: {} }); setPreview(null); }}><option value="">Select a template</option>{templates.map((item) => <option key={item.id} value={item.code}>{item.code} · {item.channel} · {item.language}</option>)}</select></Field><Field label="Priority"><select className={inputClass} value={form.priority} onChange={(event) => setForm({ ...form, priority: event.target.value })}>{['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'].map((priority) => <option key={priority}>{priority}</option>)}</select></Field>{templateFields.length > 0 ? <div className="space-y-3 rounded-xl border border-slate-100 bg-[#fafbf9] p-4"><div><h3 className="text-xs font-bold text-slate-800">Message details</h3><p className="mt-1 text-[10px] text-slate-500">Fill in the details needed by this message.</p></div>{templateFields.map((key) => <Field key={key} label={humanizeField(key)}><input className={inputClass} required value={form.variables[key] ?? ''} onChange={(event) => setForm({ ...form, variables: { ...form.variables, [key]: event.target.value } })} placeholder={`Enter ${humanizeField(key).toLowerCase()}`} /></Field>)}</div> : selectedTemplate ? <p className="rounded-xl bg-emerald-50 px-3 py-2 text-xs text-emerald-800">This template does not need any extra details.</p> : null}<div className="flex justify-end gap-2"><Button type="button" variant="outline" onClick={() => void showPreview()} disabled={!selectedTemplate}>Preview</Button><Button type="submit" disabled={!form.userId || !selectedTemplate} isLoading={busy}><Send className="mr-2 h-4 w-4" />Send notification</Button></div></form></PageCard><PageCard><h2 className="font-display text-lg font-semibold">Message preview</h2>{preview ? <div className="mt-4 rounded-xl bg-[#f6f7f3] p-4"><p className="text-sm font-semibold">{preview.subject || 'Message'}</p><p className="mt-3 whitespace-pre-wrap text-sm leading-6 text-slate-600">{preview.body}</p></div> : <p className="mt-3 text-sm leading-6 text-slate-500">Preview the selected template with its details before sending.</p>}{loading && <p className="mt-4 text-xs text-slate-400">Loading approved templates…</p>}</PageCard></div>
  </div>;
}

function QueueMetric({ icon: Icon, label, value, tone }: { icon: typeof BadgeCheck; label: string; value: string; tone: 'indigo' | 'blue' | 'green' }) { const styles = { indigo: 'bg-indigo-50 text-indigo-700', blue: 'bg-blue-50 text-blue-700', green: 'bg-emerald-50 text-emerald-700' }; return <PageCard className="flex items-center gap-3"><span className={`grid h-10 w-10 place-items-center rounded-xl ${styles[tone]}`}><Icon className="h-4 w-4" /></span><div><p className="text-[10px] font-semibold text-slate-400">{label}</p><p className="mt-1 text-xl font-bold tracking-tight text-slate-900">{value}</p></div></PageCard>; }
function StatusPill({ value }: { value: string }) { const style = value === 'VERIFIED' || value === 'APPROVED' || value === 'DISBURSED' ? 'bg-emerald-50 text-emerald-700' : value === 'REJECTED' || value === 'CANCELLED' ? 'bg-rose-50 text-rose-700' : value === 'UNDER_REVIEW' ? 'bg-blue-50 text-blue-700' : 'bg-amber-50 text-amber-700'; return <span className={`inline-flex rounded-full px-2.5 py-1 text-[9px] font-bold uppercase tracking-wide ${style}`}>{value.replace('_', ' ')}</span>; }
function ErrorBanner({ message }: { message: string }) { return <div className="flex gap-2 rounded-xl border border-rose-200 bg-rose-50 p-3 text-xs leading-5 text-rose-800"><CircleAlert className="h-4 w-4 shrink-0" />{message}</div>; }
function Loading() { return <div className="flex items-center justify-center gap-2 p-12 text-xs font-medium text-slate-400"><RefreshCw className="h-4 w-4 animate-spin" />Loading queue</div>; }
function EmptyQueue({ label }: { label: string }) { return <div className="grid justify-items-center px-5 py-14 text-center"><span className="grid h-11 w-11 place-items-center rounded-2xl bg-slate-50 text-slate-400"><FileClock className="h-5 w-5" /></span><p className="mt-3 text-xs font-bold text-slate-700">{label}</p><p className="mt-1 text-[10px] text-slate-400">New submissions will appear here.</p></div>; }
function DataPoint({ label, value }: { label: string; value: string }) { return <div><p className="text-[9px] font-semibold uppercase tracking-wide text-slate-400">{label}</p><p className="mt-1 text-xs font-bold text-slate-800">{value}</p></div>; }
function humanizeField(value: string) { return value.replace(/[._-]+/g, ' ').replace(/([a-z])([A-Z])/g, '$1 $2').replace(/\b\w/g, (letter) => letter.toUpperCase()); }
function isUuid(value: string) { return /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(value); }
const staffInputClass = 'mt-1.5 h-10 w-full rounded-lg border border-slate-200 bg-white px-3 text-sm outline-none focus:border-emerald-300 focus:ring-2 focus:ring-emerald-100';
function StaffField({ label, children }: { label: string; children: React.ReactNode }) { return <label className="block text-xs font-semibold text-slate-700">{label}{children}</label>; }
function StaffModal({ title, onClose, children }: { title: string; onClose: () => void; children: React.ReactNode }) { return <div className="fixed inset-0 z-50 grid place-items-center bg-slate-950/45 p-4" role="dialog" aria-modal="true" aria-label={title}><div className="w-full max-w-md rounded-2xl border border-white/70 bg-white p-5 shadow-2xl sm:p-6"><div className="mb-5 flex items-center justify-between"><h2 className="font-display text-lg font-semibold text-[#26392c]">{title}</h2><button type="button" onClick={onClose} className="grid h-8 w-8 place-items-center rounded-full text-lg text-slate-400 transition hover:bg-slate-100 hover:text-slate-700" aria-label="Close dialog">×</button></div>{children}</div></div>; }
const inputClass = 'mt-1.5 h-10 w-full rounded-lg border border-slate-200 bg-white px-3 text-xs outline-none focus:border-indigo-300 focus:ring-2 focus:ring-indigo-100';
function Field({ label, children }: { label: string; children: React.ReactNode }) { return <label className="block text-[10px] font-bold text-slate-600">{label}{children}</label>; }
