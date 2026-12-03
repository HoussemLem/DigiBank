import { useCallback, useEffect, useRef, useState } from 'react';
import { CheckCheck, Eye, EyeOff, Inbox as InboxIcon, RefreshCw, Trash } from 'lucide-react';
import { useApi } from '../lib/api.js';
import { usePolling } from '../lib/hooks.js';
import { useSessions } from '../lib/session.jsx';
import {
  NOTIFICATION_TYPES, TYPE_ICONS, formatDateTime, humanize, timeAgo,
} from '../lib/constants.js';
import RequireRole from '../components/RequireRole.jsx';
import DeliveryList from '../components/DeliveryList.jsx';
import { ConfirmDialog, EmptyState, Pill, PriorityPill, SkeletonRows, StatusPill } from '../components/ui.jsx';
import { useToast } from '../components/Toast.jsx';

const PAGE_SIZE = 10;

function NotificationItem({ n, isNew, open, onToggle, onRead, onDelete, busy }) {
  const Icon = TYPE_ICONS[n.type];
  return (
    <li className={`notif ${n.read ? 'read' : 'unread'}${open ? ' open' : ''}`}>
      <button type="button" className="notif-head" onClick={onToggle} aria-expanded={open}>
        <span className={`type-icon${n.priority === 'CRITICAL' ? ' critical' : ''}`} aria-hidden="true">
          <Icon />
          {!n.read && <span className="unread-dot" />}
        </span>
        <span style={{ minWidth: 0 }}>
          <span className="notif-title">
            {n.title}
            {isNew && <Pill tone="info">new</Pill>}
            {!n.read && <span className="sr-only">(unread)</span>}
          </span>
          <span className="notif-message">{n.message}</span>
        </span>
        <span className="notif-meta">
          <span title={formatDateTime(n.createdAt)}>{timeAgo(n.createdAt)}</span>
          <span className="row" style={{ justifyContent: 'flex-end' }}>
            <Pill tone="neutral">{humanize(n.type)}</Pill>
            <PriorityPill priority={n.priority} />
          </span>
        </span>
      </button>
      {open && (
        <div className="notif-body">
          <dl className="kv">
            <div><dt>Status</dt><dd><StatusPill status={n.status} /></dd></div>
            <div><dt>Created</dt><dd>{formatDateTime(n.createdAt)}</dd></div>
            <div><dt>Read at</dt><dd>{n.read ? formatDateTime(n.readAt) : 'unread'}</dd></div>
            <div><dt>Source</dt><dd>{n.sourceService || '—'}</dd></div>
            <div><dt>Source event</dt><dd className="mono">{n.sourceEventId || '—'}</dd></div>
            <div><dt>Template</dt><dd className="mono">{n.templateId ? `${n.templateId.slice(0, 8)}…` : 'none (free text)'}</dd></div>
            <div><dt>Notification id</dt><dd className="mono">{n.id}</dd></div>
          </dl>
          <div className="row" style={{ marginBottom: 16 }}>
            <button type="button" className="btn sm" onClick={() => onRead(n, !n.read)} disabled={busy}>
              {n.read ? <EyeOff aria-hidden="true" /> : <Eye aria-hidden="true" />}
              {n.read ? 'Mark as unread' : 'Mark as read'}
            </button>
            <button type="button" className="btn sm danger" onClick={() => onDelete(n)} disabled={busy}>
              <Trash aria-hidden="true" /> Delete
            </button>
          </div>
          <DeliveryList notificationId={n.id} role="client" />
        </div>
      )}
    </li>
  );
}

