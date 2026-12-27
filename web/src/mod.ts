/** Everything the site needs to know about the mod, apart from its pages (content/) and its colours (app/theme.css). */
export const mod = {
  name: 'Mobs Blocker',
  modrinth: 'mobsblocker',
  github: 'MobsBlocker',
  licence: 'MIT',
  /** Address of the site: Worker name of wrangler.jsonc, then the account's subdomain. */
  site: 'https://mobs-blocker.persodreykaoas.workers.dev',
  /** Cloudflare Web Analytics token, public by nature; site-template/publish.py writes it. */
  analytics: 'dd1be283b8b443f7a65e52f65a0e868e',
  /** Google Search Console, HTML tag method: the content of its tag. Kept, or the site is no longer his there. */
  google: 'SYeOheDbFy4HtJvZWGavtLYdtWgPxfjJDl5CVWm0KHs',
  /** Colour of the phone's browser bar: the two page backgrounds of app/theme.css. */
  bar: { light: '#e9efee', dark: '#18232f' },
  /** Labels on the left and right of every before/after film. */
  compare: { fr: ['Sans règle', 'Avec la règle'], en: ['No rule', 'With the rule'] },
  /** The mod's own CurseForge page; without one the button opens the author's page. */
  curseforge: 'https://www.curseforge.com/minecraft/mc-mods/mobblocker' as string | undefined,
};
