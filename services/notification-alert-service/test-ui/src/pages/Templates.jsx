import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Eye, FileText, Info, Lock, Plus, RefreshCw, Save, Trash } from 'lucide-react';
import { useApi } from '../lib/api.js';
import { useSessions } from '../lib/session.jsx';
import {
  CHANNELS, CHANNEL_ICONS, CHANNEL_LABELS, LANGUAGES, NOTIFICATION_TYPES, humanize,
} from '../lib/constants.js';
import RequireRole from '../components/RequireRole.jsx';
import { ConfirmDialog, EmptyState, Field, Pill, SkeletonRows, Switch } from '../components/ui.jsx';
import { useToast } from '../components/Toast.jsx';

const PLACEHOLDER = /\{\{\s*([a-zA-Z0-9_.-]+)\s*}}/g;
const EMPTY_NEW = {
  code: '', notificationType: 'PAYMENT', channel: 'IN_APP', language: 'fr', subject: '', body: '', active: true,
};

function placeholdersOf(...texts) {
  const keys = new Set();
  texts.filter(Boolean).forEach((t) => {
    for (const m of t.matchAll(PLACEHOLDER)) keys.add(m[1]);
  });
  return [...keys];
}

/** Shows text with any {{placeholder}} still unresolved highlighted. */
function Highlighted({ text }) {
  if (!text) return null;
  const parts = text.split(/(\{\{\s*[a-zA-Z0-9_.-]+\s*}})/g);
  return parts.map((p, i) => (p.startsWith('{{') ? <span key={i} className="placeholder">{p}</span> : p));
}

