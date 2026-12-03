import { useEffect, useMemo, useState } from 'react';
import { CircleCheck, Info, Plus, Repeat, RefreshCw, Send as SendIcon, Shuffle, X } from 'lucide-react';
import { useApi } from '../lib/api.js';
import { useSessions } from '../lib/session.jsx';
import {
  DEMO_USERS, LANGUAGES, NOTIFICATION_TYPES, PRIORITIES, SEND_PRESETS, humanize, newEventId,
} from '../lib/constants.js';
import RequireRole from '../components/RequireRole.jsx';
import DeliveryList from '../components/DeliveryList.jsx';
import { EmptyState, Field, Pill, PriorityPill, StatusPill } from '../components/ui.jsx';
import { useToast } from '../components/Toast.jsx';

const PLACEHOLDER = /\{\{\s*([a-zA-Z0-9_.-]+)\s*}}/g;

function placeholdersOf(...texts) {
  const keys = new Set();
  texts.filter(Boolean).forEach((t) => {
    for (const m of t.matchAll(PLACEHOLDER)) keys.add(m[1]);
  });
  return [...keys];
}

function baseForm() {
  return {
    recipient: 'client',
    customUserId: '',
    type: 'LOAN',
    priority: 'HIGH',
    mode: 'template',
    templateCode: 'LOAN_APPROVED',
    language: 'fr',
    variables: [['contractNumber', ''], ['amount', '']],
    title: '',
    message: '',
    email: '',
    phoneNumber: '',
    deviceToken: '',
    sourceService: 'test-console',
    sourceEventId: newEventId(),
  };
}

