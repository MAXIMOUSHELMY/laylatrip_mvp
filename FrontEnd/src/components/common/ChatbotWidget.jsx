import React, { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import {
  listLaylaChats, readLaylaChat, createAskLaylaConversation,
  sendAskLaylaMessage,
} from '../../services/api';
import authService from '../../services/authService';

import LaylaResults from './LaylaResults';
import AuthContext from '../../context/AuthContext';

export const ChatbotWidget = () => {
  const auth = React.useContext(AuthContext);
  const [session, setSession] = useState(0);
  useEffect(() => {
    const reset = e => { if (!e.key || e.key === 'authToken') setSession(n => n + 1); };
    window.addEventListener('storage', reset);
    return () => window.removeEventListener('storage', reset);
  }, []);
  return <LaylaPanel key={session + ':' + (auth?.token || 'guest')} />;
};

function LaylaPanel() {
  const { i18n } = useTranslation();
  const navigate = useNavigate();
  const lang = (i18n.language || 'en').split('-')[0].toLowerCase();
  const isAr = lang === 'ar';
  const isHi = lang === 'hi';

  const [isOpen, setIsOpen] = useState(false);
  const [activeTab, setActiveTab] = useState('ai'); // 'ai' | 'support'

  // AI tab state
  const [input, setInput] = useState('');
  const [messages, setMessages] = useState([
    {
      id: 1,
      sender: 'bot',
      textEn: 'Hi! I am Layla AI, your travel concierge. Looking for flights, hotels, or itinerary advice?',
      textAr: 'أهلاً بك! أنا ليلى AI، مساعدك الذكي للسفر. هل تبحث عن رحلات طيران، فنادق، أم تخطيط رحلة؟',
      textHi: 'नमस्ते! मैं Layla AI हूँ, आपकी यात्रा सहायक। क्या आप उड़ानें, होटल या यात्रा सुझाव खोज रहे हैं?',
    },
  ]);
  const [conversationId, setConversationId] = useState(null);
  const [isSending, setIsSending] = useState(false);

  const transcript = useRef(null);
  useEffect(() => {
    const panel = transcript.current;
    if (panel) panel.scrollTop = messages.length > 1 ? panel.lastElementChild.offsetTop - panel.offsetTop : 0;
  }, [messages, isOpen, activeTab]);

  const t = (en, ar, hi) => isAr ? ar : isHi ? hi : en;
  const browse = path => { setIsOpen(false); navigate(path); };
  const [recent, setRecent] = useState(null);
  const [notice, setNotice] = useState('');
  const [loading, setLoading] = useState(false);
  const [retry, setRetry] = useState('');
  const busy = isSending || loading;
  const welcome = messages[0];
  const switchChat = (id, rows = []) => {
    setMessages([welcome, ...rows.slice().reverse().map(m => ({
      id: 'history-' + m.id, sender: m.role === 'user' ? 'user' : 'bot',
      text: m.text, textEn: m.text, textAr: m.text, textHi: m.text,
    }))]);
    setConversationId(id);
    setInput('');
    setRetry('');
    setRecent(null);
    setNotice('');
  };
  const history = async id => {
    if (busy) return;
    setLoading(true);
    setNotice('');
    try {
      if (id) switchChat(id, await readLaylaChat(id));
      else setRecent(await listLaylaChats());
    } catch {
      setNotice(t('Could not load chats.', 'تعذر تحميل المحادثات.', 'चैट लोड नहीं हुई।'));
    } finally { setLoading(false); }
  };
  const handleSendAI = async (e) => {
    if (e) e.preventDefault();
    const trimmed = input.trim();
    if (!trimmed || busy) return;

    setRetry('');
    setRecent(null);
    setNotice('');
    const userMsg = { id: Date.now(), sender: 'user', text: trimmed };
    setMessages((prev) => [...prev, userMsg]);
    setInput('');
    setIsSending(true);

    const reply = (textEn, textAr, textHi, offers = [], comparisons = []) => {
      setMessages(prev => [...prev, { id: Date.now() + 1, sender: 'bot', textEn, textAr, textHi, offers, comparisons }]);
    };
    try {
      if (!authService.getToken()) {
        setConversationId(null);
        reply('Sign in to ask Layla.', 'سجّل دخولك الأول عشان تسأل ليلى.', 'लैला से पूछने के लिए साइन इन करें।');
        return;
      }
      const id = conversationId || (await createAskLaylaConversation())?.id;
      if (!id) throw new Error('Conversation unavailable');
      setConversationId(id);
      const turn = await sendAskLaylaMessage(id, trimmed);
      if (!turn?.text) throw new Error('Empty answer');
      reply(turn.text, turn.text, turn.text, Array.isArray(turn.offers) ? turn.offers : [], Array.isArray(turn.comparisons) ? turn.comparisons : []);
    } catch (error) {
      setRetry(trimmed);
      if (error?.status === 503) {
        reply('Travel assistant unavailable. Try later.', 'خدمة ليلى مش متاحة حاليًا. جرّب بعدين.', 'सेवा अभी उपलब्ध नहीं है।');
      } else if ([401, 403, 404].includes(error?.status)) {
        setConversationId(null);
        reply('Check your sign-in and account verification.', 'راجع تسجيل الدخول وتأكيد حسابك.', 'अपना लॉगिन और खाता सत्यापन जाँचें।');
      } else if (error?.status === 429) {
        reply('Usage limit reached. Try later.', 'وصلنا لحد الاستخدام، جرّب بعدين.', 'उपयोग सीमा पूरी हुई। बाद में कोशिश करें।');
      } else if (error?.status === 409) {
        reply('A reply is in progress.', 'لسه بجهّز الرد السابق.', 'पिछला जवाब तैयार हो रहा है।');
      } else {
        reply('Layla could not respond. Please retry.', 'تعذر الحصول على رد من ليلى. جرّب تاني.', 'लैला जवाब नहीं दे सकी। फिर कोशिश करें।');
      }
    } finally {
      setIsSending(false);
    }
  };

  return (
    <div className="fixed bottom-6 ltr:right-6 rtl:left-6 z-50 flex flex-col items-end">
      {/* Unified AI + Customer Support Window */}
      {isOpen && (
        <div className="mb-3 w-[min(410px,calc(100vw-3rem))] max-h-[calc(100dvh-7rem)] bg-surface-container-lowest rounded-2xl shadow-2xl border border-outline-variant/40 overflow-y-auto flex flex-col">
          {/* Header */}
          <div className="bg-primary text-on-primary px-4 pt-3.5 pb-3">
            <div className="flex items-center justify-between mb-3">
              <div className="flex items-center gap-2.5">
                <div className="w-9 h-9 rounded-full bg-white/15 flex items-center justify-center">
                  <span className="material-symbols-outlined text-[20px]">
                    {activeTab === 'ai' ? 'smart_toy' : 'support_agent'}
                  </span>
                </div>
                <div>
                  <h4 className="font-manrope text-sm font-bold leading-tight">
                    {activeTab === 'ai'
                      ? isHi ? 'Layla AI सहायक' : isAr ? 'مساعد ليلى الذكي' : 'Layla AI Assistant'
                      : isHi ? 'LaylaTrip ग्राहक सहायता' : isAr ? 'خدمة عملاء ليلى تريب' : 'LaylaTrip Support'}
                  </h4>
                  <span className="text-[11px] text-tertiary-fixed flex items-center gap-1">
                    <span className="w-1.5 h-1.5 rounded-full bg-tertiary-fixed inline-block" />
                    {t('Travel search', 'بحث السفر', 'यात्रा खोज')}
                  </span>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setIsOpen(false)}
                className="p-1 rounded-lg hover:bg-white/15 transition-colors"
                aria-label="Close assistant"
              >
                <span className="material-symbols-outlined text-[20px]">close</span>
              </button>
            </div>

            {/* Mode Switcher Tabs: AI vs Customer Support */}
            <div className="grid grid-cols-2 gap-1.5 bg-black/20 p-1 rounded-xl">
              <button
                type="button"
                onClick={() => setActiveTab('ai')}
                className={`flex items-center justify-center gap-1.5 py-1.5 px-2 rounded-lg text-xs font-bold transition-all ${
                  activeTab === 'ai'
                    ? 'bg-white text-primary shadow-sm'
                    : 'text-white/85 hover:text-white hover:bg-white/10'
                }`}
              >
                <span className="material-symbols-outlined text-base">smart_toy</span>
                <span>{isHi ? 'AI सहायक' : isAr ? 'اسأل ليلى' : 'AI Assistant'}</span>
              </button>
              <button
                type="button"
                onClick={() => setActiveTab('support')}
                className={`flex items-center justify-center gap-1.5 py-1.5 px-2 rounded-lg text-xs font-bold transition-all ${
                  activeTab === 'support'
                    ? 'bg-white text-primary shadow-sm'
                    : 'text-white/85 hover:text-white hover:bg-white/10'
                }`}
              >
                <span className="material-symbols-outlined text-base">support_agent</span>
                <span>{isHi ? 'ग्राहक सहायता' : isAr ? 'خدمة العملاء' : 'Customer Support'}</span>
              </button>
            </div>
          </div>

          {/* ================= TAB 1: AI ASSISTANT ================= */}
          {activeTab === 'ai' ? (
            <>
              <div className="px-4 py-2 flex flex-wrap gap-3 text-xs text-primary font-semibold">
                <button disabled={busy} onClick={() => switchChat(null)}>+ {t('New chat','محادثة جديدة','नई चैट')}</button>
                {authService.getToken() ?
                  <button disabled={busy} onClick={() => recent ? setRecent(null) : history()}>
                    {t('History','السجل','इतिहास')}
                  </button> :
                  <button onClick={() => browse('/signin')}>{t('Sign in','تسجيل الدخول','साइन इन')}</button>}
              </div>
              {recent && <div className="px-4 pb-2 max-h-24 overflow-auto shrink-0 text-xs">
                {recent.length === 0 && t('No chats yet','مفيش محادثات لسه','कोई चैट नहीं')}
                {recent.map(id => <button key={id} className="p-2 m-1 rounded-lg bg-primary/10" disabled={busy}
                  onClick={() => history(id)}>{t('Chat','محادثة','चैट')} #{id}</button>)}
              </div>}
              {notice && <p role="alert" className="px-4 text-xs">{notice}</p>}
              <div ref={transcript} role="log" className="relative p-4 space-y-3 min-h-32 h-72 overflow-y-auto bg-surface">
                {messages.map((msg) => (
                  <div
                    key={msg.id}
                    className={`flex ${msg.sender === 'user' ? 'justify-end' : 'justify-start'}`}
                  >
                    <div
                      dir="auto"
                      className={`whitespace-pre-wrap break-words min-w-0 max-w-[94%] px-3.5 py-2.5 rounded-2xl text-xs sm:text-sm leading-relaxed ${
                        msg.sender === 'user'
                          ? 'bg-primary text-on-primary rounded-br-sm'
                          : 'bg-surface-container-lowest text-on-surface border border-outline-variant/30 rounded-bl-sm shadow-sm'
                      }`}
                    >
                      {msg.sender === 'user' ? msg.text : isHi ? (msg.textHi || msg.textEn) : isAr ? msg.textAr : msg.textEn}
                      <LaylaResults offers={msg.offers} comparisons={msg.comparisons} t={t} browse={browse} />
                    </div>
                  </div>
                ))}

              </div>
              {busy && <p role="status" className="px-4 pt-2 text-xs text-primary animate-pulse">
                {loading ? t('Loading…','جاري التحميل…','लोड हो रहा है…') : t('Layla is working…','ليلى بتجهّز الرد…','लैला उत्तर बना रही है…')}
              </p>}
              <div className="px-3 py-2">
                {retry && <button className="text-primary text-xs underline mb-2" onClick={() => { setInput(retry); setRetry(''); }}>
                  {t('Edit previous request','عدّل طلبك السابق','अनुरोध बदलें')}
                </button>}
                {messages.length === 1 && <div className="flex gap-2 mb-2 flex-wrap">
                  {[t('Find a hotel in ', 'عايز فندق في ', 'होटल खोजें '),
                    t('Find a flight from ', 'عايز طيران من ', 'उड़ान खोजें '),
                    t('Compare flights and hotels for ', 'قارن الطيران والفنادق لرحلة إلى ', 'उड़ान और होटल की तुलना करें ')].map(prompt =>
                    <button key={prompt} className="text-xs border rounded-xl p-1.5 text-primary" onClick={() => setInput(prompt)}>{prompt}…</button>)}
                </div>}
                <p className="text-xs text-on-surface-variant">
                  {isAr ? 'للبحث بس. متكتبش أسماء أو بيانات شخصية أو بيانات دفع.' : isHi ? 'निजी जानकारी या भुगतान विवरण न भेजें।' : 'Search only. Do not share names, personal or payment details.'}
                </p>
                {/* Quick Navigation & Escalation Chips */}
                <div className="flex flex-wrap gap-1.5 pt-1">
                  <button
                    type="button"
                    onClick={() => {
                      navigate('/hotels');
                      setIsOpen(false);
                    }}
                    className="px-3 py-1 rounded-full bg-primary/10 hover:bg-primary/20 text-primary text-[11px] font-semibold transition-colors"
                  >
                    {isHi ? 'होटल देखें' : isAr ? 'تصفح الفنادق' : 'Browse Hotels'}
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      navigate('/flights');
                      setIsOpen(false);
                    }}
                    className="px-3 py-1 rounded-full bg-primary/10 hover:bg-primary/20 text-primary text-[11px] font-semibold transition-colors"
                  >
                    {isHi ? 'उड़ान डील्स' : isAr ? 'عروض الطيران' : 'Flight Deals'}
                  </button>
                  <button
                    type="button"
                    onClick={() => setActiveTab('support')}
                    className="px-3 py-1 rounded-full bg-emerald-50 hover:bg-emerald-100 text-emerald-700 text-[11px] font-semibold transition-colors"
                  >
                    {isHi ? 'सहायता टीम से बात करें' : isAr ? 'تواصل مع خدمة العملاء' : 'Talk to Support'}
                  </button>
                </div>
              </div>

              <form
                onSubmit={handleSendAI}
                className="p-3 bg-surface-container-lowest border-t border-outline-variant/20 flex items-center gap-2"
              >
                <input
                  type="text"
                  dir="auto"
                  aria-label={t('Message','رسالتك','संदेश')}
                  maxLength={2500}
                  value={input}
                  onChange={(e) => setInput(e.target.value)}
                  placeholder={isHi ? 'होटल या उड़ानों के बारे में पूछें...' : isAr ? 'اسأل ليلى عن الرحلات أو الفنادق...' : 'Ask Layla AI about flights, hotels...'}
                  className="min-w-0 flex-1 px-3 py-2 rounded-xl bg-surface-container-low text-xs sm:text-sm text-on-surface placeholder:text-outline focus:outline-none focus:ring-2 focus:ring-primary/30"
                />
                <button
                  type="submit"
                  disabled={busy || !input.trim()}
                  className="w-9 h-9 rounded-xl bg-primary hover:bg-primary-container text-on-primary flex items-center justify-center transition-colors shrink-0 disabled:opacity-60"
                  aria-label="Send"
                >
                  <span className="material-symbols-outlined text-[18px] rtl-flip">{isSending ? 'hourglass_top' : 'send'}</span>
                </button>
              </form>
            </>
          ) : (
            /* ================= TAB 2: CUSTOMER SUPPORT ================= */
            <>
              <div className="p-3.5 space-y-3 min-h-32 h-72 overflow-y-auto bg-surface">
                {/* Quick Support Actions */}
                <div className="grid grid-cols-2 gap-2">
                  <button
                    type="button"
                    onClick={() => {
                      navigate('/manage-booking');
                      setIsOpen(false);
                    }}
                    className="flex items-center gap-2 p-2.5 rounded-xl bg-white border border-outline-variant/30 hover:border-primary/40 text-start transition-colors"
                  >
                    <span className="material-symbols-outlined text-primary text-lg">confirmation_number</span>
                    <div className="min-w-0">
                      <p className="text-[11px] font-bold text-on-surface truncate">
                        {isHi ? 'बुकिंग प्रबंधित करें' : isAr ? 'إدارة حجوزاتي' : 'Manage Booking'}
                      </p>
                      <p className="text-[10px] text-on-surface-variant truncate">
                        {isHi ? 'बदलें या रद्द करें' : isAr ? 'تعديل أو إلغاء' : 'Modify or cancel'}
                      </p>
                    </div>
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      navigate('/contact');
                      setIsOpen(false);
                    }}
                    className="flex items-center gap-2 p-2.5 rounded-xl bg-white border border-outline-variant/30 hover:border-primary/40 text-start transition-colors"
                  >
                    <span className="material-symbols-outlined text-emerald-600 text-lg">call</span>
                    <div className="min-w-0">
                      <p className="text-[11px] font-bold text-on-surface truncate">
                        {isHi ? 'सीधा संपर्क' : isAr ? 'اتصل بنا' : 'Direct Contact'}
                      </p>
                    </div>
                  </button>
                </div>
                <p className="text-xs text-on-surface-variant">{t('Use the contact page to reach support. No ticket is created here.', 'للتواصل مع الدعم افتح صفحة اتصل بنا. الشات هنا مش بيفتح تذكرة.', 'सहायता के लिए संपर्क पेज खोलें। यहाँ टिकट नहीं बनता।')}</p>
              </div>
            </>
          )}
        </div>
      )}

      {/* Floating Circular Trigger Button (stays fixed on scroll) */}
      <button
        type="button"
        onClick={() => setIsOpen((prev) => !prev)}
        aria-label={isHi ? 'AI और ग्राहक सहायता खोलें' : isAr ? 'افتح المساعد الذكي وخدمة العملاء' : 'Open AI & Customer Support'}
        className="relative w-14 h-14 rounded-full bg-primary hover:bg-primary-container text-on-primary shadow-[0_10px_25px_rgba(0,90,182,0.38)] hover:scale-105 active:scale-95 transition-all flex items-center justify-center cursor-pointer"
      >
        <span className="material-symbols-outlined text-[26px]">
          {isOpen ? 'close' : 'support_agent'}
        </span>
        {!isOpen && (
          <span className="absolute -top-0.5 ltr:-right-0.5 rtl:-left-0.5 w-3.5 h-3.5 rounded-full bg-tertiary-fixed border-2 border-white" />
        )}
      </button>
    </div>
  );
};

export default ChatbotWidget;
