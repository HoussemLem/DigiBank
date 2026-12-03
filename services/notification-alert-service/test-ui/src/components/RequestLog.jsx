import { useEffect, useMemo, useState } from 'react';
import { ChevronDown, ChevronRight, Copy, Terminal, Trash } from 'lucide-react';
import { useLog } from '../lib/log.jsx';
import { JsonView } from './ui.jsx';
import { useToast } from './Toast.jsx';

function statusClass(status) {
  if (status >= 200 && status < 300) return 'ok';
  if (status >= 400 && status < 500) return 'warn';
  return 'err';
}

/** Postman-like history of every call the console made, with request and response bodies. */
export default function RequestLog({ open, onToggle }) {
  const { entries, clear } = useLog();
  const toast = useToast();
  const [showBackground, setShowBackground] = useState(false);
  const [selectedId, setSelectedId] = useState(null);

  const visible = useMemo(
    () => entries.filter((e) => showBackground || !e.background),
    [entries, showBackground],
  );
  const selected = visible.find((e) => e.id === selectedId) || visible[0];
  const errors = visible.filter((e) => e.status === 0 || e.status >= 400).length;

  useEffect(() => {
    document.body.dataset.logOpen = String(open);
  }, [open]);

  const copyCurl = async (entry) => {
    const lines = [`curl -X ${entry.method} "http://localhost:3000${entry.url}"`, '  -H "Authorization: Bearer $TOKEN"'];
    if (entry.requestBody !== undefined) {
      lines.push('  -H "Content-Type: application/json"', `  -d '${JSON.stringify(entry.requestBody)}'`);
    }
    await navigator.clipboard.writeText(lines.join(' \\\n'));
    toast.info('curl command copied.');
  };

  return (
    <section className="log" aria-label="Request log">
      <div className="log-bar">
        <button type="button" className="title" onClick={onToggle} aria-expanded={open}>
          {open ? <ChevronDown aria-hidden="true" /> : <ChevronRight aria-hidden="true" />}
          <Terminal aria-hidden="true" /> Request log
        </button>
        <span className="subtle">
          {visible.length} call{visible.length === 1 ? '' : 's'}
          {errors > 0 && <> · <span className="status-code err">{errors} error{errors === 1 ? '' : 's'}</span></>}
        </span>
        <span className="topbar-spacer" />
        {open && (
          <>
            <label>
              <input type="checkbox" checked={showBackground} onChange={(e) => setShowBackground(e.target.checked)} />
              Show live polling
            </label>
            <button type="button" className="btn ghost sm" onClick={clear} disabled={!entries.length}>
              <Trash aria-hidden="true" /> Clear
            </button>
          </>
        )}
      </div>
      {open && (
        <div className="log-panel">
          <div className="log-list" role="listbox" aria-label="Calls">
            {visible.length === 0 && <p className="subtle" style={{ padding: 16 }}>No call yet.</p>}
            {visible.map((e) => (
              <button
                key={e.id}
                type="button"
                role="option"
                aria-selected={selected?.id === e.id}
                className="log-item"
                onClick={() => setSelectedId(e.id)}
              >
                <span className={`status-code ${statusClass(e.status)}`}>{e.status || 'ERR'}</span>
                <span className="method">{e.method}</span>
                <span className="url" title={e.url}>{e.url}</span>
                <span className="ms">{e.role} · {e.ms} ms</span>
              </button>
            ))}
          </div>
          <div className="log-detail">
            {selected ? (
              <div className="stack" style={{ gap: 12 }}>
                <div className="row between">
                  <span className="mono">
                    <span className={`status-code ${statusClass(selected.status)}`}>{selected.status || 'ERR'}</span>{' '}
                    {selected.method} {selected.url}
                  </span>
                  {!selected.url.startsWith('/realms') && (
                    <button type="button" className="btn ghost sm" onClick={() => copyCurl(selected)}>
                      <Copy aria-hidden="true" /> curl
                    </button>
                  )}
                </div>
                <span className="subtle">
                  as {selected.role} · {new Date(selected.at).toLocaleTimeString()} · {selected.ms} ms
                </span>
                {selected.requestBody !== undefined && (
                  <>
                    <span className="section-title">Request body</span>
                    <JsonView value={selected.requestBody} />
                  </>
                )}
                <span className="section-title">Response</span>
                <JsonView value={selected.responseBody ?? null} />
              </div>
            ) : (
              <p className="subtle">Select a call.</p>
            )}
          </div>
        </div>
      )}
    </section>
  );
}
