import { useEffect, useState } from 'react';
import AuthScreen from './AuthScreen.jsx';

const API_URL = (import.meta.env.VITE_API_URL || '').replace(/\/$/, '');
const API_LABEL = API_URL || 'le proxy local /api';
const MAX_OBJECTIVES = 2000;
const MAX_SKILLS = 2000;

async function requestCsrfToken() {
  const response = await fetch(`${API_URL}/api/v1/auth/csrf`, {
    credentials: 'include',
    headers: { Accept: 'application/json' },
  });
  if (!response.ok) throw new Error('Impossible de préparer une session sécurisée.');
  const payload = await response.json();
  if (!payload?.token) throw new Error('Le backend n’a pas fourni de jeton CSRF.');
  return payload.token;
}

const suggestions = [
  { label: 'Développer des API', objective: 'Je veux développer des API REST robustes avec Java et Spring Boot.', skills: 'Java, SQL, notions de HTTP', level: 'INTERMEDIAIRE' },
  { label: 'Explorer la data et l’IA', objective: 'Je souhaite analyser des données et découvrir le machine learning avec Python.', skills: 'Python, statistiques de base', level: 'DEBUTANT' },
  { label: 'Automatiser mes déploiements', objective: 'Je veux automatiser les tests et le déploiement de mes applications avec une chaîne CI/CD.', skills: 'Git, Docker, tests', level: 'INTERMEDIAIRE' },
];

function Icon({ name, size = 20, className = '' }) {
  const paths = {
    logo: <><path d="M12 3 3.5 7.5 12 12l8.5-4.5L12 3Z" /><path d="m5 10 7 3.8 7-3.8M5 13.5l7 3.8 7-3.8M12 12v9" /></>,
    sparkles: <><path d="m12 3 1.8 5.2L19 10l-5.2 1.8L12 17l-1.8-5.2L5 10l5.2-1.8L12 3Z" /><path d="m19 14 .9 2.1L22 17l-2.1.9L19 20l-.9-2.1L16 17l2.1-.9L19 14Z" /></>,
    arrow: <><path d="M5 12h14" /><path d="m13 6 6 6-6 6" /></>,
    target: <><circle cx="12" cy="12" r="9" /><circle cx="12" cy="12" r="5" /><circle cx="12" cy="12" r="1" /></>,
    book: <><path d="M4 5.5A2.5 2.5 0 0 1 6.5 3H20v17H6.5A2.5 2.5 0 0 1 4 17.5v-12Z" /><path d="M4 16.5A2.5 2.5 0 0 1 6.5 14H20M8 7h8M8 10h6" /></>,
    clock: <><circle cx="12" cy="12" r="9" /><path d="M12 7v5l3 2" /></>,
    check: <path d="m5 12 4 4L19 6" />,
    chevron: <path d="m7 10 5 5 5-5" />,
    warning: <><path d="M10.3 3.9 2.5 17.4A1.8 1.8 0 0 0 4 20h16a1.8 1.8 0 0 0 1.5-2.6L13.7 3.9a2 2 0 0 0-3.4 0Z" /><path d="M12 9v4M12 17h.01" /></>,
    close: <><path d="m18 6-12 12M6 6l12 12" /></>,
    shield: <><path d="M12 22s8-4 8-11V5l-8-3-8 3v6c0 7 8 11 8 11Z" /><path d="m9 12 2 2 4-4" /></>,
    user: <><circle cx="12" cy="8" r="4" /><path d="M5 21a7 7 0 0 1 14 0" /></>,
    compass: <><circle cx="12" cy="12" r="9" /><path d="m15.5 8.5-2.2 4.8-4.8 2.2 2.2-4.8 4.8-2.2Z" /></>,
    send: <><path d="m22 2-7 20-4-9-9-4 20-7ZM22 2 11 13" /></>,
    checkCircle: <><circle cx="12" cy="12" r="9" /><path d="m8 12 2.5 2.5L16 9" /></>,
    bolt: <path d="m13 2-3 8h7l-6 12 1-9H5l8-11Z" />,
    sliders: <><path d="M4 6h16M4 12h16M4 18h16" /><circle cx="8" cy="6" r="2" /><circle cx="16" cy="12" r="2" /><circle cx="10" cy="18" r="2" /></>,
  };

  return (
    <svg className={className} width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">
      {paths[name]}
    </svg>
  );
}

