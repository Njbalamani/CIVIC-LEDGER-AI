import { useState, type FormEvent } from "react";
import { Navigate, useLocation, useNavigate } from "react-router-dom";
import { KeyRound, Loader2, ShieldCheck, Sparkles, User } from "lucide-react";
import { useAuth } from "../lib/auth";
import { errorMessage } from "../lib/api";

const DEMO_ACCOUNTS = [
  { username: "admin", password: "Password123!", role: "Finance Administrator" },
  { username: "dept.officer", password: "Password123!", role: "Department Officer" },
  { username: "procurement", password: "Password123!", role: "Procurement Officer" },
  { username: "auditor", password: "Password123!", role: "Auditor" },
  { username: "public", password: "Password123!", role: "Public User" },
];

export function Login() {
  const { token, user, login } = useAuth();
  const navigate = useNavigate();
  const location = useLocation();
  const [username, setUsername] = useState("admin");
  const [password, setPassword] = useState("Password123!");
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  if (token && user) {
    return <Navigate to={user.role === "PUBLIC" ? "/portal" : "/"} replace />;
  }

  const from = (location.state as { from?: string } | null)?.from || "/";

  async function handleSubmit(event: FormEvent) {
    event.preventDefault();
    setSubmitting(true);
    setError(null);
    try {
      await login(username.trim(), password);
      navigate(from, { replace: true });
    } catch (err) {
      setError(errorMessage(err));
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <div className="login-shell">
      <section className="login-hero">
        <div className="brand brand-lg">
          <span className="brand-mark">CL</span>
          <div className="brand-text">
            <strong>CivicLedger AI</strong>
            <span>Public finance transparency &amp; budget intelligence</span>
          </div>
        </div>
        <h1>Accountable public spending, made legible.</h1>
        <p className="login-lede">
          A unified workspace for budget planning, expenditure oversight, procurement
          transparency, and explainable anomaly review across government departments.
        </p>
        <ul className="login-points">
          <li>
            <ShieldCheck size={18} />
            <div>
              <strong>Role-aware oversight</strong>
              <span>Finance, department, procurement, and auditor workspaces with audit trails.</span>
            </div>
          </li>
          <li>
            <Sparkles size={18} />
            <div>
              <strong>Explainable signals</strong>
              <span>Anomalies and forecasts ship with factor explanations — never automatic verdicts.</span>
            </div>
          </li>
        </ul>
        <div className="login-disclaimer">
          Demonstration environment. All records are synthetic and clearly labelled; anomaly
          signals are review prompts, not proof of wrongdoing.
        </div>
      </section>

      <section className="login-panel">
        <div className="login-card">
          <header>
            <span className="eyebrow">Secure sign in</span>
            <h2>Welcome back</h2>
            <p>Use a demo account to explore the platform.</p>
          </header>

          <form onSubmit={handleSubmit} className="form">
            <label className="field">
              <span>Username</span>
              <div className="input-with-icon">
                <User size={16} />
                <input
                  value={username}
                  onChange={(event) => setUsername(event.target.value)}
                  autoComplete="username"
                  required
                />
              </div>
            </label>
            <label className="field">
              <span>Password</span>
              <div className="input-with-icon">
                <KeyRound size={16} />
                <input
                  type="password"
                  value={password}
                  onChange={(event) => setPassword(event.target.value)}
                  autoComplete="current-password"
                  required
                />
              </div>
            </label>

            {error && <div className="form-error">{error}</div>}

            <button type="submit" className="btn btn-primary btn-block" disabled={submitting}>
              {submitting ? <Loader2 className="spin" size={16} /> : null}
              {submitting ? "Signing in…" : "Sign in"}
            </button>
          </form>

          <div className="demo-accounts">
            <span className="demo-title">Demo accounts</span>
            <div className="demo-grid">
              {DEMO_ACCOUNTS.map((account) => (
                <button
                  key={account.username}
                  type="button"
                  className="demo-account"
                  onClick={() => {
                    setUsername(account.username);
                    setPassword(account.password);
                  }}
                >
                  <strong>{account.role}</strong>
                  <span>{account.username}</span>
                </button>
              ))}
            </div>
          </div>

          <a className="portal-link" href="/portal">
            Continue to the public transparency portal →
          </a>
        </div>
      </section>
    </div>
  );
}
