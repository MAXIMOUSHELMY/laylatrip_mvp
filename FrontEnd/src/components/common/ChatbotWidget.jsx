import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { useTranslation } from 'react-i18next';
import {
  createAskLaylaConversation,
  sendAskLaylaMessage,
} from '../../services/api';
import authService from '../../services/authService';

/**
 * ChatbotWidget — Floating AI travel concierge button fixed at the bottom corner
 * so it stays visible from the top of the page and follows the user on scroll.
 */
export const ChatbotWidget = () => {
  const { i18n } = useTranslation();
  const navigate = useNavigate();
  const lang = (i18n.language || 'en').split('-')[0].toLowerCase();
  const isAr = lang === 'ar';
  const isHi = lang === 'hi';

  const [isOpen, setIsOpen] = useState(false);
  const [input, setInput] = useState('');
  const [messages, setMessages] = useState([
    {
      id: 1,
      sender: 'bot',
      textEn: 'Hi! I am Layla AI, your travel concierge. Looking for flights, luxury hotels, or GCC deals?',
      textAr: 'أهلاً بك! أنا ليلى AI، مساعدك الذكي للسفر. هل تبحث عن رحلات طيران، فنادق فاخرة، أم عروض الخليج؟',
      textHi: 'नमस्ते! मैं Layla AI हूँ, आपकी यात्रा सहायक। क्या आप उड़ानें, लक्ज़री होटल या GCC डील्स खोज रही/रहे हैं?',
    },
  ]);

  const [conversationId, setConversationId] = useState(null);
  const [isSending, setIsSending] = useState(false);

  const handleSend = async (e) => {
    if (e) e.preventDefault();
    const trimmed = input.trim();
    if (!trimmed || isSending) return;

    const userMsg = { id: Date.now(), sender: 'user', text: trimmed };
    setMessages((prev) => [...prev, userMsg]);
    setInput('');
    setIsSending(true);

    let botReplyEn = 'I can help you compare prices and find the best offers on LaylaTrip. Try our Hotels or Flights search above!';
    let botReplyAr = 'أقدر أساعدك تقارن الأسعار وتلاقي أفضل العروض على ليلى تريب. جرّب البحث عن الفنادق أو الطيران!';
    let botReplyHi = 'मैं LaylaTrip पर कीमतों की तुलना करने और बेहतरीन ऑफ़र खोजने में आपकी मदद कर सकती हूँ। ऊपर होटल या उड़ान खोज आज़माएं!';

    try {
      if (authService.getToken()) {
        let activeConvId = conversationId;
        if (!activeConvId) {
          const created = await createAskLaylaConversation();
          activeConvId = created?.id;
          if (activeConvId) setConversationId(activeConvId);
        }
        if (activeConvId) {
          const turn = await sendAskLaylaMessage(activeConvId, trimmed);
          if (turn?.text) {
            setMessages((prev) => [
              ...prev,
              { id: Date.now() + 1, sender: 'bot', textEn: turn.text, textAr: turn.text, textHi: turn.text },
            ]);
            setIsSending(false);
            return;
          }
        }
      }
    } catch {
      // Fallback to local smart concierge replies when backend AI is offline or session expired
    }

    const lower = trimmed.toLowerCase();
    if (lower.includes('hotel') || lower.includes('فندق') || lower.includes('فنادق') || lower.includes('होटल')) {
      botReplyEn = 'We have 1,420+ verified hotels in Dubai, Riyadh, and Cairo with Free Cancellation. Opening Hotels for you!';
      botReplyAr = 'لدينا أكثر من 1,420 فندق موثق في دبي والرياض والقاهرة مع إلغاء مجاني. تقدر تتصفح صفحة الفنادق الآن!';
      botReplyHi = 'हमारे पास दुबई, रियाद और काहिरा में मुफ़्त रद्दीकरण के साथ 1,420+ सत्यापित होटल हैं। आप अभी होटल पेज देख सकते हैं!';
    } else if (lower.includes('flight') || lower.includes('طيران') || lower.includes('رحلة') || lower.includes('उड़ान') || lower.includes('फ्लाइट')) {
      botReplyEn = 'You can compare 450+ airlines with 0% Tamara & Tabby installments right from the Flights search.';
      botReplyAr = 'تقدر تقارن بين أكثر من 450 شركة طيران مع تقسيط 0% عبر تمارا وتابي مباشرة من بحث الطيران.';
      botReplyHi = 'आप उड़ान खोज से ही Tamara और Tabby पर 0% किस्तों के साथ 450+ एयरलाइंस की तुलना कर सकते हैं।';
    }

    setMessages((prev) => [
      ...prev,
      { id: Date.now() + 1, sender: 'bot', textEn: botReplyEn, textAr: botReplyAr, textHi: botReplyHi },
    ]);
    setIsSending(false);
  };

  return (
    <div className="fixed bottom-6 ltr:right-6 rtl:left-6 z-50 flex flex-col items-end">
      {/* Chat Window */}
      {isOpen && (
        <div className="mb-3 w-80 sm:w-96 bg-surface-container-lowest rounded-2xl shadow-2xl border border-outline-variant/40 overflow-hidden flex flex-col">
          {/* Header */}
          <div className="bg-primary text-on-primary px-4 py-3.5 flex items-center justify-between">
            <div className="flex items-center gap-2.5">
              <div className="w-8 h-8 rounded-full bg-white/15 flex items-center justify-center">
                <span className="material-symbols-outlined text-[20px]">smart_toy</span>
              </div>
              <div>
                <h4 className="font-manrope text-sm font-bold leading-tight">
                  {isHi ? 'Layla AI सहायक' : isAr ? 'مساعد ليلى تريب الذكي' : 'Layla AI Concierge'}
                </h4>
                <span className="text-[11px] text-tertiary-fixed flex items-center gap-1">
                  <span className="w-1.5 h-1.5 rounded-full bg-tertiary-fixed inline-block" />
                  {isHi ? 'ऑनलाइन • 24/7' : isAr ? 'متصل الآن • 24/7' : 'Online • 24/7'}
                </span>
              </div>
            </div>
            <button
              type="button"
              onClick={() => setIsOpen(false)}
              className="p-1 rounded-lg hover:bg-white/15 transition-colors"
              aria-label="Close chat"
            >
              <span className="material-symbols-outlined text-[20px]">close</span>
            </button>
          </div>

          {/* Messages */}
          <div className="p-4 space-y-3 max-h-72 overflow-y-auto bg-surface">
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
                </div>
              </div>
            ))}

            {/* Quick Navigation Chips */}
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
            </div>
          </div>

          {/* Input */}
          <form
            onSubmit={handleSend}
            className="p-3 bg-surface-container-lowest border-t border-outline-variant/20 flex items-center gap-2"
          >
            <input
              type="text"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder={isHi ? 'होटल या उड़ानों के बारे में पूछें...' : isAr ? 'اكتب سؤالك هنا...' : 'Ask about hotels, flights...'}
              className="flex-1 px-3 py-2 rounded-xl bg-surface-container-low text-xs sm:text-sm text-on-surface placeholder:text-outline focus:outline-none focus:ring-2 focus:ring-primary/30"
            />
            <button
              type="submit"
              className="w-9 h-9 rounded-xl bg-primary hover:bg-primary-container text-on-primary flex items-center justify-center transition-colors shrink-0"
              aria-label="Send"
            >
              <span className="material-symbols-outlined text-[18px] rtl-flip">send</span>
            </button>
          </form>
        </div>
      )}

      {/* Floating Circular Chatbot Trigger Button (stays fixed on scroll) */}
      <button
        type="button"
        onClick={() => setIsOpen((prev) => !prev)}
        aria-label={isHi ? 'Layla AI सहायक खोलें' : isAr ? 'افتح المساعد الذكي' : 'Open Layla AI Assistant'}
        className="relative w-14 h-14 rounded-full bg-primary hover:bg-primary-container text-on-primary shadow-[0_10px_25px_rgba(0,90,182,0.38)] hover:scale-105 active:scale-95 transition-all flex items-center justify-center cursor-pointer"
      >
        <span className="material-symbols-outlined text-[26px]">
          {isOpen ? 'close' : 'smart_toy'}
        </span>
        {!isOpen && (
          <span className="absolute -top-0.5 ltr:-right-0.5 rtl:-left-0.5 w-3.5 h-3.5 rounded-full bg-tertiary-fixed border-2 border-white" />
        )}
      </button>
    </div>
  );
};

export default ChatbotWidget;
