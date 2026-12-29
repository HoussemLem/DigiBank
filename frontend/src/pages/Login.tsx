import { useEffect, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useAuth } from '@/hooks/useAuth';
import { Button, Input } from '@/components/ui';
import { ArrowUpRight, Eye, EyeOff, Fingerprint, Landmark, LockKeyhole, ShieldCheck } from 'lucide-react';

export default function Login() {
  const [username, setUsername] = useState('');
  const [password, setPassword] = useState('');
  const [showPassword, setShowPassword] = useState(false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState('');
  const navigate = useNavigate();
  const { login, isAuthenticated } = useAuth();

  useEffect(() => { if (isAuthenticated) navigate('/home', { replace: true }); }, [isAuthenticated, navigate]);

  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault();
    setLoading(true);
    setError('');
    try {
      await login(username.trim(), password);
      navigate('/home', { replace: true });
    } catch (err) {
      const message = err instanceof Error ? err.message : 'Sign-in could not be completed.';
      setError(message);
    } finally {
      setLoading(false);
    }
  };

  return <div className="min-h-screen bg-[#f6f5ef] text-[#18271e]">
    <header className="border-b border-[#e4e7df] bg-[#fffefa]"><div className="mx-auto flex h-[82px] max-w-[1320px] items-center justify-between px-5 sm:px-8"><div className="flex items-center gap-3"><span className="grid h-10 w-10 place-items-center rounded-full bg-[#285c3c] font-display text-xs font-bold text-white">DB</span><span><span className="block font-display text-lg font-bold tracking-tight">DigiBank</span><span className="block text-[9px] font-semibold uppercase tracking-[.17em] text-[#788579]">Private banking</span></span></div><nav className="hidden items-center gap-8 text-xs font-medium text-[#59675d] sm:flex"><span className="text-[#285c3c]">For individuals</span><span>Everyday banking</span><span>About DigiBank</span></nav><span className="flex items-center gap-2 text-[11px] font-medium text-[#647367]"><ShieldCheck className="h-4 w-4 text-[#4b8055]" />Secure access</span></div></header>

    <main className="mx-auto grid min-h-[calc(100vh-150px)] max-w-[1320px] items-center gap-10 px-5 py-10 sm:px-8 lg:grid-cols-[1.1fr_.9fr] lg:gap-16 lg:py-14">
      <section className="relative min-h-[480px] overflow-hidden rounded-[30px] bg-[#e8efe3] p-7 sm:p-10 lg:p-12"><div aria-hidden="true" className="site-ambient absolute -bottom-[230px] -right-[160px] h-[580px] rounded-full border border-[#8ca98e]/30" /><div aria-hidden="true" className="site-ambient absolute -bottom-[145px] -right-[75px] h-[410px] rounded-full border border-[#8ca98e]/30" /><div aria-hidden="true" className="absolute -bottom-[70px] right-2 h-[250px] w-[250px] rounded-full bg-[#d4e2d1]" />
        <div className="relative flex h-full min-h-[390px] flex-col justify-between"><div><p className="flex items-center gap-2 text-[10px] font-semibold uppercase tracking-[.19em] text-[#5d775f]"><Landmark className="h-4 w-4" />Banking made personal</p><h1 className="mt-6 max-w-[600px] font-display text-[40px] font-semibold leading-[1.08] tracking-[-.05em] text-[#1c3525] sm:text-[54px]">A little more clarity for all your plans.</h1><p className="mt-5 max-w-[460px] text-sm leading-7 text-[#5e6f60]">Take care of everyday banking, keep an eye on what matters, and move at your own pace.</p></div>
          <div className="relative mt-10 max-w-[430px] rounded-[22px] border border-white/70 bg-white/75 p-5 shadow-[0_18px_45px_-35px_rgba(28,53,37,.35)] backdrop-blur-sm sm:p-6"><div className="flex items-start justify-between"><div><p className="text-[9px] font-semibold uppercase tracking-[.17em] text-[#758575]">A more considered way to bank</p><p className="mt-3 font-display text-xl font-semibold tracking-tight text-[#26432e]">Everything in its place.</p></div><span className="grid h-10 w-10 place-items-center rounded-full bg-[#e8efe3] text-[#47764f]"><Fingerprint className="h-5 w-5" /></span></div><div className="mt-5 flex items-center gap-3 border-t border-[#e7ebe3] pt-4"><span className="h-1.5 w-1.5 rounded-full bg-[#5b9966]" /><span className="text-[11px] text-[#68796b]">Your personal finances, together in one secure space.</span></div></div>
        </div>
      </section>

      <section className="mx-auto w-full max-w-[450px] py-3 lg:py-10"><div className="mb-8"><p className="text-[10px] font-semibold uppercase tracking-[.18em] text-[#5d775f]">Welcome back</p><h2 className="mt-3 font-display text-[34px] font-semibold tracking-[-.045em] text-[#18271e]">Sign in to DigiBank</h2><p className="mt-2 text-sm leading-6 text-[#6d796e]">Use the credentials linked to your banking profile.</p></div>
        <form onSubmit={handleSubmit} className="space-y-5">
          <Input label="Identifiant" value={username} onChange={(event) => setUsername(event.target.value)} placeholder="Enter your identifier or email" autoComplete="username" required />
          <div className="relative"><Input label="Password" type={showPassword ? 'text' : 'password'} value={password} onChange={(event) => setPassword(event.target.value)} placeholder="Enter your password" autoComplete="current-password" required /><button type="button" onClick={() => setShowPassword((visible) => !visible)} aria-label={showPassword ? 'Hide password' : 'Show password'} className="absolute right-3 top-[34px] rounded-lg p-1.5 text-slate-400 hover:bg-slate-50 hover:text-slate-700">{showPassword ? <EyeOff className="h-4 w-4" /> : <Eye className="h-4 w-4" />}</button></div>
          {error && <div role="alert" className="rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-3 text-xs leading-5 text-rose-700">{error}</div>}
          <Button type="submit" isLoading={loading} className="mt-1 h-12 w-full justify-between rounded-full bg-[#285c3c] px-5 text-sm font-semibold text-white shadow-none hover:bg-[#1d3b2a]">Sign in securely <ArrowUpRight className="h-4 w-4" /></Button>
        </form>
        <div className="mt-6 flex items-start gap-3 border-t border-[#e4e7df] pt-5"><LockKeyhole className="mt-0.5 h-4 w-4 shrink-0 text-[#5e765f]" /><p className="text-[11px] leading-5 text-[#69766a]">Your access is protected and tailored to your DigiBank profile. Need help? Contact your bank.</p></div>
      </section>
    </main>
    <footer className="border-t border-[#e4e7df] bg-[#fffefa]"><div className="mx-auto flex max-w-[1320px] items-center justify-between px-5 py-4 text-[10px] text-[#839084] sm:px-8"><span>© 2026 DigiBank</span><span className="flex items-center gap-1.5"><LockKeyhole className="h-3 w-3" />Your session is protected</span></div></footer>
  </div>;
}