function TemplateEditor({ template, readRole, canWrite, onSaved, onDeleted }) {
  const api = useApi();
  const toast = useToast();
  const [subject, setSubject] = useState(template.subject);
  const [body, setBody] = useState(template.body);
  const [busy, setBusy] = useState(false);
  const [errors, setErrors] = useState({});
  const [vars, setVars] = useState({});
  const [preview, setPreview] = useState(null);
  const [confirmDelete, setConfirmDelete] = useState(false);
  const cardRef = useRef(null);

  const keys = useMemo(() => placeholdersOf(template.subject, template.body), [template]);
  const dirty = subject !== template.subject || body !== template.body;

  const runPreview = useCallback(async (variables) => {
    try {
      setPreview(await api(readRole, 'POST', `/api/notifications/templates/${template.id}/preview`, variables));
    } catch (e) {
      toast.error(e.message);
    }
  }, [api, readRole, template.id, toast]);

  useEffect(() => {
    setSubject(template.subject);
    setBody(template.body);
    setErrors({});
    setVars({});
    setPreview(null);
    runPreview({});
    cardRef.current?.scrollIntoView({ block: 'nearest', behavior: 'smooth' });
  }, [template.id, template.version]); // eslint-disable-line react-hooks/exhaustive-deps

  const save = async () => {
    setBusy(true);
    setErrors({});
    try {
      const updated = await api('admin', 'PUT', `/api/notifications/templates/${template.id}`, { subject, body });
      toast.success(updated.version > template.version
        ? `Saved: version ${template.version} → ${updated.version}.`
        : `No change in the text, version stays ${updated.version}.`);
      onSaved(updated);
    } catch (e) {
      setErrors(e.fieldErrors);
      toast.error(e.message);
    } finally {
      setBusy(false);
    }
  };

  const setActive = async (active) => {
    setBusy(true);
    try {
      const updated = await api('admin', 'PATCH', `/api/notifications/templates/${template.id}/${active ? 'activate' : 'deactivate'}`);
      toast.success(`${template.code} (${CHANNEL_LABELS[template.channel]}/${template.language}) ${active ? 'activated' : 'deactivated'}.`);
      onSaved(updated);
    } catch (e) {
      toast.error(e.message);
    } finally {
      setBusy(false);
    }
  };

  const remove = async () => {
    setConfirmDelete(false);
    try {
      await api('admin', 'DELETE', `/api/notifications/templates/${template.id}`);
      toast.success(`${template.code} deleted. Notifications already sent keep their text.`);
      onDeleted(template.id);
    } catch (e) {
      toast.error(e.message);
    }
  };

  const ChannelIcon = CHANNEL_ICONS[template.channel];

  return (
    <div className="card" ref={cardRef}>
      <div className="card-header">
        <div>
          <h2 className="row">
            <span className="mono" style={{ fontSize: 15 }}>{template.code}</span>
            <Pill tone="info">v{template.version}</Pill>
          </h2>
          <div className="subtle row" style={{ gap: 6 }}>
            <ChannelIcon aria-hidden="true" width={14} height={14} /> {CHANNEL_LABELS[template.channel]} · {template.language} · {humanize(template.notificationType)}
          </div>
        </div>
        <label className="row subtle">
          Active
          <Switch checked={template.active} onChange={setActive} disabled={!canWrite || busy} label="Template active" />
        </label>
      </div>
      <div className="card-body stack" style={{ gap: 20 }}>
        {!canWrite && (
          <div className="callout"><Lock aria-hidden="true" /><span>Read-only: sign in as <strong>admin1</strong> to edit templates.</span></div>
        )}
        <Field id="tpl-subject" label="Subject" error={errors.subject}>
          <input id="tpl-subject" className="input" value={subject} onChange={(e) => setSubject(e.target.value)} readOnly={!canWrite} />
        </Field>
        <Field id="tpl-body" label="Body" error={errors.body} hint="Use {{name}} for variables. Changing the text increments the version.">
          <textarea id="tpl-body" className="textarea" rows={5} value={body} onChange={(e) => setBody(e.target.value)} readOnly={!canWrite} />
        </Field>
        {canWrite && (
          <div className="row">
            <button type="button" className="btn primary" onClick={save} disabled={busy || !dirty}>
              <Save aria-hidden="true" /> Save
            </button>
            {dirty && (
              <button type="button" className="btn ghost" onClick={() => { setSubject(template.subject); setBody(template.body); }}>
                Discard changes
              </button>
            )}
            <span className="topbar-spacer" />
            <button type="button" className="btn danger" onClick={() => setConfirmDelete(true)} disabled={busy}>
              <Trash aria-hidden="true" /> Delete
            </button>
          </div>
        )}

        <div className="stack" style={{ gap: 12 }}>
          <span className="section-title"><Eye aria-hidden="true" width={14} height={14} /> Preview (saved version)</span>
          {keys.length > 0 ? (
            <div className="form-grid">
              {keys.map((k) => (
                <Field key={k} id={`var-${k}`} label={<code>{`{{${k}}}`}</code>}>
                  <input id={`var-${k}`} className="input" value={vars[k] || ''} onChange={(e) => setVars({ ...vars, [k]: e.target.value })} />
                </Field>
              ))}
            </div>
          ) : (
            <p className="subtle">This template has no variable.</p>
          )}
          <div className="row">
            <button type="button" className="btn" onClick={() => runPreview(vars)}>
              <RefreshCw aria-hidden="true" /> Render preview
            </button>
          </div>
          {preview && (
            <div className="preview" aria-live="polite">
              <div className="subject"><Highlighted text={preview.subject} /></div>
              <div className="body"><Highlighted text={preview.body} /></div>
            </div>
          )}
        </div>
      </div>
      {confirmDelete && (
        <ConfirmDialog title={`Delete ${template.code}?`} confirmLabel="Delete" danger onCancel={() => setConfirmDelete(false)} onConfirm={remove}>
          The {CHANNEL_LABELS[template.channel]} / {template.language} version is removed. Notifications already sent keep their copied text.
        </ConfirmDialog>
      )}
    </div>
  );
}

