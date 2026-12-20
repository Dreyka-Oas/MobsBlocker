import { IconAdjustments, IconEgg, IconFlame, IconHistory, IconHome, IconMoon, IconPuzzle, IconScale, IconTable, IconTerminal2, IconWand } from '@tabler/icons-react';

/** Tabler icons that pages and cards call by name: add the ones the mod needs, remove the others. */
export const icons = {
  Adjustments: IconAdjustments,
  Egg: IconEgg,
  Flame: IconFlame,
  History: IconHistory,
  Home: IconHome,
  Moon: IconMoon,
  Puzzle: IconPuzzle,
  Scale: IconScale,
  Table: IconTable,
  Terminal2: IconTerminal2,
  Wand: IconWand,
};
export type IconName = keyof typeof icons;
