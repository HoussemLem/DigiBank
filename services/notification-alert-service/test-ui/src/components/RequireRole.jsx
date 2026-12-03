import { LogIn, Lock } from 'lucide-react';
import { useSessions } from '../lib/session.jsx';
import { DEMO_USERS } from '../lib/constants.js';
import { useToast } from './Toast.jsx';

/** Renders children only when one of the roles is signed in; otherwise offers to sign in. */
export default function RequireRole({ roles, children }) {
  const { sessions, login } = useSessions();
  const toast = useToast();
  const role = roles.find((r) => sessions[r]);
  if (role) return children(role);
  const user = DEMO_USERS[roles[0]];
  return (
    <div className="card">
      <div className="empty">
        <Lock aria-hidden="true" />
        <strong>Sign in as {user.label.toLowerCase()} to use this page</strong>
        <p>{user.description}.</p>
        <button
          type="button"
          className="btn primary"
          onClick={() => login(user.role, user.username, user.username)
            .then(() => toast.success(`Signed in as ${user.username}.`))
            .catch((e) => toast.error(e.message))}
        >
          <LogIn aria-hidden="true" /> Sign in {user.username}
        </button>
      </div>
    </div>
  );
}
