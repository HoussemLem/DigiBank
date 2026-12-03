import { useCallback, useEffect, useState } from 'react';
import {
  BellRing, FileText, Inbox as InboxIcon, LayoutDashboard, LogIn, Moon, Send as SendIcon,
  SlidersHorizontal, Sun,
} from 'lucide-react';
import { useSessions } from './lib/session.jsx';
import { useApi } from './lib/api.js';
import { usePolling } from './lib/hooks.js';
import { DEMO_USERS } from './lib/constants.js';
import SessionBar from './components/SessionBar.jsx';
import RequestLog from './components/RequestLog.jsx';
import { useToast } from './components/Toast.jsx';
import Inbox from './pages/Inbox.jsx';
import Send from './pages/Send.jsx';
import Preferences from './pages/Preferences.jsx';
import Templates from './pages/Templates.jsx';
import Admin from './pages/Admin.jsx';

const PAGES = [
  { id: 'inbox', label: 'Inbox', icon: InboxIcon, hint: 'client', component: Inbox },
  { id: 'send', label: 'Send', icon: SendIcon, hint: 'agent', component: Send },
  { id: 'preferences', label: 'Preferences', icon: SlidersHorizontal, hint: 'client', component: Preferences },
  { id: 'templates', label: 'Templates', icon: FileText, hint: 'agent · admin', component: Templates },
  { id: 'admin', label: 'Admin', icon: LayoutDashboard, hint: 'admin', component: Admin },
];

function pageFromHash() {
  const id = window.location.hash.replace('#/', '');
  return PAGES.some((p) => p.id === id) ? id : 'inbox';
}

function initialTheme() {
  const saved = localStorage.getItem('digibank-test-console.theme');
  if (saved === 'light' || saved === 'dark') return saved;
  return window.matchMedia('(prefers-color-scheme: dark)').matches ? 'dark' : 'light';
}

function useHealth() {
  const [health, setHealth] = useState({ gateway: null, service: null, keycloak: null });
  const check = useCallback(async () => {
    const probe = async (url, ok) => {
      try {
        const r = await fetch(url, { cache: 'no-store' });
        return r.ok && ok(await r.json());
      } catch {
        return false;
      }
    };
    const [gateway, service, keycloak] = await Promise.all([
      probe('/gateway/actuator/health', (j) => j.status === 'UP'),
      probe('/actuator/health', (j) => j.status === 'UP'),
      probe('/realms/digibank/.well-known/openid-configuration', (j) => Boolean(j.issuer)),
    ]);
    setHealth({ gateway, service, keycloak });
  }, []);
  usePolling(check, 10_000);
  return health;
}

