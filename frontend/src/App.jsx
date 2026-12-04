import { useEffect, useMemo, useState } from "react";

const EMPTY_TEXTS = Array.from({ length: 10 }, () => "");

async function request(path, options = {}) {
  const response = await fetch(path, {
    credentials: "same-origin",
    ...options,
    headers: {
      ...(options.body ? { "Content-Type": "application/json" } : {}),
      ...options.headers
    }
  });

  if (response.status === 204) return null;

  const raw = await response.text();
  const result = raw ? JSON.parse(raw) : null;
  if (!response.ok) {
    throw new Error(result?.message || "Something went wrong. Please try again.");
  }
  return result;
}

function countWords(value) {
  return value.trim() ? value.trim().split(/\s+/).length : 0;
}

function App() {
  const [user, setUser] = useState(null);
  const [checkingSession, setCheckingSession] = useState(true);
  const [authMode, setAuthMode] = useState("login");
  const [authError, setAuthError] = useState("");
  const [authLoading, setAuthLoading] = useState(false);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [texts, setTexts] = useState(EMPTY_TEXTS);
  const [history, setHistory] = useState([]);
  const [selected, setSelected] = useState(null);
  const [submitting, setSubmitting] = useState(false);
  const [loadingHistory, setLoadingHistory] = useState(false);
  const [pageError, setPageError] = useState("");

  const counts = useMemo(() => texts.map(countWords), [texts]);
  const readyToSubmit = counts.every((count) => count >= 150 && count <= 250);
  const totalWords = counts.reduce((total, count) => total + count, 0);

  useEffect(() => {
    request("/api/auth/me")
      .then((result) => setUser(result))
      .catch(() => setUser(null))
      .finally(() => setCheckingSession(false));
  }, []);

  useEffect(() => {
    if (!user) return;
    setLoadingHistory(true);
    request("/api/submissions")
      .then((result) => setHistory(result))
      .catch((error) => setPageError(error.message))
      .finally(() => setLoadingHistory(false));
  }, [user]);

  async function handleAuth(event) {
    event.preventDefault();
    setAuthLoading(true);
    setAuthError("");
    try {
      const result = await request(`/api/auth/${authMode === "signup" ? "signup" : "login"}`, {
        method: "POST",
        body: JSON.stringify({ email, password })
      });
      setUser(result);
      setPassword("");
    } catch (error) {
      setAuthError(error.message);
    } finally {
      setAuthLoading(false);
    }
  }

  async function handleLogout() {
    try {
      await request("/api/auth/logout", { method: "POST" });
      setUser(null);
      setHistory([]);
      setSelected(null);
      setTexts(EMPTY_TEXTS);
    } catch (error) {
      setPageError(error.message);
    }
  }

  function updateText(index, value) {
    setTexts((current) => current.map((text, itemIndex) => itemIndex === index ? value : text));
  }

  async function handleSubmit(event) {
    event.preventDefault();
    setPageError("");
    setSubmitting(true);
    try {
      const result = await request("/api/submissions", {
        method: "POST",
        body: JSON.stringify({ texts })
      });
      setSelected(result);
      setTexts(EMPTY_TEXTS);
      const updatedHistory = await request("/api/submissions");
      setHistory(updatedHistory);
    } catch (error) {
      setPageError(error.message);
    } finally {
      setSubmitting(false);
    }
  }

  async function openSubmission(id) {
    setPageError("");
    try {
      const result = await request(`/api/submissions/${id}`);
      setSelected(result);
      window.scrollTo({ top: 0, behavior: "smooth" });
    } catch (error) {
      setPageError(error.message);
    }
  }

  if (checkingSession) {
    return <main className="screen-center"><div className="loader" /><span>Getting things ready…</span></main>;
  }

  if (!user) {
    return (
      <main className="auth-page">
        <section className="auth-visual">
          <div className="brand brand-light"><span className="brand-mark">t</span> text analyzer</div>
          <div className="auth-copy">
            <span className="eyebrow">A little more perspective</span>
            <h1>See the story<br />inside your words.</h1>
            <p>Bring ten pieces of writing together. Find the shared themes, tone, and ideas worth carrying forward.</p>
            <div className="orbit-art" aria-hidden="true">
              <span className="orbit orbit-one" /><span className="orbit orbit-two" />
              <span className="orbit-dot dot-one" /><span className="orbit-dot dot-two" />
              <span className="orbit-dot dot-three" /><span className="orbit-core">✳</span>
            </div>
          </div>
          <p className="visual-foot">Thoughtful analysis, made simple.</p>
        </section>
        <section className="auth-panel">
          <div className="auth-card">
            <div className="brand brand-dark"><span className="brand-mark">t</span> text analyzer</div>
            <span className="eyebrow auth-eyebrow">{authMode === "signup" ? "Start fresh" : "Welcome back"}</span>
            <h2>{authMode === "signup" ? "Create your account" : "Sign in to continue"}</h2>
            <p className="muted">Your writing stays private to your account.</p>
            <form className="auth-form" onSubmit={handleAuth}>
              <label htmlFor="email">Email address</label>
              <input
                id="email"
                type="email"
                autoComplete="email"
                placeholder="you@example.com"
                value={email}
                onChange={(event) => setEmail(event.target.value)}
                required
                maxLength={320}
              />
              <label htmlFor="password">Password</label>
              <input
                id="password"
                type="password"
                autoComplete={authMode === "signup" ? "new-password" : "current-password"}
                placeholder="At least 8 characters"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                required
                minLength={8}
                maxLength={72}
              />
              {authError && <p className="form-error" role="alert">{authError}</p>}
              <button className="button button-primary auth-submit" disabled={authLoading}>
                {authLoading ? "Please wait…" : authMode === "signup" ? "Create account" : "Sign in"}
                {!authLoading && <span aria-hidden="true">→</span>}
              </button>
            </form>
            <p className="switch-auth">
              {authMode === "signup" ? "Already have an account?" : "New to Text Analyzer?"}
              <button type="button" onClick={() => {
                setAuthMode(authMode === "signup" ? "login" : "signup");
                setAuthError("");
              }}>
                {authMode === "signup" ? "Sign in" : "Create account"}
              </button>
            </p>
          </div>
          <span className="auth-note">Simple, secure, and yours.</span>
        </section>
      </main>
    );
  }

  return (
    <div className="app-shell">
      <header className="topbar">
        <a className="brand brand-dark" href="/" aria-label="Text Analyzer home">
          <span className="brand-mark">t</span> text analyzer
        </a>
        <div className="topbar-right">
          <span className="user-chip"><span className="user-avatar">{user.email.slice(0, 1).toUpperCase()}</span>{user.email}</span>
          <button type="button" className="button button-quiet" onClick={handleLogout}>Sign out</button>
        </div>
      </header>

      <main className="workspace">
        <section className="welcome-row">
          <div>
            <span className="eyebrow">YOUR WRITING, IN CONTEXT</span>
            <h1>Find the thread<br className="mobile-break" /> running through it all.</h1>
            <p>Share ten pieces. Get one thoughtful view of what they say together.</p>
          </div>
          <div className="welcome-stat"><span className="stat-number">10</span><span>texts, one<br />clearer picture</span></div>
        </section>

        {pageError && <div className="notice notice-error" role="alert">{pageError}<button onClick={() => setPageError("")} aria-label="Dismiss error">×</button></div>}

        {selected && (
          <section className="analysis-card" aria-live="polite">
            <div className="analysis-heading">
              <div>
                <span className="eyebrow">YOUR COMBINED ANALYSIS</span>
                <h2>The bigger picture</h2>
              </div>
              <span className="word-pill">{selected.analysis.wordCount} / 100 words</span>
            </div>
            <p className="analysis-text">{selected.analysis.text}</p>
            <div className="analysis-footer">
              <span><span className="status-dot" /> Generated with {selected.analysis.modelUsed}</span>
              <span>{new Date(selected.createdAt).toLocaleString()}</span>
            </div>
            <details className="source-details">
              <summary>Review the 10 submitted texts</summary>
              <div className="source-list">
                {selected.items.map((item) => (
                  <article className="source-item" key={item.position}>
                    <div><strong>Text {String(item.position).padStart(2, "0")}</strong><span>{item.wordCount} words</span></div>
                    <p>{item.content}</p>
                  </article>
                ))}
              </div>
            </details>
          </section>
        )}

        <div className="content-grid">
          <section className="form-card">
            <div className="section-heading">
              <div className="section-icon">01</div>
              <div>
                <span className="eyebrow">NEW ANALYSIS</span>
                <h2>Bring your writing together</h2>
              </div>
            </div>
            <div className="form-intro">
              <p>Add ten short texts. Each should be between 150 and 250 words.</p>
              <div className="progress-summary"><span>{counts.filter((count) => count >= 150 && count <= 250).length}</span> / 10 ready <i /></div>
            </div>

            <form onSubmit={handleSubmit} noValidate>
              <div className="text-grid">
                {texts.map((text, index) => {
                  const count = counts[index];
                  const valid = count >= 150 && count <= 250;
                  return (
                    <div className={`text-field ${valid ? "field-valid" : ""}`} key={index}>
                      <div className="field-heading">
                        <label htmlFor={`text-${index}`}>Text {String(index + 1).padStart(2, "0")}</label>
                        <span className={`counter ${count > 250 ? "counter-over" : valid ? "counter-valid" : ""}`}>
                          {count}<span> / 150–250</span>
                        </span>
                      </div>
                      <textarea
                        id={`text-${index}`}
                        value={text}
                        onChange={(event) => updateText(index, event.target.value)}
                        placeholder="Paste or write one piece of text here…"
                        aria-describedby={`hint-${index}`}
                        maxLength={12000}
                      />
                      <p className="field-hint" id={`hint-${index}`}>
                        {count === 0 ? "Your words, exactly as they are." :
                          count < 150 ? `${150 - count} more word${150 - count === 1 ? "" : "s"} to reach the minimum.` :
                            count > 250 ? `${count - 250} word${count - 250 === 1 ? "" : "s"} over the limit.` :
                              "Looks good — this text is ready."}
                      </p>
                    </div>
                  );
                })}
              </div>
              <div className="submit-row">
                <div className="total-count"><span className="total-icon">∑</span><span><strong>{totalWords.toLocaleString()}</strong> total words across 10 texts</span></div>
                <button className="button button-primary submit-button" disabled={!readyToSubmit || submitting}>
                  {submitting ? <><span className="button-spinner" /> Reading your texts…</> : <>Analyze all 10 <span aria-hidden="true">→</span></>}
                </button>
              </div>
              {submitting && <p className="loading-note">This can take a few moments. Keep this page open while the analysis is running.</p>}
            </form>
          </section>

          <aside className="history-card">
            <div className="section-heading history-heading">
              <div className="section-icon section-icon-history">↺</div>
              <div><span className="eyebrow">YOUR LIBRARY</span><h2>Recent analyses</h2></div>
            </div>
            {loadingHistory ? (
              <div className="history-state"><div className="loader loader-small" />Loading your history…</div>
            ) : history.length === 0 ? (
              <div className="history-state empty-state">
                <div className="empty-art">✳</div>
                <strong>Your story starts here.</strong>
                <span>Once you analyze your first set of texts, it’ll be waiting here.</span>
              </div>
            ) : (
              <div className="history-list">
                {history.map((item, index) => (
                  <button
                    className={`history-item ${selected?.id === item.id ? "history-item-active" : ""}`}
                    key={item.id}
                    onClick={() => openSubmission(item.id)}
                  >
                    <span className="history-number">{String(history.length - index).padStart(2, "0")}</span>
                    <span className="history-item-copy">
                      <span>{new Date(item.createdAt).toLocaleDateString(undefined, { month: "short", day: "numeric", year: "numeric" })}</span>
                      <small>{item.analysisWordCount} word analysis</small>
                    </span>
                    <span className="history-arrow">↗</span>
                  </button>
                ))}
              </div>
            )}
            <div className="history-foot">
              <span className="privacy-mark">◈</span>
              Your analyses are private to your account.
            </div>
          </aside>
        </div>
        <footer className="page-footer"><span>TEXT ANALYZER</span><span>Made for clearer thinking.</span></footer>
      </main>
    </div>
  );
}

export default App;
