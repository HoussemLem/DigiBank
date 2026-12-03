import { useCallback, useEffect, useState } from 'react';
import { CircleCheck, RefreshCw, RotateCcw } from 'lucide-react';
import { useApi } from '../lib/api.js';
import { useSessions } from '../lib/session.jsx';
import { CHANNEL_ICONS, CHANNEL_LABELS, formatDateTime } from '../lib/constants.js';
import { StatusPill } from './ui.jsx';
import { useToast } from './Toast.jsx';

function Attempts({ used, max }) {
  return (
    <span className="attempts" title={`${used} of ${max} attempts used`}>
      {Array.from({ length: Math.max(max, used) }).map((_, i) => (
        <i key={i} className={i < used ? 'used' : ''} />
      ))}
      <span className="subtle" style={{ marginLeft: 4 }}>{used}/{max}</span>
    </span>
  );
}

/**
 * Deliveries of one notification (one per channel), with the admin actions:
 * requeue a FAILED delivery, confirm a SENT one as DELIVERED.
 */
export default function DeliveryList({ notificationId, role, onChanged }) {
  const api = useApi();
  const toast = useToast();
  const { sessions } = useSessions();
  const [deliveries, setDeliveries] = useState(null);
  const [busy, setBusy] = useState(null);
  const [error, setError] = useState(null);
  const isAdmin = Boolean(sessions.admin);

  const load = useCallback(async () => {
    try {
      setError(null);
      setDeliveries(await api(role, 'GET', `/api/notifications/${notificationId}/deliveries`));
    } catch (e) {
      setError(e.message);
    }
  }, [api, notificationId, role]);

  useEffect(() => {
    load();
  }, [load]);

  const action = async (delivery, kind) => {
    setBusy(delivery.id + kind);
    try {
      const path = `/api/notifications/admin/deliveries/${delivery.id}/${kind === 'requeue' ? 'requeue' : 'delivered'}`;
      const updated = await api('admin', 'POST', path);
      toast.success(kind === 'requeue'
        ? `${CHANNEL_LABELS[delivery.channel]} requeued: now ${updated.status.toLowerCase()} (attempt ${updated.attemptsCount}/${updated.maxAttempts}).`
        : `${CHANNEL_LABELS[delivery.channel]} confirmed as delivered.`);
      await load();
      onChanged?.();
    } catch (e) {
      toast.error(e.message);
    } finally {
      setBusy(null);
    }
  };

  if (error) return <p className="subtle" role="alert">Deliveries: {error}</p>;
  if (!deliveries) return <div className="skeleton" style={{ width: '60%' }} />;
  if (deliveries.length === 0) {
    return <p className="subtle">No delivery: every channel was disabled or had no address.</p>;
  }

  return (
    <div className="stack" style={{ gap: 8 }}>
      <div className="row between">
        <span className="section-title">Deliveries</span>
        <button type="button" className="btn ghost sm" onClick={load}>
          <RefreshCw aria-hidden="true" /> Refresh
        </button>
      </div>
      <div className="deliveries">
        {deliveries.map((d) => {
          const Icon = CHANNEL_ICONS[d.channel];
          return (
            <div className="delivery" key={d.id}>
              <span className="channel-icon" aria-hidden="true"><Icon /></span>
              <div className="delivery-main">
                <div className="line">
                  <strong>{CHANNEL_LABELS[d.channel]}</strong>
                  <StatusPill status={d.status} />
                  <Attempts used={d.attemptsCount} max={d.maxAttempts} />
                </div>
                <div className="detail">
                  to <span className="mono">{d.recipient}</span>
                  {d.providerMessageId && <> · id <span className="mono">{d.providerMessageId}</span></>}
                  {d.deliveredAt && <> · delivered {formatDateTime(d.deliveredAt)}</>}
                  {d.status === 'PENDING' && d.nextRetryAt && <> · next try {formatDateTime(d.nextRetryAt)}</>}
                </div>
                {d.lastError && <div className="detail err">Last error: {d.lastError}</div>}
              </div>
              {isAdmin && (
                <div className="row">
                  {d.status === 'FAILED' && (
                    <button type="button" className="btn sm" disabled={busy} onClick={() => action(d, 'requeue')}>
                      <RotateCcw aria-hidden="true" /> Requeue
                    </button>
                  )}
                  {d.status === 'SENT' && (
                    <button type="button" className="btn sm" disabled={busy} onClick={() => action(d, 'delivered')}>
                      <CircleCheck aria-hidden="true" /> Mark delivered
                    </button>
                  )}
                </div>
              )}
            </div>
          );
        })}
      </div>
    </div>
  );
}
