import React, { useState } from 'react';

export default function LaylaResults({ offers = [], comparisons = [], t, browse }) {
  const [sort, setSort] = useState('default');
  if (!offers.length) return null;
  const groups = new Map();
  for (const offer of offers) {
    const key = (offer.type || (Array.isArray(offer.itinerary) ? 'FLIGHT' : 'HOTEL')) + ':' + offer.currency;
    if (!groups.has(key)) groups.set(key, []);
    groups.get(key).push(offer);
  }
  return <div className="mt-3 space-y-3 text-xs">
    {comparisons.map(({ bestValue, comfort }, i) => <div key={i}>
      {[bestValue, comfort].map((item, j) => item && <div key={j} className="rounded-xl p-3 bg-primary/10 mb-1">
        <strong>{j ? t('Comfort', 'الأريح', 'आराम') : t('Best value', 'أفضل قيمة', 'बेहतर दाम')}</strong>
        <div dir="ltr">{item.flight} + {item.hotel} · {item.total} {item.currency}</div>
        {item.overBudget && <span>{t('Over budget', 'فوق الميزانية', 'बजट से अधिक')}</span>}
      </div>)}
    </div>)}
    {offers.length > 1 && <select className="bg-surface w-full p-2 rounded-lg" value={sort}
      aria-label={t('Sort offers','ترتيب العروض','क्रम')} onChange={e => setSort(e.target.value)}>
      <option value="default">{t('Original order','ترتيب البحث','मूल क्रम')}</option>
      <option value="price">{t('Lowest price per currency','الأرخص لكل عملة','कम कीमत')}</option>
      <option value="comfort">{t('More stars / fewer stops','نجوم أكتر / توقفات أقل','अधिक सितारे / कम पड़ाव')}</option>
    </select>}
    {[...groups].map(([key, rows]) => {
      const flight = key.startsWith('FLIGHT:');
      if (sort === 'price') rows.sort((a,b) => a.amount - b.amount);
      if (sort === 'comfort') rows.sort((a,b) => flight ? a.stops - b.stops : b.stars - a.stars);
      return <section key={key} className="space-y-2">
        {rows.map(o => <article key={o.id} className="rounded-xl border border-outline-variant/40 overflow-hidden">
          <div className="bg-primary/10 px-3 py-2 flex justify-between items-center gap-2">
            <strong>{o.itinerary?.name || t('Flight','رحلة طيران','उड़ान')}</strong>
            <bdi className="text-primary font-bold">{o.id}</bdi>
          </div>
          <div className="p-3 space-y-1">
            {Array.isArray(o.itinerary) && o.itinerary.map((leg,i) => <div key={i} dir="ltr">
              <b>{leg.origin} → {leg.destination}</b> · {leg.airlineName}
              {leg.departureAt && <div>{leg.departureAt.replace('T',' ')}</div>}
            </div>)}
            <div dir="ltr">{o.start}{o.end && ' – ' + o.end}</div>
            {o.itinerary?.rooms && <div>{t('Rooms','الغرف','कमरे')} · {o.itinerary.rooms}</div>}
            <div className="flex justify-between gap-2 flex-wrap">
              <bdi className="font-bold text-primary text-sm">{o.amount} {o.currency}</bdi>
              {flight ? <span>{t('Stops','التوقفات','पड़ाव')} · {o.stops}</span> : o.stars != null && <span>{o.stars} ★</span>}
            </div>
          </div>
        </article>)}
        <button className="text-primary font-bold underline" onClick={() => browse(flight ? '/flights' : '/hotels')}>
          {t('Open search to check availability','افتح البحث للتأكد من التوفر','उपलब्धता जाँचें')}
        </button>
      </section>;
    })}
  </div>;
}
