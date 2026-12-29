import { useEffect, useRef, useState } from 'react';
import { ArrowUp, Bot, CircleAlert, LoaderCircle, MessageCircle, RotateCcw, Sparkles, UserRound } from 'lucide-react';
import { accountsApi, assistantApi, loansApi, notificationsApi } from '@/services/bank';
import type { AssistantChatContext, AssistantChatTurn } from '@/types';
import { useAuth } from '@/hooks/useAuth';

const suggestions = [
  'What is my available balance?',
  'How much did I spend in the last month?',
  'Can you explain how to request a card?',
  'What should I do before applying for a loan?',
];

export default function AssistantChat() {
  const { user } = useAuth();
  const [context, setContext] = useState<AssistantChatContext | null>(null);
  const [contextReady, setContextReady] = useState(false);
  const [messages, setMessages] = useState<AssistantChatTurn[]>([
    { role: 'assistant', content: `Hello${user?.firstName ? `, ${user.firstName}` : ''}. I’m your DigiBank assistant. Ask me about your accounts, recent activity, or how to use banking services.` },
  ]);
  const [draft, setDraft] = useState('');
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');
  const bottomRef = useRef<HTMLDivElement>(null);

  useEffect(() => {
    let active = true;
    const loadContext = async () => {
      const [accountResult, loanResult, notificationResult] = await Promise.allSettled([
        accountsApi.mine(), loansApi.applications(), notificationsApi.unreadCount(),
      ]);
      const accounts = accountResult.status === 'fulfilled' ? accountResult.value : [];
      const loans = loanResult.status === 'fulfilled' ? loanResult.value.content ?? [] : [];
      const unread = notificationResult.status === 'fulfilled' ? notificationResult.value.unreadCount ?? 0 : 0;
      const from = new Date(Date.now() - 30 * 24 * 60 * 60 * 1000).toISOString();
      const ledgerResults = await Promise.allSettled(accounts.map((account) => accountsApi.ledger(account.id, { from, size: 100 })));
      const entries = ledgerResults.flatMap((result) => result.status === 'fulfilled' ? result.value.content : []);
      if (active) setContext({
        availableBalance: accountResult.status === 'fulfilled' ? accounts.reduce((sum, account) => sum + Number(account.availableBalance), 0) : null,
        accountCount: accountResult.status === 'fulfilled' ? accounts.length : null,
        activeAccountCount: accountResult.status === 'fulfilled' ? accounts.filter((account) => account.status === 'ACTIVE').length : null,
        openLoanApplications: loanResult.status === 'fulfilled' ? loans.filter((loan) => ['PENDING', 'SUBMITTED', 'UNDER_REVIEW'].includes(loan.status)).length : null,
        unreadNotifications: notificationResult.status === 'fulfilled' ? unread : null,
        currency: accounts[0]?.currency ?? 'TND',
        last30DayDebits: accountResult.status === 'fulfilled' && ledgerResults.every((result) => result.status === 'fulfilled') ? entries.filter((entry) => entry.type === 'DEBIT').reduce((sum, entry) => sum + Number(entry.amount), 0) : null,
        last30DayCredits: accountResult.status === 'fulfilled' && ledgerResults.every((result) => result.status === 'fulfilled') ? entries.filter((entry) => entry.type === 'CREDIT').reduce((sum, entry) => sum + Number(entry.amount), 0) : null,
      });
      if (active) setContextReady(true);
    };
    void loadContext();
    return () => { active = false; };
  }, []);

  useEffect(() => { bottomRef.current?.scrollIntoView({ behavior: 'smooth', block: 'end' }); }, [messages, busy]);

  const send = async (raw = draft) => {
    const text = raw.trim();
    if (!text || busy) return;
    const prior = messages.slice(1).slice(-12);
    const next = [...messages, { role: 'user' as const, content: text }];
    setMessages(next);
    setDraft('');
    setError('');
    setBusy(true);
    try {
      const response = await assistantApi.chat({ message: text, history: prior, context });
      setMessages((current) => [...current, { role: 'assistant', content: response.message }]);
    } catch (requestError) {
      const message = requestError instanceof Error ? requestError.message : 'The assistant could not reply. Please try again.';
      setError(message);
    } finally { setBusy(false); }
  };

  const reset = () => {
    setError(''); setDraft('');
    setMessages([{ role: 'assistant', content: `Hello${user?.firstName ? `, ${user.firstName}` : ''}. I’m your DigiBank assistant. Ask me about your accounts, recent activity, or how to use banking services.` }]);
  };

  return <div className="mx-auto max-w-[920px]">
    <header className="mb-7 flex flex-wrap items-end justify-between gap-4 border-b border-[#e5e8df] pb-6">
      <div><p className="mb-2 text-[10px] font-semibold uppercase tracking-[.18em] text-[#64826a]">Here when you need us</p><h1 className="font-display text-3xl font-semibold tracking-[-.04em] text-[#17251d] sm:text-4xl">DigiBank assistant</h1><p className="mt-2 max-w-xl text-sm leading-6 text-[#68756b]">A helpful chat for your everyday banking questions.</p></div>
      <button type="button" onClick={reset} className="inline-flex items-center gap-2 rounded-full border border-[#d8e2d7] bg-white px-4 py-2.5 text-xs font-semibold text-[#3a5f42] hover:bg-[#f2f7f0]"><RotateCcw className="h-3.5 w-3.5" />New conversation</button>
    </header>

    <section className="overflow-hidden rounded-[26px] border border-[#dce7dc] bg-white shadow-[0_14px_40px_rgba(25,55,35,.06)]">
      <div className="flex items-center gap-3 border-b border-[#e8eee6] bg-[#f7faf5] px-5 py-4 sm:px-7"><span className="grid h-10 w-10 place-items-center rounded-2xl bg-[#e5f0e4] text-[#285c3c]"><Sparkles className="h-5 w-5" /></span><div className="min-w-0 flex-1"><p className="text-sm font-semibold text-[#24382a]">DigiBank assistant</p><p className="mt-0.5 text-[11px] text-[#7a887c]">{contextReady ? 'Ready to help · your banking summary is connected' : 'Connecting your banking summary…'}</p></div><span className="h-2 w-2 rounded-full bg-emerald-500" aria-label="Assistant available" /></div>

      <div className="flex min-h-[390px] max-h-[min(58vh,650px)] flex-col gap-4 overflow-y-auto px-4 py-5 sm:px-7 sm:py-7" aria-live="polite">
        {messages.map((message, index) => <div key={`${index}-${message.role}`} className={`flex items-start gap-3 ${message.role === 'user' ? 'flex-row-reverse' : ''}`}>
          <span className={`mt-0.5 grid h-8 w-8 shrink-0 place-items-center rounded-full ${message.role === 'assistant' ? 'bg-[#eaf2e8] text-[#39704b]' : 'bg-[#edf0ff] text-[#5052ad]'}`}>{message.role === 'assistant' ? <Bot className="h-4 w-4" /> : <UserRound className="h-4 w-4" />}</span>
          <p className={`max-w-[82%] whitespace-pre-wrap rounded-2xl px-4 py-3 text-sm leading-6 ${message.role === 'assistant' ? 'rounded-tl-md bg-[#f5f8f3] text-[#35463a]' : 'rounded-tr-md bg-[#285c3c] text-white'}`}>{message.content}</p>
        </div>)}
        {busy && <div className="flex items-center gap-3"><span className="grid h-8 w-8 place-items-center rounded-full bg-[#eaf2e8] text-[#39704b]"><Bot className="h-4 w-4" /></span><div className="flex items-center gap-2 rounded-2xl rounded-tl-md bg-[#f5f8f3] px-4 py-3 text-xs text-[#667669]"><LoaderCircle className="h-3.5 w-3.5 animate-spin" />Thinking through that…</div></div>}
        <div ref={bottomRef} />
      </div>

      {error && <div role="alert" className="mx-4 mb-3 flex items-start gap-2 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-xs leading-5 text-rose-800 sm:mx-7"><CircleAlert className="mt-0.5 h-4 w-4 shrink-0" />{error}</div>}

      {messages.length === 1 && <div className="border-t border-[#edf0ea] px-4 py-4 sm:px-7"><p className="mb-3 flex items-center gap-2 text-[11px] font-semibold uppercase tracking-[.12em] text-[#788579]"><MessageCircle className="h-3.5 w-3.5" />Try asking</p><div className="flex flex-wrap gap-2">{suggestions.map((question) => <button key={question} type="button" disabled={busy} onClick={() => void send(question)} className="rounded-full border border-[#dce7dc] bg-white px-3.5 py-2 text-xs text-[#45634a] transition hover:border-[#a8c2aa] hover:bg-[#f2f7f0] disabled:opacity-50">{question}</button>)}</div></div>}

      <form onSubmit={(event) => { event.preventDefault(); void send(); }} className="border-t border-[#e8eee6] bg-[#fffefa] p-3 sm:p-5"><label htmlFor="assistant-message" className="sr-only">Your message</label><div className="flex items-end gap-2 rounded-2xl border border-[#dce7dc] bg-white p-2 shadow-sm focus-within:border-[#9db89e] focus-within:ring-2 focus-within:ring-[#eaf2e8]"><textarea id="assistant-message" value={draft} onChange={(event) => setDraft(event.target.value)} onKeyDown={(event) => { if (event.key === 'Enter' && !event.shiftKey) { event.preventDefault(); void send(); } }} rows={1} maxLength={2000} placeholder="Ask a question about your banking…" className="max-h-32 min-h-10 flex-1 resize-y bg-transparent px-3 py-2 text-sm text-[#27382c] outline-none placeholder:text-[#9aa69a]" /><button type="submit" disabled={busy || !draft.trim()} aria-label="Send message" className="grid h-10 w-10 shrink-0 place-items-center rounded-xl bg-[#285c3c] text-white transition hover:bg-[#1d3b2a] disabled:cursor-not-allowed disabled:opacity-40"><ArrowUp className="h-4 w-4" /></button></div><p className="mt-2 px-1 text-[10px] text-[#8a958a]">For your security, the assistant can explain and summarize but cannot make banking changes.</p></form>
    </section>
  </div>;
}
