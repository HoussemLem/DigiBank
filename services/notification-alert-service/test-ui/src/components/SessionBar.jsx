import { useEffect, useState } from 'react';
import { LogIn, LogOut } from 'lucide-react';
import { useSessions } from '../lib/session.jsx';
import { DEMO_USERS } from '../lib/constants.js';
import { useToast } from './Toast.jsx';

function useNow(intervalMs) {
  const [now, setNow] = useState(Date.now());
  useEffect(() => {
    const id = setInterval(() => setNow(Date.now()), intervalMs);
    return () => clearInterval(id);
  }, [intervalMs]);
  return now;
}

/** Top bar chips: who is signed in for each role, with sign in / sign out. */
export default function SessionBar() {
  const { sessions, login, logout } = useSessions();
  const toast = useToast();
  const now = useNow(15_000);

  const signIn = async (user) => {
    try {
      await login(user.role, user.username, user.username);
      toast.success(`Signed in as ${user.username}.`);
    } catch (e) {
      toast.error(`${user.username}: ${e.message}`);
    }
  };

  return (
    <div className="row" aria-label="Demo sessions">
      {Object.values(DEMO_USERS).map((user) => {
        const s = sessions[user.role];
        const initials = user.label.slice(0, 2).toUpperCase();
        if (!s) {
          return (
            <button key={user.role} type="button" className="session off" onClick={() => signIn(user)}>
              <span className={`avatar ${user.role}`} aria-hidden="true">{initials}</span>
              <span className="who">
                {user.label}
                <small>signed out</small>
              </span>
              <LogIn aria-hidden="true" width={16} height={16} />
            </button>
          );
        }
        const minutes = Math.max(0, Math.round((s.refreshExpiresAt - now) / 60000));
        return (
          <div key={user.role} className="session" title={`${s.email || ''}\nuser id: ${s.userId}`}>
            <span className={`avatar ${user.role}`} aria-hidden="true">{initials}</span>
            <span className="who">
              {s.username}
              <small>{user.label} · auto-refresh · {minutes} min left</small>
            </span>
            <button type="button" className="icon-btn sm" onClick={() => logout(user.role)} aria-label={`Sign out ${s.username}`}>
              <LogOut aria-hidden="true" />
            </button>
          </div>
        );
      })}
    </div>
  );
}