function getErrorMessage(error, status) {
  if (error?.message) return error.message;
  if (status === 401) return 'Votre session a expiré. Reconnectez-vous pour continuer.';
  if (status === 403) return 'Cette analyse est réservée aux comptes candidat.';
  if (status === 422) return 'Certains champs ne sont pas valides. Vérifiez les informations saisies.';
  if (status === 502 || status === 503 || status === 504) return 'Le service de recommandation est momentanément indisponible. Réessayez dans quelques instants.';
  return 'Une erreur est survenue pendant l’analyse. Vérifiez la connexion à l’API et réessayez.';
}

function ErrorMessage({ error, onDismiss }) {
  if (!error) return null;
  return (
    <div className="error-banner" role="alert">
      <Icon name="warning" size={19} />
      <div>
        <strong>Analyse impossible</strong>
        <p>{error}</p>
      </div>
      <button className="icon-button error-close" type="button" onClick={onDismiss} aria-label="Fermer le message">
        <Icon name="close" size={17} />
      </button>
    </div>
  );
}

function RecommendationCard({ item }) {
  const score = Math.round(Math.max(0, Math.min(1, Number(item.score) || 0)) * 100);
  const keywords = Array.isArray(item.matchedKeywords) ? item.matchedKeywords : [];
  return (
    <article className={`recommendation-card recommendation-card-${item.rank}`}>
      <div className="recommendation-top">
        <span className={`rank-badge rank-${item.rank}`}>{item.rank === 1 ? 'Meilleur choix' : `Choix ${item.rank}`}</span>
        <span className="score-label">{score}% de correspondance</span>
      </div>
      <div className="score-track" aria-label={`${score}% de correspondance`}>
        <span style={{ width: `${score}%` }} />
      </div>
      <h3>{item.themeName}</h3>
      <p className="recommendation-reason">{item.reason}</p>
      {keywords.length > 0 && (
        <div className="keyword-list" aria-label="Mots-clés associés">
          {keywords.map((keyword) => <span className="keyword" key={keyword}>{keyword}</span>)}
        </div>
      )}
    </article>
  );
}

function Results({ result, onReset }) {
  const recommendations = Array.isArray(result.recommendations) ? result.recommendations : [];
  const warnings = Array.isArray(result.warnings) ? result.warnings : [];
  return (
    <section className="results-section" aria-live="polite">
      <div className="results-heading">
        <div>
          <div className="eyebrow"><span className="eyebrow-dot" /> VOTRE SÉLECTION PERSONNALISÉE</div>
          <h2>Les formations faites pour vous</h2>
          <p>Un parcours recommandé à partir de vos objectifs et de votre profil.</p>
        </div>
        <button className="secondary-button" type="button" onClick={onReset}>Nouvelle analyse</button>
      </div>

      {warnings.length > 0 && (
        <div className="notice-banner">
          <Icon name="warning" size={18} />
          <span>{warnings.join(' ')}</span>
        </div>
      )}

      {recommendations.length > 0 ? (
        <div className="recommendation-list">
          {recommendations.map((item) => <RecommendationCard item={item} key={`${item.rank}-${item.themeId}`} />)}
        </div>
      ) : (
        <div className="empty-results">L’analyse n’a renvoyé aucune formation. Réessayez avec un objectif plus détaillé.</div>
      )}

      <div className="result-footnote">
        <span><Icon name="shield" size={16} /> Recommandations générées par IA</span>
        <span><Icon name="clock" size={16} /> {result.latencyMs != null ? `${result.latencyMs} ms` : 'Analyse terminée'}</span>
        {result.strategy && <span className="strategy-label">{result.strategy === 'popular_fallback' ? 'Sélection populaire' : 'Correspondance sémantique'}</span>}
      </div>
    </section>
  );
}