function Welcome() {
  const { loginAllDemo, login } = useSessions();
  const toast = useToast();
  const [busy, setBusy] = useState(false);

  const signInAll = async () => {
    setBusy(true);
    try {
      await loginAllDemo();
      toast.success('client1, agent1 and admin1 are signed in.');
    } catch (e) {
      toast.error(`Sign-in failed: ${e.message}. Is Keycloak running on :8180?`);
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="card login-card">
      <div className="card-body stack" style={{ gap: 20 }}>
        <div className="stack" style={{ gap: 6 }}>
          <h1 style={{ fontSize: 22 }}>Notification & Alert service — test console</h1>
          <p className="muted">
            Sign in the three demo users from the Keycloak realm. Each one tests a different side of the
            service; tokens refresh on their own, so nothing expires while you test.
          </p>
        </div>
        <div className="login-users">
          {Object.values(DEMO_USERS).map((u) => (
            <div key={u.role} className="login-user">
              <div className="row">
                <span className={`avatar ${u.role}`} aria-hidden="true">{u.label.slice(0, 2).toUpperCase()}</span>
                <strong>{u.username}</strong>
              </div>
              <span className="subtle">{u.label} — {u.description}</span>
              <button
                type="button"
                className="btn sm"
                onClick={() => login(u.role, u.username, u.username).catch((e) => toast.error(e.message))}
              >
                <LogIn aria-hidden="true" /> Sign in
              </button>
            </div>
          ))}
        </div>
        <button type="button" className="btn primary" onClick={signInAll} disabled={busy}>
          <LogIn aria-hidden="true" /> {busy ? 'Signing in…' : 'Sign in all demo users'}
        </button>
        <p className="subtle">Demo convention from the README: each password is the same as the username.</p>
      </div>
    </div>
  );
}

export default function App() {
  const { sessions } = useSessions();
  const api = useApi();
  const health = useHealth();
  const [page, setPage] = useState(pageFromHash);
  const [theme, setTheme] = useState(initialTheme);
  const [logOpen, setLogOpen] = useState(false);
  const [unread, setUnread] = useState(null);

  useEffect(() => {
    document.documentElement.dataset.theme = theme;
    localStorage.setItem('digibank-test-console.theme', theme);
  }, [theme]);

  useEffect(() => {
    const onHash = () => setPage(pageFromHash());
    window.addEventListener('hashchange', onHash);
    return () => window.removeEventListener('hashchange', onHash);
  }, []);

  const refreshUnread = useCallback(async () => {
    if (!sessions.client) {
      setUnread(null);
      return;
    }
    try {
      const r = await api('client', 'GET', '/api/notifications/my/unread-count', undefined, { background: true });
      setUnread(r.unreadCount);
    } catch {
      setUnread(null);
    }
  }, [api, sessions.client]);
  usePolling(refreshUnread, 5_000, Boolean(sessions.client));

  const signedIn = Object.keys(sessions).length > 0;
  const current = PAGES.find((p) => p.id === page);
  const Page = current.component;

  return (
    <>
      <div className={`app${logOpen ? ' log-open' : ''}`}>
        <aside className="sidebar">
          <div className="brand">
            <span className="brand-mark" aria-hidden="true"><BellRing /></span>
            <div>
              <div className="brand-title">DigiBank</div>
              <div className="brand-sub">Notification & Alert <b>· test</b></div>
            </div>
          </div>
          <nav className="nav" aria-label="Pages">
            <span className="nav-label">Test</span>
            {PAGES.map((p) => (
              <button
                key={p.id}
                type="button"
                className="nav-item"
                aria-current={p.id === page ? 'page' : undefined}
                onClick={() => { window.location.hash = `#/${p.id}`; }}
              >
                <p.icon aria-hidden="true" />
                {p.label}
                {p.id === 'inbox' && unread > 0
                  ? <span className="count" aria-label={`${unread} unread`}>{unread}</span>
                  : <span className="role-hint">{p.hint}</span>}
              </button>
            ))}
          </nav>
          <div className="sidebar-footer" aria-label="Health">
            <div className="health-row">
              <span className={`dot ${health.gateway === null ? '' : health.gateway ? 'up' : 'down'}`} aria-hidden="true" />
              Gateway :8080 {health.gateway === null ? '…' : health.gateway ? 'up' : 'down'}
            </div>
            <div className="health-row">
              <span className={`dot ${health.service === null ? '' : health.service ? 'up' : 'down'}`} aria-hidden="true" />
              Service :8087 {health.service === null ? '…' : health.service ? 'up' : 'down'}
            </div>
            <div className="health-row">
              <span className={`dot ${health.keycloak === null ? '' : health.keycloak ? 'up' : 'down'}`} aria-hidden="true" />
              Keycloak :8180 {health.keycloak === null ? '…' : health.keycloak ? 'up' : 'down'}
            </div>
          </div>
        </aside>

        <div className="main">
          <header className="topbar">
            <SessionBar />
            <span className="topbar-spacer" />
            <button
              type="button"
              className="icon-btn"
              onClick={() => setTheme(theme === 'dark' ? 'light' : 'dark')}
              aria-label={theme === 'dark' ? 'Switch to light theme' : 'Switch to dark theme'}
            >
              {theme === 'dark' ? <Sun aria-hidden="true" /> : <Moon aria-hidden="true" />}
            </button>
          </header>
          <main className="content">
            {signedIn ? <Page onUnreadChange={refreshUnread} /> : <Welcome />}
          </main>
        </div>
      </div>
      <RequestLog open={logOpen} onToggle={() => setLogOpen((o) => !o)} />
    </>
  );
}