function SendView({ role }) {
  const api = useApi();
  const toast = useToast();
  const { sessions } = useSessions();
  const [form, setForm] = useState(() => ({ ...baseForm(), email: sessions.client?.email || '' }));
  const [presetId, setPresetId] = useState(null);
  const [templates, setTemplates] = useState([]);
  const [newIdEachSend, setNewIdEachSend] = useState(true);
  const [sending, setSending] = useState(false);
  const [fieldErrors, setFieldErrors] = useState({});
  const [formError, setFormError] = useState(null);
  const [history, setHistory] = useState([]);
  const [shownId, setShownId] = useState(null);
  const [deliveryKey, setDeliveryKey] = useState(0);

  const set = (patch) => setForm((f) => ({ ...f, ...patch }));

  useEffect(() => {
    api(role, 'GET', '/api/notifications/templates?size=200')
      .then((page) => setTemplates(page.content || []))
      .catch((e) => toast.error(`Templates: ${e.message}`));
  }, [api, role, toast]);

  const templateCodes = useMemo(() => {
    const byCode = new Map();
    templates.filter((t) => t.active).forEach((t) => {
      const entry = byCode.get(t.code) || { code: t.code, type: t.notificationType, items: [] };
      entry.items.push(t);
      byCode.set(t.code, entry);
    });
    return [...byCode.values()].sort((a, b) => a.code.localeCompare(b.code));
  }, [templates]);

  const selectedTemplate = templateCodes.find((t) => t.code === form.templateCode);
  const templateVariables = useMemo(() => {
    if (!selectedTemplate) return [];
    return placeholdersOf(...selectedTemplate.items.flatMap((t) => [t.subject, t.body]));
  }, [selectedTemplate]);

  const recipientSession = form.recipient === 'custom' ? null : sessions[form.recipient];
  const userId = form.recipient === 'custom' ? form.customUserId.trim() : recipientSession?.userId;

  const chooseTemplate = (code) => {
    const tpl = templateCodes.find((t) => t.code === code);
    if (!tpl) {
      set({ templateCode: code });
      return;
    }
    const keys = placeholdersOf(...tpl.items.flatMap((t) => [t.subject, t.body]));
    setForm((f) => {
      const existing = new Map(f.variables);
      return { ...f, templateCode: code, type: tpl.type, variables: keys.map((k) => [k, existing.get(k) || '']) };
    });
  };

  const applyPreset = (preset) => {
    setPresetId(preset.id);
    setFieldErrors({});
    setFormError(null);
    setForm((f) => ({
      ...baseForm(),
      recipient: f.recipient,
      customUserId: f.customUserId,
      email: preset.form.email ?? (f.recipient === 'custom' ? '' : sessions[f.recipient]?.email || ''),
      variables: [],
      ...preset.form,
      sourceEventId: newEventId(),
    }));
  };

  const chooseRecipient = (recipient) => {
    set({ recipient, email: recipient === 'custom' ? '' : sessions[recipient]?.email || '' });
  };

  const buildBody = () => {
    const variables = Object.fromEntries(form.variables.filter(([k]) => k.trim()).map(([k, v]) => [k.trim(), v]));
    const body = {
      userId: userId || null,
      type: form.type,
      priority: form.priority,
      language: form.language,
      sourceService: form.sourceService || undefined,
      sourceEventId: form.sourceEventId || undefined,
      email: form.email || undefined,
      phoneNumber: form.phoneNumber || undefined,
      deviceToken: form.deviceToken || undefined,
    };
    if (form.mode === 'template') {
      body.templateCode = form.templateCode;
      body.variables = variables;
    } else {
      body.title = form.title;
      body.message = form.message;
    }
    return body;
  };

  const send = async (sameEvent = false) => {
    setSending(true);
    setFieldErrors({});
    setFormError(null);
    const body = buildBody();
    if (sameEvent && history[0]) body.sourceEventId = history[0].eventId;
    try {
      const result = await api(role, 'POST', '/api/notifications', body);
      const duplicate = history.some((h) => h.notification.id === result.id);
      setHistory((h) => [{ notification: result, duplicate, at: new Date().toISOString(), eventId: body.sourceEventId }, ...h].slice(0, 12));
      setShownId(result.id);
      setDeliveryKey((k) => k + 1);
      if (duplicate) {
        toast.info('Same event id: the existing notification was returned, nothing was sent again.');
      } else {
        toast.success(`Notification created (${result.status.toLowerCase().replace('_', ' ')}).`);
      }
      if (newIdEachSend && !sameEvent) set({ sourceEventId: newEventId() });
    } catch (e) {
      setFieldErrors(e.fieldErrors);
      setFormError(e.status === 400 && Object.keys(e.fieldErrors).length
        ? `The service refused the request (${e.data?.error}): fix the highlighted fields.`
        : `${e.status ? `${e.status} · ` : ''}${e.data?.error && e.data.error !== e.message ? `${e.data.error}: ` : ''}${e.message}`);
    } finally {
      setSending(false);
    }
  };

  const shown = history.find((h) => h.notification.id === shownId);
  const err = (name) => fieldErrors[name];

  return (
    <>
      <div className="page-header">
        <div>
          <h1>Send a notification</h1>
          <p>
            Calls <code>POST /api/notifications</code> as <strong>{sessions[role].username}</strong>, the same way the
            Kafka consumer does for other services. Pick a preset or build the request yourself.
          </p>
        </div>
      </div>

      <div className="split">
        <form
          className="card"
          onSubmit={(e) => {
            e.preventDefault();
            send(false);
          }}
          noValidate
        >
          <div className="card-header">
            <div>
              <h2>Request</h2>
              <div className="subtle">Presets fill the form; you can change anything before sending.</div>
            </div>
          </div>
          <div className="card-body stack" style={{ gap: 24 }}>
            <div className="chips" role="group" aria-label="Presets">
              {SEND_PRESETS.map((p) => (
                <button key={p.id} type="button" className="chip" aria-pressed={presetId === p.id} onClick={() => applyPreset(p)}>
                  <strong>{p.label}</strong>
                  <span>{p.hint}</span>
                </button>
              ))}
            </div>

            <fieldset className="form-grid">
              <legend>Recipient</legend>
              <Field id="recipient" label="User" error={err('userId')}>
                <select
                  id="recipient"
                  className="select"
                  value={form.recipient}
                  onChange={(e) => chooseRecipient(e.target.value)}
                  aria-invalid={Boolean(err('userId'))}
                >
                  {Object.values(DEMO_USERS).map((u) => (
                    <option key={u.role} value={u.role} disabled={!sessions[u.role]}>
                      {u.username}{sessions[u.role] ? '' : ' (signed out)'}
                    </option>
                  ))}
                  <option value="custom">Other user id…</option>
                </select>
              </Field>
              {form.recipient === 'custom' ? (
                <Field id="customUserId" label="User id (UUID)" hint="Keycloak 'sub' of the user">
                  <input
                    id="customUserId"
                    className="input mono"
                    value={form.customUserId}
                    onChange={(e) => set({ customUserId: e.target.value })}
                    placeholder="9ab7a4b4-ba63-49be-…"
                  />
                </Field>
              ) : (
                <Field id="userIdShown" label="User id" hint="From the signed-in token (sub)">
                  <input id="userIdShown" className="input mono" value={userId || ''} readOnly />
                </Field>
              )}
            </fieldset>

            <fieldset className="form-grid">
              <legend>Notification</legend>
              <Field id="type" label="Type" error={err('type')}>
                <select id="type" className="select" value={form.type} onChange={(e) => set({ type: e.target.value })}>
                  {NOTIFICATION_TYPES.map((t) => <option key={t} value={t}>{humanize(t)}</option>)}
                </select>
              </Field>
              <Field
                id="priority"
                label="Priority"
                hint={form.priority === 'CRITICAL' ? 'CRITICAL: sent on every channel, opt-outs ignored' : 'Channels follow the user’s preferences'}
              >
                <select id="priority" className="select" value={form.priority} onChange={(e) => set({ priority: e.target.value })}>
                  {PRIORITIES.map((p) => <option key={p} value={p}>{p.toLowerCase()}</option>)}
                </select>
              </Field>
              <div className="field full">
                <span className="field-label" id="mode-label">Content</span>
                <div className="segmented" role="group" aria-labelledby="mode-label">
                  <button type="button" aria-pressed={form.mode === 'template'} onClick={() => set({ mode: 'template' })}>Template</button>
                  <button type="button" aria-pressed={form.mode === 'text'} onClick={() => set({ mode: 'text' })}>Free text</button>
                </div>
              </div>

              {form.mode === 'template' ? (
                <>
                  <Field id="templateCode" label="Template code" error={err('templateCode')} hint={selectedTemplate ? `${selectedTemplate.items.length} version(s): ${selectedTemplate.items.map((t) => `${t.channel.toLowerCase()}/${t.language}`).join(', ')}` : 'Unknown code → TEMPLATE_NOT_FOUND'}>
                    <select id="templateCode" className="select" value={form.templateCode} onChange={(e) => chooseTemplate(e.target.value)}>
                      {!selectedTemplate && <option value={form.templateCode}>{form.templateCode || '—'}</option>}
                      {templateCodes.map((t) => <option key={t.code} value={t.code}>{t.code}</option>)}
                    </select>
                  </Field>
                  <Field id="language" label="Language" hint="Falls back to fr, then any language">
                    <select id="language" className="select" value={form.language} onChange={(e) => set({ language: e.target.value })}>
                      {LANGUAGES.map((l) => <option key={l} value={l}>{l}</option>)}
                    </select>
                  </Field>
                  <div className="field full">
                    <div className="row between">
                      <span className="field-label">Variables</span>
                      {templateVariables.length > 0 && (
                        <span className="subtle">
                          Template uses {templateVariables.map((v) => <code key={v} style={{ marginRight: 4 }}>{`{{${v}}}`}</code>)}
                        </span>
                      )}
                    </div>
                    <div className="kv-editor">
                      {form.variables.map(([k, v], i) => (
                        <div className="kv-row" key={i}>
                          <input
                            className="input mono"
                            aria-label={`Variable ${i + 1} name`}
                            value={k}
                            placeholder="name"
                            onChange={(e) => set({ variables: form.variables.map((row, j) => (j === i ? [e.target.value, row[1]] : row)) })}
                          />
                          <input
                            className="input"
                            aria-label={`Variable ${k || i + 1} value`}
                            value={v}
                            placeholder="value"
                            onChange={(e) => set({ variables: form.variables.map((row, j) => (j === i ? [row[0], e.target.value] : row)) })}
                          />
                          <button
                            type="button"
                            className="icon-btn"
                            aria-label={`Remove variable ${k || i + 1}`}
                            onClick={() => set({ variables: form.variables.filter((_, j) => j !== i) })}
                          >
                            <X aria-hidden="true" />
                          </button>
                        </div>
                      ))}
                      <button type="button" className="btn ghost sm" style={{ justifySelf: 'start' }} onClick={() => set({ variables: [...form.variables, ['', '']] })}>
                        <Plus aria-hidden="true" /> Add variable
                      </button>
                    </div>
                  </div>
                </>
              ) : (
                <>
                  <div className="full">
                    <Field id="title" label="Title" error={err('title')}>
                      <input id="title" className="input" value={form.title} onChange={(e) => set({ title: e.target.value })} aria-invalid={Boolean(err('title'))} />
                    </Field>
                  </div>
                  <div className="full">
                    <Field id="message" label="Message" error={err('message')}>
                      <textarea id="message" className="textarea" value={form.message} onChange={(e) => set({ message: e.target.value })} aria-invalid={Boolean(err('message'))} />
                    </Field>
                  </div>
                </>
              )}
            </fieldset>

            <fieldset className="form-grid">
              <legend>Addresses <span className="subtle" style={{ fontWeight: 400 }}>· a channel without an address is skipped</span></legend>
              <Field id="email" label="Email" error={err('email')} hint="Defaults to the user’s Keycloak email">
                <input id="email" className="input" type="email" value={form.email} onChange={(e) => set({ email: e.target.value })} aria-invalid={Boolean(err('email'))} />
              </Field>
              <Field id="phoneNumber" label="Phone (SMS)" error={err('phoneNumber')} hint="8 to 15 digits, e.g. +21620123456">
                <input id="phoneNumber" className="input" inputMode="tel" value={form.phoneNumber} onChange={(e) => set({ phoneNumber: e.target.value })} aria-invalid={Boolean(err('phoneNumber'))} />
              </Field>
              <div className="full">
                <Field id="deviceToken" label="Push device token" error={err('deviceToken')} hint="At least 10 characters, or the push provider refuses it">
                  <input id="deviceToken" className="input mono" value={form.deviceToken} onChange={(e) => set({ deviceToken: e.target.value })} aria-invalid={Boolean(err('deviceToken'))} />
                </Field>
              </div>
            </fieldset>

            <fieldset className="form-grid">
              <legend>Source event <span className="subtle" style={{ fontWeight: 400 }}>· same source + event id = same notification</span></legend>
              <Field id="sourceService" label="Source service" error={err('sourceService')}>
                <input id="sourceService" className="input" value={form.sourceService} onChange={(e) => set({ sourceService: e.target.value })} />
              </Field>
              <Field id="sourceEventId" label="Event id" error={err('sourceEventId')}>
                <div className="row" style={{ flexWrap: 'nowrap' }}>
                  <input id="sourceEventId" className="input mono" value={form.sourceEventId} onChange={(e) => set({ sourceEventId: e.target.value })} />
                  <button type="button" className="icon-btn" aria-label="Generate a new event id" title="New event id" onClick={() => set({ sourceEventId: newEventId() })}>
                    <Shuffle aria-hidden="true" />
                  </button>
                </div>
              </Field>
              <label className="row full subtle" style={{ cursor: 'pointer' }}>
                <input type="checkbox" checked={newIdEachSend} onChange={(e) => setNewIdEachSend(e.target.checked)} />
                New event id after each send (untick to test idempotency with the Send button)
              </label>
            </fieldset>

            {formError && <div className="callout danger" role="alert"><Info aria-hidden="true" /><span>{formError}</span></div>}

            <div className="row">
              <button type="submit" className="btn primary" disabled={sending}>
                <SendIcon aria-hidden="true" /> {sending ? 'Sending…' : 'Send notification'}
              </button>
              <button type="button" className="btn" disabled={sending || !history.length} onClick={() => send(true)}>
                <Repeat aria-hidden="true" /> Send again with the same event id
              </button>
            </div>
          </div>
        </form>

        <div className="stack" style={{ position: 'sticky', top: 84 }}>
          <div className="card">
            <div className="card-header">
              <div>
                <h2>Result</h2>
                <div className="subtle">What the service answered</div>
              </div>
              {shown && (
                <button type="button" className="btn ghost sm" onClick={() => setDeliveryKey((k) => k + 1)}>
                  <RefreshCw aria-hidden="true" /> Deliveries
                </button>
              )}
            </div>
            {shown ? (
              <div className="card-body stack">
                {shown.duplicate ? (
                  <div className="callout info"><Repeat aria-hidden="true" /><span><strong>Idempotency:</strong> this event was already processed, the service returned the existing notification and sent nothing again.</span></div>
                ) : (
                  <div className="callout success"><CircleCheck aria-hidden="true" /><span>Created and sent on the channels this user allows (CRITICAL: every channel with an address).</span></div>
                )}
                <div className="stack" style={{ gap: 6 }}>
                  <div className="row">
                    <strong>{shown.notification.title}</strong>
                    <StatusPill status={shown.notification.status} />
                    <PriorityPill priority={shown.notification.priority} />
                  </div>
                  <p className="muted">{shown.notification.message}</p>
                  <span className="subtle mono">id {shown.notification.id} · event {shown.eventId || '—'}</span>
                </div>
                <DeliveryList key={`${shown.notification.id}-${deliveryKey}`} notificationId={shown.notification.id} role={role} />
              </div>
            ) : (
              <EmptyState icon={SendIcon} title="Nothing sent yet">Choose a preset and press Send.</EmptyState>
            )}
          </div>

          {history.length > 0 && (
            <div className="card">
              <div className="card-header"><h2>Sent in this session</h2></div>
              <div className="table-wrap">
                <table className="table">
                  <tbody>
                    {history.map((h, i) => (
                      <tr
                        key={`${h.notification.id}-${i}`}
                        className={`clickable${h.notification.id === shownId ? ' selected' : ''}`}
                        onClick={() => setShownId(h.notification.id)}
                      >
                        <td className="subtle">{new Date(h.at).toLocaleTimeString()}</td>
                        <td className="truncate"><button type="button" className="row-btn" aria-pressed={h.notification.id === shownId}>{h.notification.title}</button></td>
                        <td>{h.duplicate ? <Pill tone="info">duplicate</Pill> : <StatusPill status={h.notification.status} />}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </div>
          )}
        </div>
      </div>
    </>
  );
}

export default function Send() {
  return <RequireRole roles={['agent', 'admin']}>{(role) => <SendView role={role} />}</RequireRole>;
}
