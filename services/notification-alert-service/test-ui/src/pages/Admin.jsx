import { Fragment, useCallback, useEffect, useState } from 'react';
import { Activity, ChevronDown, ChevronRight, Info, Play, RefreshCw, Save, Trash } from 'lucide-react';
import { useApi } from '../lib/api.js';
import { useSessions } from '../lib/session.jsx';
import {
  DEMO_USERS, NOTIFICATION_STATUSES, PRIORITIES, STATUS_TONES, TYPE_ICONS, formatDateTime, humanize, timeAgo,
} from '../lib/constants.js';
import RequireRole from '../components/RequireRole.jsx';
import DeliveryList from '../components/DeliveryList.jsx';
import { ConfirmDialog, EmptyState, Field, PriorityPill, SkeletonRows, StatusPill } from '../components/ui.jsx';
import { useToast } from '../components/Toast.jsx';

const PAGE_SIZE = 10;

function Bars({ title, counts }) {
  const entries = Object.entries(counts || {});
  const max = Math.max(1, ...entries.map(([, v]) => v));
  return (
    <div className="card">
      <div className="card-header"><h2>{title}</h2></div>
      <div className="card-body bars">
        {entries.map(([status, value]) => (
          <div className="bar-row" key={status}>
            <span>{humanize(status)}</span>
            <span className="bar-track" aria-hidden="true">
              <span className={`bar-fill ${STATUS_TONES[status] || ''}`} style={{ display: 'block', width: `${(value / max) * 100}%` }} />
            </span>
            <span className="num">{value}</span>
          </div>
        ))}
      </div>
    </div>
  );
}