function NewTemplate({ onCreated, onCancel }) {
  const api = useApi();
  const toast = useToast();
  const [form, setForm] = useState(EMPTY_NEW);
  const [errors, setErrors] = useState({});
  const [formError, setFormError] = useState(null);
  const [busy, setBusy] = useState(false);
  const set = (patch) => setForm((f) => ({ ...f, ...patch }));

  const submit = async (e) => {
    e.preventDefault();
    setBusy(true);
    setErrors({});
    setFormError(null);
    try {
      const created = await api('admin', 'POST', '/api/notifications/templates', form);
      toast.success(`${created.code} created.`);
      onCreated(created);
    } catch (err) {
      setErrors(err.fieldErrors);
      setFormError(Object.keys(err.fieldErrors).length ? null : err.message);
    } finally {
      setBusy(false);
    }
  };

  return (
    <form className="card" onSubmit={submit} noValidate>
      <div className="card-header">
        <div>
          <h2>New template</h2>
          <div className="subtle">One template per code + channel + language</div>
        </div>
      </div>
      <div className="card-body stack" style={{ gap: 20 }}>
        <div className="form-grid">
          <Field id="new-code" label="Code" error={errors.code} hint="UPPER_SNAKE_CASE, e.g. CARD_BLOCKED">
            <input id="new-code" className="input mono" value={form.code} onChange={(e) => set({ code: e.target.value.toUpperCase() })} aria-invalid={Boolean(errors.code)} />
          </Field>
          <Field id="new-type" label="Type" error={errors.notificationType}>
            <select id="new-type" className="select" value={form.notificationType} onChange={(e) => set({ notificationType: e.target.value })}>
              {NOTIFICATION_TYPES.map((t) => <option key={t} value={t}>{humanize(t)}</option>)}
            </select>
          </Field>
          <Field id="new-channel" label="Channel" error={errors.channel}>
            <select id="new-channel" className="select" value={form.channel} onChange={(e) => set({ channel: e.target.value })}>
              {CHANNELS.map((c) => <option key={c} value={c}>{CHANNEL_LABELS[c]}</option>)}
            </select>
          </Field>
          <Field id="new-language" label="Language" error={errors.language}>
            <select id="new-language" className="select" value={form.language} onChange={(e) => set({ language: e.target.value })}>
              {LANGUAGES.map((l) => <option key={l} value={l}>{l}</option>)}
            </select>
          </Field>
          <div className="full">
            <Field id="new-subject" label="Subject" error={errors.subject}>
              <input id="new-subject" className="input" value={form.subject} onChange={(e) => set({ subject: e.target.value })} aria-invalid={Boolean(errors.subject)} />
            </Field>
          </div>
          <div className="full">
            <Field id="new-body" label="Body" error={errors.body} hint="Example: Votre carte {{cardLast4}} a été bloquée.">
              <textarea id="new-body" className="textarea" value={form.body} onChange={(e) => set({ body: e.target.value })} aria-invalid={Boolean(errors.body)} />
            </Field>
          </div>
        </div>
        {formError && <div className="callout danger" role="alert"><Info aria-hidden="true" /><span>{formError}</span></div>}
        <div className="row">
          <button type="submit" className="btn primary" disabled={busy}><Plus aria-hidden="true" /> Create template</button>
          <button type="button" className="btn ghost" onClick={onCancel}>Cancel</button>
        </div>
      </div>
    </form>
  );
}

