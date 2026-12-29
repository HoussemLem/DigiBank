import { FormEvent, useCallback, useEffect, useMemo, useState } from 'react';
import { AlertTriangle, CheckCircle2, Clock3, Pencil, Plus, RefreshCw, ShieldAlert, Trash2, X } from 'lucide-react';
import { Button } from '@/components/ui';
import { PageCard, WorkspaceHeading } from '@/components/layout';
import { alertsApi, type BankingAlert } from '@/services/bank';
import { toast } from 'react-hot-toast';

export default function AlertDesk() {
  const blankForm = { category: 'MANUAL_REVIEW', title: '', description: '', severity: 'MEDIUM', accountId: '', clientUserId: '' };
  const [items, setItems] = useState<BankingAlert[]>([]);
  const [stats, setStats] = useState<{ total: number; byStatus: Record<string, number>; bySeverity: Record<string, number> } | null>(null);
  const [status, setStatus] = useState('OPEN');
  const [severity, setSeverity] = useState('');
  const [selected, setSelected] = useState<BankingAlert | null>(null);
  const [resolution, setResolution] = useState('');
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const [editorMode, setEditorMode] = useState<'create' | 'edit' | null>(null);
  const [form, setForm] = useState(blankForm);
  const [confirmDelete, setConfirmDelete] = useState(false);

  const refresh = useCallback(async () => {
    setLoading(true); setError('');
    try {
      const [page, summary] = await Promise.all([alertsApi.list({ status: status || undefined, severity: severity || undefined }), alertsApi.stats()]);
      setItems(page.content); setStats(summary);
      setSelected((current) => current ? page.content.find((item) => item.id === current.id) ?? null : null);
    } catch (err) { setError(err instanceof Error ? err.message : 'Could not load the alert queue.'); }
    finally { setLoading(false); }
  }, [status, severity]);

  useEffect(() => { void refresh(); }, [refresh]);
  const selectedIsInList = useMemo(() => selected && items.some((item) => item.id === selected.id), [selected, items]);

  const act = async (action: 'acknowledge' | 'resolve' | 'reopen') => {
    if (!selected) return;
    if (action === 'resolve' && !resolution.trim()) { toast.error('Add a resolution note before closing this alert.'); return; }
    setBusy(true);
    try {
      const updated = action === 'acknowledge' ? await alertsApi.acknowledge(selected.id)
        : action === 'resolve' ? await alertsApi.resolve(selected.id, resolution.trim())
          : await alertsApi.reopen(selected.id);
      setSelected(updated);
      toast.success(action === 'acknowledge' ? 'Alert assigned to you.' : action === 'resolve' ? 'Alert resolved.' : 'Alert reopened.');
      setResolution(''); await refresh();
    } catch (err) { toast.error(err instanceof Error ? err.message : 'Could not update this alert.'); }
    finally { setBusy(false); }
  };

  const saveAlert = async (event: FormEvent) => {
    event.preventDefault(); setBusy(true);
    const payload = { category: form.category.trim(), title: form.title.trim(), description: form.description.trim(), severity: form.severity,
      accountId: form.accountId.trim() ? Number(form.accountId) : undefined, clientUserId: form.clientUserId.trim() || undefined };
    try {
      const saved = editorMode === 'edit' && selected ? await alertsApi.update(selected.id, payload) : await alertsApi.create(payload);
      setEditorMode(null); setSelected(saved); toast.success(editorMode === 'edit' ? 'Alert updated.' : 'Alert created.'); await refresh();
    } catch (err) { toast.error(err instanceof Error ? err.message : 'Could not save this alert.'); }
    finally { setBusy(false); }
  };

  const deleteAlert = async () => {
    if (!selected) return; setBusy(true);
    try { await alertsApi.remove(selected.id); setSelected(null); setConfirmDelete(false); toast.success('Alert deleted.'); await refresh(); }
    catch (err) { toast.error(err instanceof Error ? err.message : 'Could not delete this alert.'); }
    finally { setBusy(false); }
  };

  const editSelected = () => {
    if (!selected) return;
    setForm({ category: selected.category, title: selected.title, description: selected.description, severity: selected.severity,
      accountId: selected.accountId?.toString() ?? '', clientUserId: selected.clientUserId ?? '' });
    setEditorMode('edit'); setConfirmDelete(false);
  };

  return <div className="space-y-6">
    <WorkspaceHeading eyebrow="Risk operations" title="Banking alerts" description="Review risk signals, assign ownership, and keep a documented resolution trail." action={<div className="flex gap-2"><Button variant="outline" onClick={() => void refresh()}><RefreshCw className={`mr-2 h-4 w-4 ${loading ? 'animate-spin' : ''}`} />Refresh queue</Button><Button onClick={() => { setForm(blankForm); setEditorMode('create'); }}><Plus className="mr-2 h-4 w-4" />Create alert</Button></div>} />
    {error && <div role="alert" className="rounded-xl border border-rose-200 bg-rose-50 p-3 text-xs text-rose-800">{error}</div>}
    {editorMode && <PageCard><div className="mb-4 flex items-center justify-between"><div><h2 className="text-sm font-bold text-slate-900">{editorMode === 'create' ? 'Create an alert case' : 'Edit alert details'}</h2><p className="mt-1 text-xs text-slate-500">Record the banking context for staff review.</p></div><button aria-label="Close alert form" onClick={() => setEditorMode(null)} className="rounded-lg p-2 text-slate-400 hover:bg-slate-100"><X className="h-4 w-4" /></button></div><form onSubmit={(e) => void saveAlert(e)} className="grid gap-3 md:grid-cols-2"><label className="text-[10px] font-bold text-slate-600">Category<input required maxLength={40} value={form.category} onChange={(e) => setForm({ ...form, category: e.target.value })} className={fieldClass} /></label><label className="text-[10px] font-bold text-slate-600">Severity<select value={form.severity} onChange={(e) => setForm({ ...form, severity: e.target.value })} className={fieldClass}><option>LOW</option><option>MEDIUM</option><option>HIGH</option><option>CRITICAL</option></select></label><label className="text-[10px] font-bold text-slate-600 md:col-span-2">Title<input required maxLength={180} value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} className={fieldClass} /></label><label className="text-[10px] font-bold text-slate-600 md:col-span-2">Details<textarea required maxLength={2000} rows={3} value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} className={`${fieldClass} h-auto py-2`} /></label><label className="text-[10px] font-bold text-slate-600">Account ID (optional)<input type="number" min="1" value={form.accountId} onChange={(e) => setForm({ ...form, accountId: e.target.value })} className={fieldClass} /></label><label className="text-[10px] font-bold text-slate-600">Client user ID (optional)<input value={form.clientUserId} onChange={(e) => setForm({ ...form, clientUserId: e.target.value })} className={fieldClass} /></label><div className="flex justify-end gap-2 md:col-span-2"><Button type="button" variant="outline" onClick={() => setEditorMode(null)}>Cancel</Button><Button type="submit" isLoading={busy}>{editorMode === 'create' ? 'Create alert' : 'Save changes'}</Button></div></form></PageCard>}
    <div className="grid gap-3 sm:grid-cols-3">
      <Metric icon={ShieldAlert} label="Open alerts" value={stats?.byStatus?.OPEN ?? 0} tone="amber" />
      <Metric icon={AlertTriangle} label="Critical severity" value={stats?.bySeverity?.CRITICAL ?? 0} tone="rose" />
      <Metric icon={CheckCircle2} label="Resolved cases" value={stats?.byStatus?.RESOLVED ?? 0} tone="green" />
    </div>
    <div className="grid items-start gap-4 xl:grid-cols-[1.15fr_.85fr]">
      <PageCard className="p-0">
        <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 p-5">
          <div><h2 className="text-sm font-bold text-slate-900">Alert queue</h2><p className="mt-1 text-xs text-slate-500">{stats?.total ?? 0} recorded risk signals</p></div>
          <div className="flex gap-2">
            <select aria-label="Filter alert status" value={status} onChange={(e) => setStatus(e.target.value)} className="h-9 rounded-lg border border-slate-200 bg-white px-3 text-xs"><option value="">All statuses</option><option>OPEN</option><option>ACKNOWLEDGED</option><option>RESOLVED</option></select>
            <select aria-label="Filter alert severity" value={severity} onChange={(e) => setSeverity(e.target.value)} className="h-9 rounded-lg border border-slate-200 bg-white px-3 text-xs"><option value="">All severity</option><option>CRITICAL</option><option>HIGH</option><option>MEDIUM</option><option>LOW</option></select>
          </div>
        </div>
        {loading ? <div className="p-10 text-center text-xs text-slate-400">Loading alert queue…</div> : items.length === 0 ? <div className="p-10 text-center"><ShieldAlert className="mx-auto h-7 w-7 text-slate-300" /><p className="mt-3 text-sm font-semibold text-slate-700">No alerts in this view</p><p className="mt-1 text-xs text-slate-400">Risk signals arriving through the banking event stream appear here.</p></div> : <div className="divide-y divide-slate-100">{items.map((item) => <button key={item.id} onClick={() => { setSelected(item); setResolution(''); }} className={`block w-full px-5 py-4 text-left transition hover:bg-slate-50 ${selected?.id === item.id ? 'bg-emerald-50/60' : ''}`}><div className="flex items-start justify-between gap-4"><div className="min-w-0"><div className="flex flex-wrap items-center gap-2"><span className={`rounded-full px-2 py-1 text-[9px] font-bold ${severityTone(item.severity)}`}>{item.severity}</span><span className="text-[10px] font-semibold uppercase tracking-wide text-slate-400">{item.category.replaceAll('_', ' ')}</span>{item.escalatedAt && <span className="rounded-full bg-rose-50 px-2 py-1 text-[9px] font-bold text-rose-700">SLA escalated</span>}</div><p className="mt-2 truncate text-xs font-bold text-slate-900">{item.title}</p><p className="mt-1 line-clamp-2 text-[11px] leading-5 text-slate-500">{item.description}</p></div><span className="shrink-0 text-[10px] text-slate-400">{new Date(item.createdAt).toLocaleString()}</span></div></button>)}</div>}
      </PageCard>
      <PageCard>
        {!selected || !selectedIsInList ? <div className="grid min-h-56 place-items-center text-center"><div><Clock3 className="mx-auto h-7 w-7 text-slate-300" /><p className="mt-3 text-sm font-semibold text-slate-700">Select an alert</p><p className="mt-1 text-xs text-slate-400">Review its signal details and record the next action.</p></div></div> : <>
          <div className="flex items-start justify-between gap-3"><div><p className="text-[10px] font-bold uppercase tracking-[.16em] text-emerald-700">Alert case</p><h2 className="mt-2 text-lg font-bold text-slate-900">{selected.title}</h2></div><div className="flex items-center gap-2"><button aria-label="Edit alert" onClick={editSelected} disabled={selected.status === 'RESOLVED'} className="rounded-lg border border-slate-200 p-2 text-slate-500 hover:bg-slate-50 disabled:opacity-40"><Pencil className="h-3.5 w-3.5" /></button><button aria-label="Delete alert" onClick={() => setConfirmDelete(true)} className="rounded-lg border border-rose-100 p-2 text-rose-600 hover:bg-rose-50"><Trash2 className="h-3.5 w-3.5" /></button><span className={`rounded-full px-2.5 py-1 text-[10px] font-bold ${severityTone(selected.severity)}`}>{selected.severity}</span></div></div>
          {confirmDelete && <div className="mt-4 flex flex-wrap items-center justify-between gap-3 rounded-xl border border-rose-200 bg-rose-50 p-3"><p className="text-xs text-rose-800">Delete this alert case? This cannot be undone.</p><div className="flex gap-2"><Button variant="outline" disabled={busy} onClick={() => setConfirmDelete(false)}>Keep alert</Button><Button disabled={busy} isLoading={busy} onClick={() => void deleteAlert()}>Delete alert</Button></div></div>}
          <p className="mt-4 text-xs leading-6 text-slate-600">{selected.description}</p>
          <dl className="mt-5 divide-y divide-slate-100 rounded-xl border border-slate-100 px-3 text-xs">{[['Status', selected.status], ['Source', selected.sourceService], ['Category', selected.category], ['Account', selected.accountId ? `Account #${selected.accountId}` : 'Not provided'], ['Customer reference', selected.clientUserId ?? 'Not provided'], ['Created', new Date(selected.createdAt).toLocaleString()], ['Assigned to', selected.assignedTo ?? 'Unassigned']].map(([label, value]) => <div key={label} className="flex justify-between gap-4 py-3"><dt className="text-slate-400">{label}</dt><dd className="break-all text-right font-semibold text-slate-700">{value}</dd></div>)}</dl>
          {selected.resolutionNote && <div className="mt-4 rounded-xl bg-emerald-50 p-3 text-xs text-emerald-900"><span className="font-bold">Resolution note</span><p className="mt-1 leading-5">{selected.resolutionNote}</p></div>}
          <div className="mt-5 space-y-3">{selected.status !== 'RESOLVED' ? <>
            {selected.status === 'OPEN' && <Button variant="outline" disabled={busy} onClick={() => void act('acknowledge')}>Acknowledge & assign to me</Button>}
            <label className="block text-[10px] font-bold text-slate-600">Resolution note<textarea value={resolution} onChange={(e) => setResolution(e.target.value)} maxLength={1000} rows={3} placeholder="Record what was checked and why the case can be closed…" className="mt-1.5 w-full resize-y rounded-lg border border-slate-200 p-3 text-xs outline-none focus:border-emerald-300 focus:ring-2 focus:ring-emerald-50" /></label>
            <Button disabled={busy || !resolution.trim()} isLoading={busy} onClick={() => void act('resolve')}>Resolve alert</Button>
          </> : <Button variant="outline" disabled={busy} onClick={() => void act('reopen')}>Reopen case</Button>}</div>
        </>}
      </PageCard>
    </div>
  </div>;
}

function severityTone(severity: string) { return severity === 'CRITICAL' ? 'bg-rose-100 text-rose-800' : severity === 'HIGH' ? 'bg-orange-100 text-orange-800' : severity === 'MEDIUM' ? 'bg-amber-100 text-amber-800' : 'bg-slate-100 text-slate-700'; }
const fieldClass = 'mt-1.5 h-10 w-full rounded-lg border border-slate-200 bg-white px-3 text-xs outline-none focus:border-emerald-300 focus:ring-2 focus:ring-emerald-50';
function Metric({ icon: Icon, label, value, tone }: { icon: typeof ShieldAlert; label: string; value: number; tone: 'amber' | 'rose' | 'green' }) { const colors = { amber: 'bg-amber-50 text-amber-700', rose: 'bg-rose-50 text-rose-700', green: 'bg-emerald-50 text-emerald-700' }; return <PageCard className="flex items-center gap-3"><span className={`grid h-10 w-10 place-items-center rounded-xl ${colors[tone]}`}><Icon className="h-4 w-4" /></span><div><p className="text-[10px] font-semibold text-slate-400">{label}</p><p className="mt-1 text-xl font-bold tracking-tight text-slate-900">{value}</p></div></PageCard>; }
