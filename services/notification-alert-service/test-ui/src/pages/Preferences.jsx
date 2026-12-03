import { useCallback, useEffect, useState } from 'react';
import { Info, RotateCcw, Siren } from 'lucide-react';
import { useApi } from '../lib/api.js';
import { useSessions } from '../lib/session.jsx';
import { CHANNELS, CHANNEL_ICONS, CHANNEL_LABELS, NOTIFICATION_TYPES, TYPE_ICONS, humanize } from '../lib/constants.js';
import RequireRole from '../components/RequireRole.jsx';
import { SkeletonRows, Switch } from '../components/ui.jsx';
import { useToast } from '../components/Toast.jsx';

function PreferencesView() {
  const api = useApi();
  const toast = useToast();
  const { sessions } = useSessions();
  const [cells, setCells] = useState(null);
  const [saved, setSaved] = useState([]);
  const [pending, setPending] = useState(null);
  const [error, setError] = useState(null);

  const load = useCallback(async () => {
    try {
      const [effective, explicit] = await Promise.all([
        api('client', 'GET', '/api/notifications/preferences/effective'),
        api('client', 'GET', '/api/notifications/preferences'),
      ]);
      const map = {};
      effective.forEach((c) => {
        map[`${c.notificationType}:${c.channel}`] = c;
      });
      setCells(map);
      setSaved(explicit);
      setError(null);
    } catch (e) {
      setError(e.message);
    }
  }, [api]);

  useEffect(() => {
    load();
  }, [load]);

  const toggle = async (cell, enabled) => {
    const key = `${cell.notificationType}:${cell.channel}`;
    setPending(key);
    try {
      await api('client', 'POST', '/api/notifications/preferences', {
        notificationType: cell.notificationType,
        channel: cell.channel,
        enabled,
      });
      toast.success(`${humanize(cell.notificationType)} by ${CHANNEL_LABELS[cell.channel]}: ${enabled ? 'on' : 'off'}.`);
      await load();
    } catch (e) {
      toast.error(e.message);
    } finally {
      setPending(null);
    }
  };

  const reset = async (cell) => {
    const key = `${cell.notificationType}:${cell.channel}`;
    setPending(key);
    try {
      await api('client', 'DELETE', `/api/notifications/preferences/${cell.preferenceId}`);
      toast.success(`${humanize(cell.notificationType)} by ${CHANNEL_LABELS[cell.channel]} back to default.`);
      await load();
    } catch (e) {
      toast.error(e.message);
    } finally {
      setPending(null);
    }
  };

  return (
    <>
      <div className="page-header">
        <div>
          <h1>Notification preferences</h1>
          <p>
            Settings of <strong>{sessions.client?.username}</strong>. Each switch saves a preference
            (<code>POST /preferences</code>); <em>reset</em> deletes it so the channel follows the default again.
          </p>
        </div>
      </div>

      <div className="stack">
        <div className="grid-2">
          <div className="callout info">
            <Info aria-hidden="true" />
            <span><strong>Defaults:</strong> In-app and Email are on, SMS and Push are off, until the user saves a choice.</span>
          </div>
          <div className="callout warning">
            <Siren aria-hidden="true" />
            <span><strong>CRITICAL</strong> notifications (fraud, security) ignore these switches and go out on every channel that has an address.</span>
          </div>
        </div>

        <div className="card">
          <div className="card-header">
            <div>
              <h2>Type × channel</h2>
              <div className="subtle">{saved.length} saved preference{saved.length === 1 ? '' : 's'} · the rest use defaults</div>
            </div>
          </div>
          {error && <div className="callout danger" style={{ margin: 16 }} role="alert">{error}</div>}
          {!cells && !error && <SkeletonRows rows={5} />}
          {cells && (
            <div className="table-wrap">
              <table className="table matrix">
                <thead>
                  <tr>
                    <th scope="col">Type</th>
                    {CHANNELS.map((ch) => {
                      const Icon = CHANNEL_ICONS[ch];
                      return (
                        <th key={ch} scope="col">
                          <span className="row" style={{ justifyContent: 'center', gap: 6 }}>
                            <Icon aria-hidden="true" width={15} height={15} /> {CHANNEL_LABELS[ch]}
                          </span>
                        </th>
                      );
                    })}
                  </tr>
                </thead>
                <tbody>
                  {NOTIFICATION_TYPES.map((type) => {
                    const TypeIcon = TYPE_ICONS[type];
                    return (
                      <tr key={type}>
                        <th scope="row" style={{ background: 'transparent', position: 'static', fontWeight: 500, color: 'var(--text)' }}>
                          <span className="type-cell"><TypeIcon aria-hidden="true" /> {humanize(type)}</span>
                        </th>
                        {CHANNELS.map((ch) => {
                          const cell = cells[`${type}:${ch}`];
                          if (!cell) return <td key={ch}>—</td>;
                          const key = `${type}:${ch}`;
                          return (
                            <td key={ch}>
                              <span className="matrix-cell">
                                <Switch
                                  checked={cell.enabled}
                                  disabled={pending === key}
                                  label={`${humanize(type)} by ${CHANNEL_LABELS[ch]}`}
                                  onChange={(value) => toggle(cell, value)}
                                />
                                {cell.explicit ? (
                                  <span className="origin saved">
                                    saved
                                    <button
                                      type="button"
                                      className="reset"
                                      onClick={() => reset(cell)}
                                      disabled={pending === key}
                                      aria-label={`Reset ${humanize(type)} by ${CHANNEL_LABELS[ch]} to default`}
                                      title="Reset to default"
                                    >
                                      <RotateCcw aria-hidden="true" />
                                    </button>
                                  </span>
                                ) : (
                                  <span className="origin">default</span>
                                )}
                              </span>
                            </td>
                          );
                        })}
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </div>

        <p className="subtle">
          Try it: switch <em>Loan → SMS</em> on, then send the “Loan approved” preset with a phone number — an SMS
          delivery appears. Switch <em>Fraud → Email</em> off and send the “Fraud alert” preset — the email still goes out.
        </p>
      </div>
    </>
  );
}

export default function Preferences() {
  return <RequireRole roles={['client']}>{() => <PreferencesView />}</RequireRole>;
}