function InboxView({ onUnreadChange }) {
  const api = useApi();
  const toast = useToast();
  const { sessions } = useSessions();
  const [filter, setFilter] = useState('all');
  const [type, setType] = useState('');
  const [page, setPage] = useState(0);
  const [data, setData] = useState(null);
  const [error, setError] = useState(null);
  const [openId, setOpenId] = useState(null);
  const [live, setLive] = useState(true);
  const [busy, setBusy] = useState(false);
  const [toDelete, setToDelete] = useState(null);
  const known = useRef(null);
  const [newIds, setNewIds] = useState(new Set());

  const load = useCallback(async (background = false) => {
    const params = new URLSearchParams({ page, size: PAGE_SIZE });
    if (filter === 'unread') params.set('unreadOnly', 'true');
    if (type) params.set('type', type);
    try {
      const result = await api('client', 'GET', `/api/notifications/my?${params}`, undefined, { background });
      setError(null);
      setData(result);
      const ids = result.content.map((n) => n.id);
      if (known.current) {
        const fresh = result.content.filter((n) => !known.current.has(n.id));
        if (fresh.length && background) {
          setNewIds((s) => new Set([...s, ...fresh.map((n) => n.id)]));
          toast.info(fresh.length === 1 ? `New notification: ${fresh[0].title}` : `${fresh.length} new notifications`);
          onUnreadChange?.();
        }
        ids.forEach((id) => known.current.add(id));
      } else {
        known.current = new Set(ids);
      }
    } catch (e) {
      setError(e.message);
    }
  }, [api, filter, type, page, toast, onUnreadChange]);

  useEffect(() => {
    load(false);
  }, [load]);
  usePolling(() => load(true), 5_000, live, false);

  const refresh = async () => {
    await load(false);
    onUnreadChange?.();
  };

  const setRead = async (n, read) => {
    setBusy(true);
    try {
      await api('client', 'PATCH', `/api/notifications/${n.id}/${read ? 'read' : 'unread'}`);
      setNewIds((s) => {
        const next = new Set(s);
        next.delete(n.id);
        return next;
      });
      await refresh();
    } catch (e) {
      toast.error(e.message);
    } finally {
      setBusy(false);
    }
  };

  const markAll = async () => {
    setBusy(true);
    try {
      const r = await api('client', 'PATCH', '/api/notifications/my/read-all');
      toast.success(`${r.updatedCount} notification${r.updatedCount === 1 ? '' : 's'} marked as read.`);
      setNewIds(new Set());
      await refresh();
    } catch (e) {
      toast.error(e.message);
    } finally {
      setBusy(false);
    }
  };

  const confirmDelete = async () => {
    const n = toDelete;
    setToDelete(null);
    try {
      await api('client', 'DELETE', `/api/notifications/${n.id}`);
      toast.success('Notification deleted.');
      if (openId === n.id) setOpenId(null);
      await refresh();
    } catch (e) {
      toast.error(e.message);
    }
  };

  const changeFilter = (setter) => (value) => {
    setter(value);
    setPage(0);
    known.current = null;
  };

  const items = data?.content || [];
  const totalPages = data?.totalPages || 0;

  return (
    <>
      <div className="page-header">
        <div>
          <h1>Inbox</h1>
          <p>
            What <strong>{sessions.client?.username}</strong> sees in the app. New notifications appear here
            automatically, whether they come from the Send page, Postman or a Kafka event.
          </p>
        </div>
        <button type="button" className="btn" onClick={markAll} disabled={busy || !items.some((n) => !n.read)}>
          <CheckCheck aria-hidden="true" /> Mark all as read
        </button>
      </div>

      <div className="card">
        <div className="toolbar">
          <div className="segmented" role="group" aria-label="Filter">
            {['all', 'unread'].map((f) => (
              <button key={f} type="button" aria-pressed={filter === f} onClick={() => changeFilter(setFilter)(f)}>
                {f === 'all' ? 'All' : 'Unread'}
              </button>
            ))}
          </div>
          <label className="sr-only" htmlFor="inbox-type">Type</label>
          <select
            id="inbox-type"
            className="select"
            value={type}
            onChange={(e) => changeFilter(setType)(e.target.value)}
            disabled={filter === 'unread'}
            title={filter === 'unread' ? 'The API filters either by unread or by type' : undefined}
          >
            <option value="">All types</option>
            {NOTIFICATION_TYPES.map((t) => <option key={t} value={t}>{humanize(t)}</option>)}
          </select>
          <span className="topbar-spacer" />
          <label className="live">
            <input type="checkbox" checked={live} onChange={(e) => setLive(e.target.checked)} />
            <span className={`dot ${live ? 'up' : ''}`} aria-hidden="true" /> Live (5 s)
          </label>
          <button type="button" className="icon-btn" onClick={refresh} aria-label="Refresh inbox">
            <RefreshCw aria-hidden="true" />
          </button>
        </div>

        {error && <div className="callout danger" style={{ margin: 16 }} role="alert">{error}</div>}
        {!data && !error && <SkeletonRows rows={4} />}
        {data && items.length === 0 && (
          <EmptyState icon={InboxIcon} title={filter === 'unread' ? 'Nothing unread' : 'No notification yet'}>
            Send one from the Send page; it shows up here within 5 seconds.
          </EmptyState>
        )}
        {items.length > 0 && (
          <ul className="notif-list">
            {items.map((n) => (
              <NotificationItem
                key={n.id}
                n={n}
                isNew={newIds.has(n.id)}
                open={openId === n.id}
                busy={busy}
                onToggle={() => setOpenId(openId === n.id ? null : n.id)}
                onRead={setRead}
                onDelete={setToDelete}
              />
            ))}
          </ul>
        )}
        {totalPages > 1 && (
          <div className="pagination">
            <span>Page {page + 1} of {totalPages} · {data.totalElements} notifications</span>
            <div className="row">
              <button type="button" className="btn sm" disabled={page === 0} onClick={() => setPage(page - 1)}>Previous</button>
              <button type="button" className="btn sm" disabled={page + 1 >= totalPages} onClick={() => setPage(page + 1)}>Next</button>
            </div>
          </div>
        )}
      </div>

      {toDelete && (
        <ConfirmDialog
          title="Delete this notification?"
          confirmLabel="Delete"
          danger
          onCancel={() => setToDelete(null)}
          onConfirm={confirmDelete}
        >
          “{toDelete.title}” and its deliveries are removed for good.
        </ConfirmDialog>
      )}
    </>
  );
}

export default function Inbox(props) {
  return <RequireRole roles={['client']}>{() => <InboxView {...props} />}</RequireRole>;
}
