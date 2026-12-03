import { useEffect, useRef } from 'react';
import { Inbox } from 'lucide-react';
import { PRIORITY_TONES, STATUS_TONES, humanize } from '../lib/constants.js';

export function Pill({ tone = 'neutral', icon: Icon, children, title }) {
  return (
    <span className={`pill ${tone}`} title={title}>
      {Icon && <Icon aria-hidden="true" />}
      {children}
    </span>
  );
}

export function StatusPill({ status }) {
  if (!status) return null;
  return <Pill tone={STATUS_TONES[status] || 'neutral'}>{humanize(status)}</Pill>;
}

export function PriorityPill({ priority }) {
  if (!priority) return null;
  return <Pill tone={PRIORITY_TONES[priority] || 'neutral'}>{priority.toLowerCase()}</Pill>;
}

export function Switch({ checked, onChange, label, disabled }) {
  return (
    <button
      type="button"
      role="switch"
      className="switch"
      aria-checked={checked}
      aria-label={label}
      disabled={disabled}
      onClick={() => onChange(!checked)}
    />
  );
}

export function EmptyState({ icon: Icon = Inbox, title, children }) {
  return (
    <div className="empty">
      <Icon aria-hidden="true" />
      <strong>{title}</strong>
      {children && <p>{children}</p>}
    </div>
  );
}

export function SkeletonRows({ rows = 3 }) {
  return (
    <div className="stack" style={{ padding: 20 }} aria-busy="true" aria-label="Loading">
      {Array.from({ length: rows }).map((_, i) => (
        <div key={i} className="stack" style={{ gap: 8 }}>
          <div className="skeleton" style={{ width: `${40 + ((i * 17) % 30)}%` }} />
          <div className="skeleton" style={{ width: `${70 + ((i * 11) % 25)}%` }} />
        </div>
      ))}
    </div>
  );
}

export function Field({ id, label, hint, error, children }) {
  return (
    <div className="field">
      {label && <label htmlFor={id}>{label}</label>}
      {children}
      {error ? <span className="error" id={`${id}-error`}>{error}</span> : hint && <span className="hint">{hint}</span>}
    </div>
  );
}

/** Small syntax colouring for JSON bodies in the request log and results. */
export function JsonView({ value }) {
  if (value === undefined) return <pre className="json">—</pre>;
  const text = JSON.stringify(value, null, 2) ?? 'null';
  const parts = [];
  const regex = /("(?:\\.|[^"\\])*")(\s*:)?|\b(true|false|null)\b|(-?\d+(?:\.\d+)?(?:[eE][+-]?\d+)?)/g;
  let last = 0;
  let match;
  let key = 0;
  while ((match = regex.exec(text))) {
    if (match.index > last) parts.push(text.slice(last, match.index));
    if (match[1]) {
      parts.push(<span key={key++} className={match[2] ? 'k' : 's'}>{match[1]}</span>);
      if (match[2]) parts.push(match[2]);
    } else if (match[3]) {
      parts.push(<span key={key++} className="b">{match[3]}</span>);
    } else {
      parts.push(<span key={key++} className="n">{match[4]}</span>);
    }
    last = regex.lastIndex;
  }
  parts.push(text.slice(last));
  return <pre className="json">{parts}</pre>;
}

export function ConfirmDialog({ title, children, confirmLabel = 'Confirm', danger, onConfirm, onCancel }) {
  const ref = useRef(null);
  useEffect(() => {
    ref.current?.focus();
    const onKey = (e) => e.key === 'Escape' && onCancel();
    window.addEventListener('keydown', onKey);
    return () => window.removeEventListener('keydown', onKey);
  }, [onCancel]);
  return (
    <div className="dialog-backdrop" onMouseDown={(e) => e.target === e.currentTarget && onCancel()}>
      <div className="dialog" role="alertdialog" aria-modal="true" aria-labelledby="confirm-title">
        <div className="card-body stack">
          <h2 id="confirm-title" style={{ fontSize: 18 }}>{title}</h2>
          <div className="muted">{children}</div>
        </div>
        <div className="dialog-footer">
          <button type="button" className="btn" onClick={onCancel}>Cancel</button>
          <button type="button" ref={ref} className={`btn ${danger ? 'danger' : 'primary'}`} onClick={onConfirm}>
            {confirmLabel}
          </button>
        </div>
      </div>
    </div>
  );
}
