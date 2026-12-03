import React, { useEffect, useState } from 'react';
import Header from './components/Header.jsx';
import Footer from './components/Footer.jsx';
import DashboardScreen from './components/DashboardScreen.jsx';
import LoginScreen from './components/LoginScreen.jsx';

export default function App() {
  const [user, setUser] = useState(null);
  const [checkingSession, setCheckingSession] = useState(true);
  const [fontScale, setFontScale] = useState(1.0);

  useEffect(() => {
    fetch('/api/auth/me', { credentials: 'include' })
      .then((response) => response.ok ? response.json() : null)
      .then((currentUser) => setUser(currentUser))
      .catch(() => setUser(null))
      .finally(() => setCheckingSession(false));
  }, []);

  const handleFontScaleChange = (delta) => {
    setFontScale((prev) => Math.min(1.35, Math.max(0.85, Number((prev + delta).toFixed(2)))));
  };

  const handleLogout = async () => {
    const csrfResponse = await fetch('/api/auth/csrf', { credentials: 'include' });
    const csrf = await csrfResponse.json();
    await fetch('/api/auth/logout', {
      method: 'POST',
      credentials: 'include',
      headers: { 'X-XSRF-TOKEN': csrf.token },
    });
    setUser(null);
  };

  if (checkingSession) {
    return <div className="min-h-screen flex items-center justify-center bg-[#f2fbf9] text-[#003531]">Checking your secure session…</div>;
  }

  return (
    <div className="min-h-screen flex flex-col justify-between bg-[#f2fbf9] font-['Plus_Jakarta_Sans',sans-serif] text-[#141d1c] antialiased" style={{ fontSize: `${fontScale * 100}%` }}>
      <Header
        currentScreen={user ? 'dashboard' : 'welcome'}
        onNavigate={() => {}}
        fontSizeScale={fontScale}
        onFontScaleChange={handleFontScaleChange}
      />
      <main className="w-full pt-24 bg-[#f2fbf9] max-w-[1180px] mx-auto px-6 flex-grow">
        {user ? (
          <div>
            <div className="flex justify-end mb-4">
              <button onClick={handleLogout} className="rounded-full px-5 py-2 bg-[#e6f0ee] text-[#003531] font-semibold">Sign out</button>
            </div>
            <DashboardScreen userName={user.phone} onNavigate={() => {}} />
          </div>
        ) : (
          <LoginScreen onAuthenticated={setUser} />
        )}
      </main>
      <Footer />
    </div>
  );
}