function TemplatesView({ readRole }) {
  const api = useApi();
  const { sessions } = useSessions();
  const canWrite = Boolean(sessions.admin);
  const [templates, setTemplates] = useState(null);
  const [error, setError] = useState(null);
  const [selectedId, setSelectedId] = useState(null);
  const [creating, setCreating] = useState(false);
  const [type, setType] = useState('');
  const [activeFilter, setActiveFilter] = useState('all');

  const load = useCallback(async () => {
    try {
      const page = await api(readRole, 'GET', '/api/notifications/templates?size=200&sort=code');
      setTemplates(page.content || []);
      setError(null);
    } catch (e) {
      setError(e.message);
    }
  }, [api, readRole]);

  useEffect(() => {
    load();
  }, [load]);

  const visible = (templates || []).filter((t) => (!type || t.notificationType === type)
    && (activeFilter === 'all' || (activeFilter === 'active') === t.active));
  const selected = templates?.find((t) => t.id === selectedId);

  const upsertLocal = (updated) => {
    setTemplates((list) => {
      const exists = list.some((t) => t.id === updated.id);
      return exists ? list.map((t) => (t.id === updated.id ? updated : t)) : [...list, updated];
    });
  };

  return (
    <>
      <div className="page-header">
        <div>
          <h1>Templates</h1>
          <p>
            Message models with <code>{'{{variables}}'}</code>. A notification keeps a copy of its rendered text,
            so editing or deleting a template never changes what users already received.
          </p>
        </div>
        <button type="button" className="btn primary" onClick={() => { setCreating(true); setSelectedId(null); }} disabled={!canWrite} title={canWrite ? undefined : 'Sign in as admin1'}>
          <Plus aria-hidden="true" /> New template
        </button>
      </div>

      <div className="split">
        <div className="card">
          <div className="toolbar">
            <label className="sr-only" htmlFor="tpl-type">Type</label>
            <select id="tpl-type" className="select" value={type} onChange={(e) => setType(e.target.value)}>
              <option value="">All types</option>
              {NOTIFICATION_TYPES.map((t) => <option key={t} value={t}>{humanize(t)}</option>)}
            </select>
            <div className="segmented" role="group" aria-label="Status filter">
              {['all', 'active', 'inactive'].map((f) => (
                <button key={f} type="button" aria-pressed={activeFilter === f} onClick={() => setActiveFilter(f)}>
                  {f[0].toUpperCase() + f.slice(1)}
                </button>
              ))}
            </div>
            <span className="topbar-spacer" />
            <button type="button" className="icon-btn" onClick={load} aria-label="Reload templates"><RefreshCw aria-hidden="true" /></button>
          </div>
          {error && <div className="callout danger" style={{ margin: 16 }} role="alert">{error}</div>}
          {!templates && !error && <SkeletonRows rows={5} />}
          {templates && visible.length === 0 && <EmptyState icon={FileText} title="No template matches" />}
          {visible.length > 0 && (
            <div className="table-wrap">
              <table className="table">
                <thead>
                  <tr>
                    <th scope="col">Code</th>
                    <th scope="col">Channel</th>
                    <th scope="col">Lang</th>
                    <th scope="col" className="num">Version</th>
                    <th scope="col">Status</th>
                  </tr>
                </thead>
                <tbody>
                  {visible.map((t) => {
                    const Icon = CHANNEL_ICONS[t.channel];
                    return (
                      <tr
                        key={t.id}
                        className={`clickable${t.id === selectedId ? ' selected' : ''}`}
                        onClick={() => { setSelectedId(t.id); setCreating(false); }}
                      >
                        <td>
                          <button type="button" className="row-btn mono" aria-pressed={t.id === selectedId} aria-label={`${t.code}, ${CHANNEL_LABELS[t.channel]}, ${t.language}`}>{t.code}</button>
                          <div className="subtle truncate" style={{ maxWidth: 260, overflow: 'hidden', textOverflow: 'ellipsis', whiteSpace: 'nowrap' }}>{t.subject}</div>
                        </td>
                        <td><span className="row" style={{ gap: 6, flexWrap: 'nowrap' }}><Icon aria-hidden="true" width={15} height={15} />{CHANNEL_LABELS[t.channel]}</span></td>
                        <td>{t.language}</td>
                        <td className="num">v{t.version}</td>
                        <td>{t.active ? <Pill tone="success">active</Pill> : <Pill tone="neutral">inactive</Pill>}</td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          )}
        </div>

        <div style={{ position: 'sticky', top: 84 }}>
          {creating && canWrite && (
            <NewTemplate
              onCancel={() => setCreating(false)}
              onCreated={(t) => { upsertLocal(t); setCreating(false); setSelectedId(t.id); }}
            />
          )}
          {!creating && selected && (
            <TemplateEditor
              key={selected.id}
              template={selected}
              readRole={readRole}
              canWrite={canWrite}
              onSaved={upsertLocal}
              onDeleted={(id) => { setTemplates((list) => list.filter((t) => t.id !== id)); setSelectedId(null); }}
            />
          )}
          {!creating && !selected && (
            <div className="card">
              <EmptyState icon={FileText} title="Select a template">
                Edit it, switch it on or off, or render a preview with your own values.
              </EmptyState>
            </div>
          )}
        </div>
      </div>
    </>
  );
}

export default function Templates() {
  return <RequireRole roles={['agent', 'admin']}>{(role) => <TemplatesView readRole={role} />}</RequireRole>;
}