function EditNotification({ n, onSaved }) {
  const api = useApi();
  const toast = useToast();
  const [form, setForm] = useState({ title: n.title, message: n.message, priority: n.priority });
  const [errors, setErrors] = useState({});
  const [busy, setBusy] = useState(false);
  const dirty = form.title !== n.title || form.message !== n.message || form.priority !== n.priority;

  const save = async () => {
    setBusy(true);
    setErrors({});
    try {
      const updated = await api('admin', 'PUT', `/api/notifications/${n.id}`, form);
      toast.success('Notification updated (deliveries already sent are not re-sent).');
      onSaved(updated);
    } catch (e) {
      setErrors(e.fieldErrors);
      toast.error(e.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="stack" style={{ gap: 12 }}>
      <span className="section-title">Edit (admin correction)</span>
      <div className="form-grid">
        <div className="full">
          <Field id={`edit-title-${n.id}`} label="Title" error={errors.title}>
            <input id={`edit-title-${n.id}`} className="input" value={form.title} onChange={(e) => setForm({ ...form, title: e.target.value })} />
          </Field>
        </div>
        <div className="full">
          <Field id={`edit-message-${n.id}`} label="Message" error={errors.message}>
            <textarea id={`edit-message-${n.id}`} className="textarea" rows={3} value={form.message} onChange={(e) => setForm({ ...form, message: e.target.value })} />
          </Field>
        </div>
        <Field id={`edit-priority-${n.id}`} label="Priority">
          <select id={`edit-priority-${n.id}`} className="select" value={form.priority} onChange={(e) => setForm({ ...form, priority: e.target.value })}>
            {PRIORITIES.map((p) => <option key={p} value={p}>{p.toLowerCase()}</option>)}
          </select>
        </Field>
      </div>
      <div className="row">
        <button type="button" className="btn primary sm" onClick={save} disabled={busy || !dirty}>
          <Save aria-hidden="true" /> Save changes
        </button>
      </div>
    </div>
  );
}

function AdminView() {
  const api = useApi();
  const toast = useToast();
  const { sessions } = useSessions();
  const [stats, setStats] = useState(null);
  const [status, setStatus] = useState(null);
  const [page, setPage] = useState(0);
  const [filterStatus, setFilterStatus] = useState('');
  const [filterUser, setFilterUser] = useState('');
  const [list, setList] = useState(null);
  const [error, setError] = useState(null);
  const [openId, setOpenId] = useState(null);
  const [running, setRunning] = useState(false);
  const [toDelete, setToDelete] = useState(null);

  const loadStats = useCallback(async () => {
    try {
      const [s, st] = await Promise.all([
        api('admin', 'GET', '/api/notifications/admin/stats'),
        api('admin', 'GET', '/api/notifications/admin/status'),
      ]);
      setStats(s);
      setStatus(st);
    } catch (e) {
      toast.error(`Stats: ${e.message}`);
    }
  }, [api, toast]);

  const loadList = useCallback(async () => {
    const params = new URLSearchParams({ page, size: PAGE_SIZE });
    if (filterStatus) params.set('status', filterStatus);
    if (filterUser) params.set('userId', filterUser);
    try {
      setList(await api('admin', 'GET', `/api/notifications?${params}`));
      setError(null);
    } catch (e) {
      setError(e.message);
    }
  }, [api, page, filterStatus, filterUser]);

  useEffect(() => {
    loadStats();
  }, [loadStats]);
  useEffect(() => {
    loadList();
  }, [loadList]);

  const refreshAll = async () => {
    await Promise.all([loadStats(), loadList()]);
  };

  const runRetry = async () => {
    setRunning(true);
    try {
      const r = await api('admin', 'POST', '/api/notifications/admin/retry-deliveries');
      toast.success(r.processedCount
        ? `Retry scheduler processed ${r.processedCount} due deliver${r.processedCount === 1 ? 'y' : 'ies'}.`
        : 'Retry scheduler ran: no delivery was due.');
      await refreshAll();
    } catch (e) {
      toast.error(e.message);
    } finally {
      setRunning(false);
    }
  };

  const confirmDelete = async () => {
    const n = toDelete;
    setToDelete(null);
    try {
      await api('admin', 'DELETE', `/api/notifications/${n.id}`);
      toast.success('Notification deleted.');
      await refreshAll();
    } catch (e) {
      toast.error(e.message);
    }
  };

  const userName = (id) => Object.values(sessions).find((s) => s.userId === id)?.username;
  const items = list?.content || [];

  return (
    <>
      <div className="page-header">
        <div>
          <h1>Administration</h1>
          <p>
            Service-wide view as <strong>{sessions.admin?.username}</strong>: counters, the retry scheduler and every
            notification with its deliveries.
          </p>
        </div>
        <div className="row">
          <button type="button" className="btn" onClick={refreshAll}><RefreshCw aria-hidden="true" /> Refresh</button>
          <button type="button" className="btn primary" onClick={runRetry} disabled={running}>
            <Play aria-hidden="true" /> {running ? 'Running…' : 'Run retry scheduler now'}
          </button>
        </div>
      </div>

      <div className="stack">
        <div className="grid-3">
          <div className="card stat">
            <div className="label">Notifications</div>
            <div className="value">{stats ? stats.totalNotifications : '—'}</div>
          </div>
          <div className="card stat">
            <div className="label">Deliveries waiting for a retry</div>
            <div className="value">{stats ? stats.deliveriesByStatus?.PENDING ?? 0 : '—'}</div>
          </div>
          <div className="card stat">
            <div className="label">Service</div>
            <div className="value row" style={{ fontSize: 20 }}>
              <Activity aria-hidden="true" width={20} height={20} /> {status ? humanize(status.status) : '—'}
            </div>
          </div>
        </div>

        {stats && (
          <div className="grid-2">
            <Bars title="Notifications by status" counts={stats.notificationsByStatus} />
            <Bars title="Deliveries by status" counts={stats.deliveriesByStatus} />
          </div>
        )}

        <div className="callout info">
          <Info aria-hidden="true" />
          <span>
            Providers are simulated, so external sends succeed unless the address is invalid. To watch automatic
            retries, start the service with <code>notification.sender.failure-rate=0.5</code>: failed sends come back
            as <em>pending</em> with a growing delay (30 s, 60 s…), and this button processes the ones that are due.
          </span>
        </div>

        <div className="card">
          <div className="card-header">
            <div>
              <h2>All notifications</h2>
              <div className="subtle">{list ? `${list.totalElements} in total` : 'Loading…'}</div>
            </div>
          </div>
          <div className="toolbar">
            <label className="sr-only" htmlFor="admin-status">Status</label>
            <select id="admin-status" className="select" value={filterStatus} onChange={(e) => { setFilterStatus(e.target.value); setPage(0); }}>
              <option value="">All statuses</option>
              {NOTIFICATION_STATUSES.map((s) => <option key={s} value={s}>{humanize(s)}</option>)}
            </select>
            <label className="sr-only" htmlFor="admin-user">User</label>
            <select id="admin-user" className="select" value={filterUser} onChange={(e) => { setFilterUser(e.target.value); setPage(0); }}>
              <option value="">All users</option>
              {Object.values(DEMO_USERS).filter((u) => sessions[u.role]).map((u) => (
                <option key={u.role} value={sessions[u.role].userId}>{u.username}</option>
              ))}
            </select>
          </div>
          {error && <div className="callout danger" style={{ margin: 16 }} role="alert">{error}</div>}
          {!list && !error && <SkeletonRows rows={4} />}
          {list && items.length === 0 && <EmptyState title="No notification matches" />}
          {items.length > 0 && (
            <div className="table-wrap">
              <table className="table">
                <thead>
                  <tr>
                    <th scope="col" style={{ width: 36 }}><span className="sr-only">Expand</span></th>
                    <th scope="col">Notification</th>
                    <th scope="col">User</th>
                    <th scope="col">Priority</th>
                    <th scope="col">Status</th>
                    <th scope="col">Created</th>
                  </tr>
                </thead>
                <tbody>
                  {items.map((n) => {
                    const open = openId === n.id;
                    const Icon = TYPE_ICONS[n.type];
                    return (
                      <Fragment key={n.id}>
                        <tr className={`clickable${open ? ' selected' : ''}`} onClick={() => setOpenId(open ? null : n.id)}>
                          <td>
                            <button type="button" className="icon-btn sm" aria-expanded={open} aria-label={open ? 'Collapse' : 'Expand'} onClick={(e) => { e.stopPropagation(); setOpenId(open ? null : n.id); }}>
                              {open ? <ChevronDown aria-hidden="true" /> : <ChevronRight aria-hidden="true" />}
                            </button>
                          </td>
                          <td className="truncate">
                            <span className="row" style={{ flexWrap: 'nowrap' }}>
                              <Icon aria-hidden="true" width={16} height={16} style={{ flex: 'none', color: 'var(--text-muted)' }} />
                              <span style={{ overflow: 'hidden', textOverflow: 'ellipsis' }}>{n.title}</span>
                            </span>
                          </td>
                          <td>{userName(n.userId) || <span className="mono subtle">{n.userId.slice(0, 8)}…</span>}</td>
                          <td><PriorityPill priority={n.priority} /></td>
                          <td><StatusPill status={n.status} /></td>
                          <td className="subtle" title={formatDateTime(n.createdAt)}>{timeAgo(n.createdAt)}</td>
                        </tr>
                        {open && (
                          <tr>
                            <td colSpan={6} style={{ background: 'var(--surface-2)' }}>
                              <div className="grid-2" style={{ padding: '8px 4px', alignItems: 'start' }}>
                                <DeliveryList notificationId={n.id} role="admin" onChanged={refreshAll} />
                                <div className="stack">
                                  <EditNotification n={n} onSaved={() => loadList()} />
                                  <div className="row">
                                    <span className="subtle mono">source {n.sourceService || '—'} · {n.sourceEventId || '—'}</span>
                                    <span className="topbar-spacer" />
                                    <button type="button" className="btn danger sm" onClick={() => setToDelete(n)}>
                                      <Trash aria-hidden="true" /> Delete
                                    </button>
                                  </div>
                                </div>
                              </div>
                            </td>
                          </tr>
                        )}
                      </Fragment>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
          {list && list.totalPages > 1 && (
            <div className="pagination">
              <span>Page {page + 1} of {list.totalPages}</span>
              <div className="row">
                <button type="button" className="btn sm" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
                <button type="button" className="btn sm" disabled={page + 1 >= list.totalPages} onClick={() => setPage(page + 1)}>Next</button>
              </div>
            </div>
          )}
        </div>
      </div>

      {toDelete && (
        <ConfirmDialog title="Delete this notification?" confirmLabel="Delete" danger onCancel={() => setToDelete(null)} onConfirm={confirmDelete}>
          “{toDelete.title}” and its deliveries are removed for good.
        </ConfirmDialog>
      )}
    </>
  );
}

export default function Admin() {
  return <RequireRole roles={['admin']}>{() => <AdminView />}</RequireRole>;
}
