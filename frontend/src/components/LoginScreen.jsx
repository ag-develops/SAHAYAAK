import React, { useState } from 'react';

const API = '/api/auth';

function csrfToken() {
  return document.cookie.split('; ').find((part) => part.startsWith('XSRF-TOKEN='))?.split('=').slice(1).join('=') || '';
}

export default function LoginScreen({ onAuthenticated }) {
  const [phone, setPhone] = useState('+91');
  const [otp, setOtp] = useState('');
  const [step, setStep] = useState('phone');
  const [message, setMessage] = useState('');
  const [busy, setBusy] = useState(false);

  async function sendOtp(event) {
    event.preventDefault();
    setBusy(true); setMessage('');
    try {
      await fetch('/api/auth/csrf', { credentials: 'include' }).catch(() => {});
      const response = await fetch(`${API}/otp/request`, {
        method: 'POST', credentials: 'include',
        headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': decodeURIComponent(csrfToken()) },
        body: JSON.stringify({ phone })
      });
      const data = await response.json();
      if (!response.ok) throw new Error(data.error || 'Could not request OTP.');
      setStep('otp');
      setMessage('OTP requested. Check your registered phone.');
    } catch (error) { setMessage(error.message); }
    finally { setBusy(false); }
  }

  async function verifyOtp(event) {
    event.preventDefault();
    setBusy(true); setMessage('');
    try {
      const response = await fetch(`${API}/otp/verify`, {
        method: 'POST', credentials: 'include',
        headers: { 'Content-Type': 'application/json', 'X-XSRF-TOKEN': decodeURIComponent(csrfToken()) },
        body: JSON.stringify({ phone, otp })
      });
      const data = await response.json();
      if (!response.ok) throw new Error(data.error || 'OTP verification failed.');
      onAuthenticated(data);
    } catch (error) { setMessage(error.message); }
    finally { setBusy(false); }
  }

  return (
    <div className="min-h-[70vh] flex items-center justify-center py-10">
      <form onSubmit={step === 'phone' ? sendOtp : verifyOtp} className="w-full max-w-lg bg-white rounded-3xl p-8 shadow-xl border border-[#dbe5e2]">
        <p className="text-xs font-bold tracking-widest text-[#0e4d48] mb-2">SAHAAYAK SECURE SIGN IN</p>
        <h1 className="text-3xl font-bold text-[#141d1c] mb-3">{step === 'phone' ? 'Welcome back' : 'Verify your phone'}</h1>
        <p className="text-[#404947] mb-6">{step === 'phone' ? 'Enter your mobile number. We will send you a one-time code.' : `Enter the six-digit code sent to ${phone}.`}</p>
        {step === 'phone' ? (
          <label className="block font-semibold">Mobile number (with country code)
            <input required type="tel" value={phone} onChange={e => setPhone(e.target.value)} placeholder="+919876543210" pattern="\+[1-9][0-9]{7,14}" className="mt-2 w-full h-14 rounded-xl border-2 border-[#0e4d48] px-4 text-lg" />
          </label>
        ) : (
          <label className="block font-semibold">One-time password
            <input required autoComplete="one-time-code" inputMode="numeric" maxLength={6} value={otp} onChange={e => setOtp(e.target.value.replace(/\D/g, '').slice(0, 6))} placeholder="6-digit code" className="mt-2 w-full h-14 rounded-xl border-2 border-[#0e4d48] px-4 text-2xl tracking-[0.4em]" />
          </label>
        )}
        {message && <p role="status" className="mt-4 text-sm text-[#753400]">{message}</p>}
        <button disabled={busy} className="mt-6 w-full h-14 rounded-xl bg-[#0e4d48] text-white font-bold disabled:opacity-50">{busy ? 'Please wait…' : step === 'phone' ? 'Send OTP' : 'Verify and continue'}</button>
        {step === 'otp' && <button type="button" onClick={() => { setStep('phone'); setOtp(''); setMessage(''); }} className="mt-4 w-full text-[#0e4d48] font-semibold">Change mobile number</button>}
      </form>
    </div>
  );
}
