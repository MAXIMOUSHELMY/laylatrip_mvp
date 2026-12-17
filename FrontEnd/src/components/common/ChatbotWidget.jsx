import React, { useEffect, useRef, useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import {
  createAskLaylaConversation,
  sendAskLaylaMessage,
} from '../../services/api';
import authService from '../../services/authService';

const SUPPORT_TOPICS = [
  { id: 'booking', labelEn: 'Booking Change', labelAr: 'تعديل الحجز', labelHi: 'बुकिंग बदलाव' },
  { id: 'refund', labelEn: 'Refund / Cancel', labelAr: 'استرداد / إلغاء', labelHi: 'रिफंड / रद्दीकरण' },
  { id: 'payment', labelEn: 'Payment Issue', labelAr: 'مشكلة دفع', labelHi: 'भुगतान समस्या' },
  { id: 'baggage', labelEn: 'Baggage & Visa', labelAr: 'الأمتعة والتأشيرة', labelHi: 'बैगेज और वीज़ा' },
];

/**
 * ChatbotWidget — Unified floating Assistant & Customer Support hub fixed at the bottom corner.
 * Houses two dedicated tabs: Layla AI Assistant and 24/7 Customer Support.
 */
export const ChatbotWidget = () => {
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

  // Customer Support tab state
  const [supportTopic, setSupportTopic] = useState('booking');
  const [bookingRef, setBookingRef] = useState('');
  const [supportInput, setSupportInput] = useState('');
  const [supportMessages, setSupportMessages] = useState([
    {
      id: 'sup-welcome',
      sender: 'agent',
      textEn: 'Welcome to LaylaTrip Customer Support! Choose a topic or send your booking reference and our team will assist you right away.',
      textAr: 'أهلاً بك في خدمة عملاء ليلى تريب! اختر نوع الطلب أو اكتب رقم الحجز وسيتواصل معك فريق الدعم فوراً.',
      textHi: 'LaylaTrip ग्राहक सहायता में आपका स्वागत है! कोई विषय चुनें या अपना बुकिंग नंबर भेजें, हमारी टीम तुरंत मदद करेगी।',
    },
  ]);

  const handleSendAI = async (e) => {
    if (e) e.preventDefault();
    const trimmed = input.trim();
    if (!trimmed || isSending) return;

    const userMsg = { id: Date.now(), sender: 'user', text: trimmed };
    setMessages((prev) => [...prev, userMsg]);
    setInput('');
    setIsSending(true);

    const reply = (textEn, textAr, textHi, offers = []) => {
      setMessages(prev => [...prev, { id: Date.now() + 1, sender: 'bot', textEn, textAr, textHi, offers }]);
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
      reply(turn.text, turn.text, turn.text, Array.isArray(turn.offers) ? turn.offers : []);
    } catch (error) {
      if ([401, 403, 404].includes(error?.status)) {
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

  const handleSendSupport = (e) => {
    if (e) e.preventDefault();
    const trimmed = supportInput.trim();
    if (!trimmed) return;

    const topicObj = SUPPORT_TOPICS.find((t) => t.id === supportTopic) || SUPPORT_TOPICS[0];
    const topicText = isHi ? topicObj.labelHi : isAr ? topicObj.labelAr : topicObj.labelEn;
    const refPart = bookingRef.trim() ? ` [${bookingRef.trim()}]` : '';
    const ticketId = `SUP-${Math.floor(100000 + Math.random() * 900000)}`;

    const userMsg = {
      id: Date.now(),
      sender: 'user',
      text: `${topicText}${refPart}: ${trimmed}`,
    };

    const agentReply = {
      id: Date.now() + 1,
      sender: 'agent',
      textEn: `Ticket ${ticketId} created under "${topicObj.labelEn}". A travel specialist will respond shortly (avg. wait under 5 mins). You can also review bookings in Manage Booking.`,
      textAr: `تم تسجيل طلبك برقم ${ticketId} (${topicObj.labelAr}). سيتواصل معك أحد ممثلي خدمة العملاء خلال دقائق. يمكنك أيضاً متابعة الحجز من صفحة إدارة الحجوزات.`,
      textHi: `आपका टिकट ${ticketId} ("${topicObj.labelHi}") दर्ज हो गया है। हमारे ग्राहक सहायता विशेषज्ञ शीघ्र उत्तर देंगे। आप Manage Booking में भी बुकिंग देख सकते हैं।`,
    };

    setSupportMessages((prev) => [...prev, userMsg, agentReply]);
    setSupportInput('');
  };

  return (
    <div className="fixed bottom-6 ltr:right-6 rtl:left-6 z-50 flex flex-col items-end">
      {/* Unified AI + Customer Support Window */}
      {isOpen && (
        <div className="mb-3 w-[340px] sm:w-[400px] bg-surface-container-lowest rounded-2xl shadow-2xl border border-outline-variant/40 overflow-hidden flex flex-col">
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
                    {activeTab === 'ai'
                      ? isHi ? 'तुरंत AI उत्तर • 24/7' : isAr ? 'رد ذكي فوري • 24/7' : 'Instant AI • 24/7'
                      : isHi ? 'सहायता टीम ऑनलाइन • 24/7' : isAr ? 'فريق الدعم متاح • 24/7' : 'Support Team Online • 24/7'}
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
                <span>{isHi ? 'AI सहायक' : isAr ? 'الذكاء الاصطناعي' : 'AI Assistant'}</span>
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
              <div ref={transcript} role="log" className="relative p-4 space-y-3 h-72 overflow-y-auto bg-surface">
                {messages.map((msg) => (
                  <div
                    key={msg.id}
                    className={`flex ${msg.sender === 'user' ? 'justify-end' : 'justify-start'}`}
                  >
                    <div
                      dir="auto"
                      className={`max-w-[85%] px-3.5 py-2.5 rounded-2xl text-xs sm:text-sm leading-relaxed ${
                        msg.sender === 'user'
                          ? 'bg-primary text-on-primary rounded-br-sm'
                          : 'bg-surface-container-lowest text-on-surface border border-outline-variant/30 rounded-bl-sm shadow-sm'
                      }`}
                    >
                      {msg.sender === 'user' ? msg.text : isHi ? (msg.textHi || msg.textEn) : isAr ? msg.textAr : msg.textEn}
                      {msg.offers?.map(offer => (
                        <div key={offer.id} className="mt-2 border-t border-outline-variant/30 pt-2">
                          <strong>{offer.itinerary?.name || (isAr ? 'رحلة طيران' : isHi ? 'उड़ान' : 'Flight')}</strong>
                          {Array.isArray(offer.itinerary) && offer.itinerary.map((segment, index) => (
                            <div dir="ltr" key={index}>{segment.origin} → {segment.destination} · {segment.airlineName}</div>
                          ))}
                          <div dir="ltr">{offer.id} · {offer.start} {offer.end && '– ' + offer.end}</div>
                          <bdi>{offer.amount} {offer.currency}</bdi>
                          {offer.stars != null && <span> · {offer.stars} ★</span>}
                        </div>
                      ))}
                    </div>
                  </div>
                ))}

              </div>
              <div className="px-3 py-2">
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
                  maxLength={2500}
                  value={input}
                  onChange={(e) => setInput(e.target.value)}
                  placeholder={isHi ? 'होटल या उड़ानों के बारे में पूछें...' : isAr ? 'اسأل ليلى عن الرحلات أو الفنادق...' : 'Ask Layla AI about flights, hotels...'}
                  className="flex-1 px-3 py-2 rounded-xl bg-surface-container-low text-xs sm:text-sm text-on-surface placeholder:text-outline focus:outline-none focus:ring-2 focus:ring-primary/30"
                />
                <button
                  type="submit"
                  disabled={isSending}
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
              <div className="p-3.5 space-y-3 h-72 overflow-y-auto bg-surface">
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
                        {isHi ? 'सीधा संपर्क' : isAr ? 'اتصل بنا 24/7' : 'Direct Contact'}
                      </p>
                      <p className="text-[10px] text-on-surface-variant truncate" dir="ltr">
                        +966 9200 12345
                      </p>
                    </div>
                  </button>
                </div>

                {/* Support Topic Selector & Booking Ref */}
                <div className="bg-white rounded-xl border border-outline-variant/30 p-2.5 space-y-2">
                  <div className="flex flex-wrap gap-1.5">
                    {SUPPORT_TOPICS.map((topic) => (
                      <button
                        key={topic.id}
                        type="button"
                        onClick={() => setSupportTopic(topic.id)}
                        className={`px-2.5 py-1 rounded-lg text-[10px] font-bold transition-colors ${
                          supportTopic === topic.id
                            ? 'bg-primary text-white'
                            : 'bg-surface-container-low text-on-surface-variant hover:bg-surface-container'
                        }`}
                      >
                        {isHi ? topic.labelHi : isAr ? topic.labelAr : topic.labelEn}
                      </button>
                    ))}
                  </div>
                  <input
                    type="text"
                    value={bookingRef}
                    onChange={(e) => setBookingRef(e.target.value)}
                    placeholder={isHi ? 'बुकिंग रेफरेंस (वैकल्पिक: LT-123456)' : isAr ? 'رقم الحجز (اختياري: LT-123456)' : 'Booking Ref (optional: LT-123456)'}
                    className="w-full px-2.5 py-1.5 rounded-lg bg-surface-container-low text-[11px] text-on-surface placeholder:text-outline focus:outline-none focus:ring-1 focus:ring-primary/40"
                  />
                </div>

                {/* Support Thread */}
                <div className="space-y-2.5">
                  {supportMessages.map((msg) => (
                    <div
                      key={msg.id}
                      className={`flex ${msg.sender === 'user' ? 'justify-end' : 'justify-start'}`}
                    >
                      <div
                        dir="auto"
                        className={`max-w-[85%] px-3.5 py-2.5 rounded-2xl text-xs leading-relaxed ${
                          msg.sender === 'user'
                            ? 'bg-primary text-on-primary rounded-br-sm'
                            : 'bg-white text-on-surface border border-outline-variant/30 rounded-bl-sm shadow-sm'
                        }`}
                      >
                        {msg.sender === 'user'
                          ? msg.text
                          : isHi
                          ? msg.textHi || msg.textEn
                          : isAr
                          ? msg.textAr
                          : msg.textEn}
                      </div>
                    </div>
                  ))}
                </div>
              </div>

              <form
                onSubmit={handleSendSupport}
                className="p-3 bg-surface-container-lowest border-t border-outline-variant/20 flex items-center gap-2"
              >
                <input
                  type="text"
                  value={supportInput}
                  onChange={(e) => setSupportInput(e.target.value)}
                  placeholder={isHi ? 'सहायता टीम को संदेश लिखें...' : isAr ? 'اكتب رسالتك لخدمة العملاء...' : 'Describe how support can help...'}
                  className="flex-1 px-3 py-2 rounded-xl bg-surface-container-low text-xs sm:text-sm text-on-surface placeholder:text-outline focus:outline-none focus:ring-2 focus:ring-primary/30"
                />
                <button
                  type="submit"
                  className="w-9 h-9 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white flex items-center justify-center transition-colors shrink-0"
                  aria-label="Send to support"
                >
                  <span className="material-symbols-outlined text-[18px] rtl-flip">send</span>
                </button>
              </form>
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
