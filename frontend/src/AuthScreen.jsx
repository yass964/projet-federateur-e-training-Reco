import { useState } from 'react';

const API_URL = (import.meta.env.VITE_API_URL || '').replace(/\/$/, '');
const API_LABEL = API_URL || 'le proxy local /api';

function Logo() {
  return (
    <a className="auth-brand" href="#" aria-label="e-Training Reco">
      <span className="auth-brand-mark"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d="M12 3 3.5 7.5 12 12l8.5-4.5L12 3Z" /><path d="m5 10 7 3.8 7-3.8M5 13.5l7 3.8 7-3.8M12 12v9" /></svg></span>
      <span>e-Training<span>Reco</span></span>
    </a>
  );
}

function getErrorMessage(payload, status) {
  if (payload?.message) return payload.message;
  if (status === 401) return 'L’e-mail ou le mot de passe est incorrect.';
  if (status === 409) return 'Un compte utilise déjà cette adresse e-mail.';
  if (status === 422) return 'Vérifiez les informations saisies et réessayez.';
  return 'Une erreur est survenue. Veuillez réessayer.';
}

export default function AuthScreen({ csrfToken, refreshCsrfToken, onAuthenticated, connectionError, onRetry }) {
  const [mode, setMode] = useState('login');
  const [form, setForm] = useState({ firstName: '', lastName: '', email: '', password: '', confirmPassword: '' });
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  const updateField = (event) => {
    setForm((current) => ({ ...current, [event.target.name]: event.target.value }));
    setError('');
  };

  const switchMode = (nextMode) => {
    setMode(nextMode);
    setError('');
  };

  const submit = async (event) => {
    event.preventDefault();
    const email = form.email.trim();
    if (mode === 'register') {
      if (form.password.length < 8) {
        setError('Choisissez un mot de passe d’au moins 8 caractères.');
        return;
      }
      if (new TextEncoder().encode(form.password).length > 72) {
        setError('Le mot de passe ne peut pas dépasser 72 octets.');
        return;
      }
      if (form.password !== form.confirmPassword) {
        setError('Les deux mots de passe ne correspondent pas.');
        return;
      }
    }

    setLoading(true);
    setError('');
    try {
      const token = csrfToken || await refreshCsrfToken();
      const endpoint = mode === 'register' ? 'register' : 'login';
      const body = mode === 'register'
        ? { firstName: form.firstName.trim(), lastName: form.lastName.trim(), email, password: form.password }
        : { email, password: form.password };
      const response = await fetch(`${API_URL}/api/v1/auth/${endpoint}`, {
        method: 'POST',
        credentials: 'include',
        headers: {
          'Content-Type': 'application/json',
          Accept: 'application/json',
          'X-XSRF-TOKEN': token,
        },
        body: JSON.stringify(body),
      });
      let payload = null;
      try {
        payload = await response.json();
      } catch {
        payload = null;
      }
      if (!response.ok) {
        const details = Array.isArray(payload?.details) ? payload.details.map((item) => item.message).filter(Boolean).join(' ') : '';
        throw new Error(details || getErrorMessage(payload, response.status));
      }
      const nextToken = await refreshCsrfToken();
      onAuthenticated(payload, nextToken);
    } catch (requestError) {
      setError(requestError instanceof TypeError
        ? `Impossible de joindre le backend via ${API_LABEL}. Vérifiez qu’il est démarré.`
        : requestError.message || 'Une erreur est survenue. Veuillez réessayer.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <main className="auth-page">
      <section className="auth-showcase">
        <div className="auth-showcase-inner">
          <Logo />
          <div className="auth-showcase-copy">
            <span className="auth-kicker"><span /> VOTRE AVENIR, À VOTRE RYTHME</span>
            <h1>Le prochain chapitre<br />de votre carrière<br /><span>commence ici.</span></h1>
            <p>Un profil, vos ambitions, et les formations qui vous feront avancer. Votre parcours professionnel mérite d’être personnel.</p>
            <div className="auth-benefits">
              <div><span className="benefit-check">✓</span><span><strong>Un espace à vous</strong><small>Votre profil et vos analyses, réunis.</small></span></div>
              <div><span className="benefit-check">✓</span><span><strong>Des choix éclairés</strong><small>Des recommandations adaptées à vos objectifs.</small></span></div>
            </div>
          </div>
          <div className="auth-showcase-footer"><span>© {new Date().getFullYear()} e-Training Reco</span><span>Apprendre. Évoluer. Réussir.</span></div>
          <span className="auth-orb auth-orb-one" /><span className="auth-orb auth-orb-two" />
        </div>
      </section>

      <section className="auth-main">
        <div className="auth-mobile-brand"><Logo /></div>
        <div className="auth-card">
          <div className="auth-card-heading">
            <span className="auth-card-icon">{mode === 'register' ? '✦' : '↗'}</span>
            <div className="auth-card-eyebrow">ESPACE CANDIDAT</div>
            <h2>{mode === 'register' ? 'Créez votre compte' : 'Ravi de vous revoir'}</h2>
            <p>{mode === 'register' ? 'Quelques informations pour démarrer votre parcours.' : 'Connectez-vous pour retrouver votre espace personnalisé.'}</p>
          </div>

          {connectionError && (
            <div className="auth-connection-error" role="status">
              <span>{connectionError}</span>
              <button type="button" onClick={onRetry}>Réessayer</button>
            </div>
          )}

          <div className="auth-tabs" role="tablist" aria-label="Connexion ou création de compte">
            <button type="button" role="tab" aria-selected={mode === 'login'} className={mode === 'login' ? 'selected' : ''} onClick={() => switchMode('login')}>Connexion</button>
            <button type="button" role="tab" aria-selected={mode === 'register'} className={mode === 'register' ? 'selected' : ''} onClick={() => switchMode('register')}>Créer un compte</button>
          </div>

          <form className="auth-form" onSubmit={submit} noValidate>
            {mode === 'register' && (
              <div className="auth-name-grid">
                <div className="auth-field">
                  <label htmlFor="firstName">Prénom <span>*</span></label>
                  <input id="firstName" name="firstName" autoComplete="given-name" maxLength="80" value={form.firstName} onChange={updateField} placeholder="Votre prénom" required />
                </div>
                <div className="auth-field">
                  <label htmlFor="lastName">Nom <span>*</span></label>
                  <input id="lastName" name="lastName" autoComplete="family-name" maxLength="80" value={form.lastName} onChange={updateField} placeholder="Votre nom" required />
                </div>
              </div>
            )}
            <div className="auth-field">
              <label htmlFor="email">Adresse e-mail <span>*</span></label>
              <div className="auth-input-icon">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><rect x="3" y="5" width="18" height="14" rx="2" /><path d="m3 7 9 6 9-6" /></svg>
                <input id="email" name="email" type="email" autoComplete="email" maxLength="255" value={form.email} onChange={updateField} placeholder="vous@exemple.com" required />
              </div>
            </div>
            <div className="auth-field">
              <div className="auth-label-row"><label htmlFor="password">Mot de passe <span>*</span></label>{mode === 'register' && <small>8 caractères minimum</small>}</div>
              <div className="auth-input-icon">
                <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><rect x="4" y="10" width="16" height="11" rx="2" /><path d="M8 10V7a4 4 0 0 1 8 0v3M12 14v3" /></svg>
                <input id="password" name="password" type="password" autoComplete={mode === 'register' ? 'new-password' : 'current-password'} maxLength="72" value={form.password} onChange={updateField} placeholder="••••••••••" required />
              </div>
            </div>
            {mode === 'register' && (
              <div className="auth-field">
                <label htmlFor="confirmPassword">Confirmer le mot de passe <span>*</span></label>
                <div className="auth-input-icon">
                  <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><rect x="4" y="10" width="16" height="11" rx="2" /><path d="M8 10V7a4 4 0 0 1 8 0v3M12 14v3" /></svg>
                  <input id="confirmPassword" name="confirmPassword" type="password" autoComplete="new-password" maxLength="72" value={form.confirmPassword} onChange={updateField} placeholder="Répétez votre mot de passe" required />
                </div>
              </div>
            )}

            {error && <div className="auth-form-error" role="alert">{error}</div>}

            <button className="auth-submit" type="submit" disabled={loading}>
              {loading ? <><span className="auth-spinner" /> {mode === 'register' ? 'Création du compte…' : 'Connexion…'}</> : <>{mode === 'register' ? 'Créer mon compte' : 'Me connecter'} <span aria-hidden="true">→</span></>}
            </button>
          </form>

          <div className="auth-security-note"><svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.7" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d="M12 22s8-4 8-11V5l-8-3-8 3v6c0 7 8 11 8 11Z" /><path d="m9 12 2 2 4-4" /></svg><span>Connexion sécurisée · Vos données restent protégées</span></div>
        </div>
        <p className="auth-legal">En continuant, vous acceptez que vos informations servent à gérer votre compte et vos recommandations.</p>
      </section>
    </main>
  );
}