function App() {
  const [form, setForm] = useState({ objectives: '', skills: '', level: '' });
  const [user, setUser] = useState(null);
  const [authReady, setAuthReady] = useState(false);
  const [csrfToken, setCsrfToken] = useState('');
  const [authError, setAuthError] = useState('');
  const [result, setResult] = useState(null);
  const [loading, setLoading] = useState(false);
  const [loggingOut, setLoggingOut] = useState(false);
  const [error, setError] = useState('');
  const [formError, setFormError] = useState('');

  useEffect(() => {
    let active = true;
    const restoreSession = async () => {
      try {
        const token = await requestCsrfToken();
        const response = await fetch(`${API_URL}/api/v1/auth/me`, {
          credentials: 'include',
          headers: { Accept: 'application/json' },
        });
        if (response.status === 401) {
          if (active) setCsrfToken(token);
          return;
        }
        if (!response.ok) throw new Error('Impossible de vérifier la session.');
        const profile = await response.json();
        if (active) {
          setCsrfToken(token);
          setUser(profile);
        }
      } catch (requestError) {
        if (active) {
          setAuthError(requestError instanceof TypeError
                ? `Backend indisponible via ${API_LABEL}. Démarrez l’API pour vous connecter.`
            : requestError.message);
        }
      } finally {
        if (active) setAuthReady(true);
      }
    };
    restoreSession();
    return () => { active = false; };
  }, []);

  const refreshCsrfToken = async () => {
    const token = await requestCsrfToken();
    setCsrfToken(token);
    setAuthError('');
    return token;
  };

  const handleAuthenticated = (profile, token) => {
    setUser(profile);
    setCsrfToken(token);
    setAuthError('');
  };

  const logout = async () => {
    setLoggingOut(true);
    setError('');
    try {
      const token = csrfToken || await refreshCsrfToken();
      const response = await fetch(`${API_URL}/api/v1/auth/logout`, {
        method: 'POST',
        credentials: 'include',
        headers: { 'X-XSRF-TOKEN': token },
      });
      if (!response.ok) throw new Error('La déconnexion a échoué. Réessayez.');
      setUser(null);
      setResult(null);
      setCsrfToken('');
      try {
        await refreshCsrfToken();
      } catch (requestError) {
        setAuthError(requestError instanceof TypeError
          ? `Backend indisponible via ${API_LABEL}. Réessayez avant de vous reconnecter.`
          : requestError.message);
      }
    } catch (requestError) {
      setError(requestError instanceof TypeError
        ? `Impossible de joindre le backend via ${API_LABEL}.`
        : requestError.message || 'La déconnexion a échoué. Réessayez.');
    } finally {
      setLoggingOut(false);
    }
  };

  const updateField = (event) => {
    const { name, value } = event.target;
    setForm((current) => ({ ...current, [name]: value }));
    if (error) setError('');
    if (formError) setFormError('');
  };

  const selectSuggestion = (suggestion) => {
    setForm((current) => ({ ...current, ...suggestion }));
    setError('');
    setFormError('');
  };

  const reset = () => {
    setResult(null);
    setError('');
    setFormError('');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  };

  const analyze = async (event) => {
    event.preventDefault();
    if (form.objectives.trim().length < 5) {
      setFormError('Décrivez votre objectif en au moins 5 caractères.');
      return;
    }
    if (form.objectives.length > MAX_OBJECTIVES || form.skills.length > MAX_SKILLS) {
      setFormError(`Respectez la limite de ${MAX_OBJECTIVES} caractères par champ.`);
      return;
    }

    setLoading(true);
    setError('');
    setFormError('');
    setResult(null);
    try {
      const token = csrfToken || await refreshCsrfToken();
      const response = await fetch(`${API_URL}/api/v1/analyze`, {
        method: 'POST',
        credentials: 'include',
        headers: { 'Content-Type': 'application/json', Accept: 'application/json', 'X-XSRF-TOKEN': token },
        body: JSON.stringify({
          objectives: form.objectives.trim(),
          skills: form.skills.trim() || null,
          level: form.level || null,
        }),
      });
      let payload;
      try {
        payload = await response.json();
      } catch {
        payload = null;
      }
      if (!response.ok) {
        const detailMessages = Array.isArray(payload?.details) ? payload.details.map((item) => item.message).filter(Boolean).join(' ') : '';
        throw new Error(detailMessages || getErrorMessage(payload, response.status));
      }
      setResult(payload);
      window.setTimeout(() => document.getElementById('results')?.scrollIntoView({ behavior: 'smooth', block: 'start' }), 50);
    } catch (requestError) {
      setError(requestError instanceof TypeError
        ? `Impossible de joindre l’API via ${API_LABEL}. Vérifiez que le backend est démarré.`
        : requestError.message || getErrorMessage());
    } finally {
      setLoading(false);
    }
  };

  if (!authReady) {
    return <main className="auth-loading"><span className="auth-spinner" /> Préparation de votre espace sécurisé…</main>;
  }
  if (!user) {
    const retryCsrfToken = async () => {
      try {
        await refreshCsrfToken();
      } catch (requestError) {
        setAuthError(requestError instanceof TypeError
          ? `Backend indisponible via ${API_LABEL}. Démarrez l’API pour vous connecter.`
          : requestError.message);
      }
    };
    return (
      <AuthScreen
        csrfToken={csrfToken}
        refreshCsrfToken={refreshCsrfToken}
        onAuthenticated={handleAuthenticated}
        connectionError={authError}
        onRetry={retryCsrfToken}
      />
    );
  }

  return (
    <div className="app-shell">
      <aside className="sidebar">
        <a className="brand" href="#" aria-label="e-Training Reco, accueil">
          <span className="brand-mark"><Icon name="logo" size={24} /></span>
          <span className="brand-name">e-Training<span>Reco</span></span>
        </a>

        <div className="workspace-label">ESPACE CANDIDAT</div>
        <nav className="side-nav" aria-label="Navigation principale">
          <a className="nav-item active" href="#analyse"><Icon name="sparkles" size={19} /> Nouvelle analyse</a>
          <a className="nav-item" href="#comment-ca-marche"><Icon name="compass" size={19} /> Comment ça marche</a>
        </nav>

        <div className="sidebar-spacer" />
        <div className="sidebar-help">
          <span className="help-icon"><Icon name="target" size={20} /></span>
          <strong>Votre avenir commence ici</strong>
          <p>Quelques mots suffisent pour trouver votre prochaine formation.</p>
          <a href="#analyse">Trouver ma formation <Icon name="arrow" size={15} /></a>
        </div>
        <div className="sidebar-footer">
          <span className="avatar">{user.firstName[0]}{user.lastName[0]}</span>
          <span className="profile-caption"><strong>{user.firstName} {user.lastName}</strong><small>{user.email}</small></span>
          <span className="online-dot" aria-label="Connecté" />
        </div>
      </aside>

      <main className="main-content">
        <header className="topbar">
          <div className="breadcrumb"><span>Accueil</span><span className="breadcrumb-separator">/</span><strong>Recommandations</strong></div>
          <div className="topbar-meta">
            <span className="secure-label"><Icon name="shield" size={16} /> Bonjour, {user.firstName}</span>
            <span className="topbar-avatar">{user.firstName[0]}{user.lastName[0]}</span>
            <button className="logout-button" type="button" onClick={logout} disabled={loggingOut}>
              {loggingOut ? 'Déconnexion…' : 'Déconnexion'}
            </button>
          </div>
        </header>

        <div className="content-wrap">
          <section className="hero" id="analyse">
            <div className="hero-copy">
              <div className="eyebrow"><span className="eyebrow-dot" /> LE BON PARCOURS, AU BON MOMENT</div>
              <h1>Apprenez ce qui vous<br className="desktop-break" /> fait <span>vraiment avancer.</span></h1>
              <p>Parlez-nous de vos ambitions. Notre intelligence artificielle trouve les formations qui vous rapprochent de vos objectifs.</p>
              <div className="hero-proof">
                <span><Icon name="checkCircle" size={17} /> Analyse personnalisée</span>
                <span><Icon name="bolt" size={16} /> Résultat en quelques secondes</span>
              </div>
            </div>
            <div className="hero-art" aria-hidden="true">
              <div className="art-glow" />
              <div className="orbit orbit-one" />
              <div className="orbit orbit-two" />
              <div className="art-core"><Icon name="sparkles" size={42} /></div>
              <div className="floating-card card-top"><span className="float-icon"><Icon name="target" size={17} /></span><span><strong>Vos objectifs</strong><small>Au cœur de l’analyse</small></span></div>
              <div className="floating-card card-bottom"><span className="float-check"><Icon name="check" size={17} /></span><span><strong>Parcours trouvé</strong><small>Fait pour vous</small></span></div>
              <span className="art-dot dot-one" /><span className="art-dot dot-two" /><span className="art-dot dot-three" />
            </div>
          </section>

          <div className="section-title-row">
            <div>
              <h2>Commençons par vous</h2>
              <p>Quelques informations pour trouver les formations qui vous correspondent.</p>
            </div>
            <span className="required-note"><span>*</span> Champs obligatoires</span>
          </div>

          <div className="workspace-grid">
            <section className="form-panel">
              <div className="panel-heading">
                <span className="panel-icon"><Icon name="user" size={20} /></span>
                <div><h3>Votre profil</h3><p>Personnalisons votre expérience</p></div>
                <span className="step-count">01 <span>/ 01</span></span>
              </div>
              <div className="panel-divider" />

              <ErrorMessage error={error} onDismiss={() => setError('')} />

              <form onSubmit={analyze} noValidate>
                <div className="identity-card">
                  <span className="identity-avatar">{user.firstName[0]}{user.lastName[0]}</span>
                  <span className="identity-details"><strong>{user.firstName} {user.lastName}</strong><small>{user.email}</small></span>
                  <span className="identity-tag">Compte candidat</span>
                </div>

                <div className="field-group">
                  <div className="label-row"><label htmlFor="objectives">Quels sont vos objectifs ? <span className="required-star">*</span></label><span className={`character-count ${form.objectives.length > MAX_OBJECTIVES ? 'over-limit' : ''}`}>{form.objectives.length}/{MAX_OBJECTIVES}</span></div>
                  <textarea id="objectives" name="objectives" value={form.objectives} onChange={updateField} rows="4" maxLength={MAX_OBJECTIVES + 1} placeholder="Ex. Je souhaite apprendre à créer des applications web et automatiser leur déploiement..." required aria-describedby="objectives-hint" />
                  <small className="field-hint" id="objectives-hint">Plus vous êtes précis, plus nos recommandations seront pertinentes.</small>
                </div>

                <div className="field-group">
                  <div className="label-row"><label htmlFor="skills">Quelles sont vos compétences actuelles ?</label><span className="optional-label">OPTIONNEL</span></div>
                  <textarea className="skills-input" id="skills" name="skills" value={form.skills} onChange={updateField} rows="2" maxLength={MAX_SKILLS + 1} placeholder="Ex. Java, gestion de projet, bases en SQL..." />
                  <div className="skills-footer"><small className="field-hint">Débutant ou expert, chaque profil a sa place.</small><span className={`character-count ${form.skills.length > MAX_SKILLS ? 'over-limit' : ''}`}>{form.skills.length}/{MAX_SKILLS}</span></div>
                </div>

                <div className="field-group level-group">
                  <div className="label-row"><label htmlFor="level">Votre niveau actuel</label><span className="optional-label">OPTIONNEL</span></div>
                  <div className="select-wrap">
                    <Icon name="sliders" size={18} className="field-icon" />
                    <select id="level" name="level" value={form.level} onChange={updateField}>
                      <option value="">Sélectionnez votre niveau</option>
                      <option value="DEBUTANT">Débutant</option>
                      <option value="INTERMEDIAIRE">Intermédiaire</option>
                      <option value="AVANCE">Avancé</option>
                    </select>
                    <Icon name="chevron" size={17} className="select-chevron" />
                  </div>
                </div>

                {formError && <p className="form-error" role="alert">{formError}</p>}

                <div className="privacy-note"><Icon name="shield" size={17} /><span>Votre profil est transmis au service de recommandation et le résultat de l’analyse est enregistré.</span></div>
                <button className="submit-button" type="submit" disabled={loading}>
                  {loading ? <><span className="spinner" /> Analyse en cours...</> : <>Trouver mes formations <Icon name="arrow" size={18} /></>}
                </button>
              </form>
            </section>

            <aside className="side-content">
              <section className="suggestion-panel">
                <div className="aside-heading"><span className="aside-icon"><Icon name="sparkles" size={18} /></span><div><h3>Besoin d’inspiration ?</h3><p>Choisissez un exemple pour démarrer</p></div></div>
                <div className="suggestion-list">
                  {suggestions.map((suggestion) => (
                    <button className="suggestion-item" type="button" key={suggestion.label} onClick={() => selectSuggestion(suggestion)}>
                      <span>{suggestion.label}</span><Icon name="arrow" size={16} />
                    </button>
                  ))}
                </div>
              </section>

              <section className="how-panel" id="comment-ca-marche">
                <div className="aside-heading"><span className="how-icon"><Icon name="compass" size={18} /></span><div><h3>Simple comme 1, 2, 3</h3><p>Votre parcours en quelques clics</p></div></div>
                <div className="steps-list">
                  <div className="step-item"><span className="step-number">1</span><div><strong>Parlez-nous de vous</strong><p>Vos envies, votre expérience, vos ambitions.</p></div></div>
                  <div className="step-connector" />
                  <div className="step-item"><span className="step-number">2</span><div><strong>L’IA analyse votre profil</strong><p>Elle explore les formations du catalogue.</p></div></div>
                  <div className="step-connector" />
                  <div className="step-item"><span className="step-number">3</span><div><strong>Découvrez vos recommandations</strong><p>Les 3 formations les plus adaptées à vous.</p></div></div>
                </div>
              </section>

              <div className="trust-card"><span className="trust-icon"><Icon name="shield" size={18} /></span><div><strong>Une recommandation qui vous ressemble</strong><p>Vos objectifs guident chaque suggestion. Vous gardez le choix, à chaque étape.</p></div></div>
            </aside>
          </div>

          {result && <div id="results"><Results result={result} onReset={reset} /></div>}

          <footer className="page-footer"><span>© {new Date().getFullYear()} e-Training Reco</span><span>Votre prochaine étape commence ici.</span></footer>
        </div>
      </main>
    </div>
  );
}

export default App;
