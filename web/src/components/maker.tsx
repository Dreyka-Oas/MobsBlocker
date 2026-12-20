'use client';
import { IconCheck, IconCopy } from '@tabler/icons-react';
import { useState } from 'react';
import { AnimatedBackground } from '@/components/motion/animated-background';
import { icons } from '@/icons';
import type { Lang } from '@/lib/site';
import { maker } from '@/maker';

const text = { fr: { copy: 'Copier', copied: 'Copié' }, en: { copy: 'Copy', copied: 'Copied' } };

export function Maker({ lang }: { lang: Lang }) {
  const t = text[lang];
  const [who, setWho] = useState(maker.targets[0].value);
  const [shut, setShut] = useState([maker.switches[0].value]);
  const [copied, setCopied] = useState(false);
  const rules = shut.length === 0 ? maker.none : shut.length === maker.switches.length ? maker.all : maker.switches.map((one) => one.value).filter((value) => shut.includes(value)).join(' ');
  const line = `${maker.command} ${who} ${rules}`;

  async function copy() {
    await navigator.clipboard.writeText(line);
    setCopied(true);
    setTimeout(() => setCopied(false), 2000);
  }

  return (
    <div className="not-prose my-6 rounded-sm border-2 bg-fd-card p-4 sm:p-6">
      <p className="mb-3 font-semibold">{maker.who[lang]}</p>
      <div className="flex flex-wrap gap-2">
        <AnimatedBackground defaultValue={who} onValueChange={(id) => id && setWho(id)} className="rounded-sm bg-second" transition={{ type: 'spring', stiffness: 380, damping: 30 }}>
          {maker.targets.map(({ value: target, [lang]: name }) => (
            <button key={target} type="button" data-id={target} aria-pressed={who === target} className="min-h-11 items-center rounded-sm border px-3 font-medium aria-pressed:text-second-ink">{name}</button>
          ))}
        </AnimatedBackground>
      </div>
      <p className="mt-6 mb-3 font-semibold">{maker.how[lang]}</p>
      <div className="grid grid-cols-1 gap-2 sm:grid-cols-2">
        {maker.switches.map(({ value: rule, icon, [lang]: name }) => {
          const Icon = icons[icon];
          return (
            <label key={rule} className="flex min-h-12 cursor-pointer items-center gap-3 rounded-sm border px-3 has-checked:border-fd-primary">
              <Icon stroke={1.75} className="size-5 text-fd-primary" aria-hidden="true" />
              <span className="flex-1 font-medium">{name}</span>
              <input type="checkbox" role="switch" checked={shut.includes(rule)} onChange={(event) => setShut(event.target.checked ? [...shut, rule] : shut.filter((one) => one !== rule))} className="gate" />
            </label>
          );
        })}
      </div>
      <div className="mt-6 flex flex-col gap-3 rounded-sm bg-night p-3 text-white sm:flex-row sm:items-center">
        <output className="flex-1 px-1 font-mono break-words">{line}</output>
        <button type="button" onClick={copy} className="block-button block-button-second">{copied ? <IconCheck stroke={1.75} aria-hidden="true" /> : <IconCopy stroke={1.75} aria-hidden="true" />}{copied ? t.copied : t.copy}</button>
      </div>
    </div>
  );
}
