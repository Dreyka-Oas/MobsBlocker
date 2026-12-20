import type { IconName } from './icons';

type Words = { fr: string; en: string };

/** The command maker: one target, then switches, written as "<command> <target> <switches>". */
export const maker: {
  command: string;
  who: Words;
  how: Words;
  targets: (Words & { value: string })[];
  switches: (Words & { value: string; icon: IconName })[];
  /** Words written when no switch, or every switch, is on. */
  none: string;
  all: string;
} = {
  command: '/spawnblocker',
  who: { fr: 'Qui bloquer', en: 'Who to block' },
  how: { fr: 'Ce que vous bloquez', en: 'What you block' },
  targets: [
    { value: 'preset monsters', fr: 'Monstres', en: 'Monsters' },
    { value: 'preset creatures', fr: 'Animaux', en: 'Animals' },
    { value: 'preset water', fr: 'Mobs de l’eau', en: 'Water mobs' },
    { value: 'preset ambient', fr: 'Ambiance', en: 'Ambient' },
    { value: 'global', fr: 'Tous les mobs', en: 'Every mob' },
    { value: 'add minecraft:zombie', fr: 'Zombie', en: 'Zombie' },
    { value: 'add minecraft:creeper', fr: 'Creeper', en: 'Creeper' },
    { value: 'add minecraft:phantom', fr: 'Phantom', en: 'Phantom' },
    { value: 'add minecraft:enderman', fr: 'Enderman', en: 'Enderman' },
  ],
  switches: [
    { value: 'natural', icon: 'Moon', fr: 'Nature', en: 'Nature' },
    { value: 'spawner', icon: 'Flame', fr: 'Cage', en: 'Spawner' },
    { value: 'egg', icon: 'Egg', fr: 'Œuf', en: 'Egg' },
    { value: 'command', icon: 'Terminal2', fr: 'Commande', en: 'Command' },
  ],
  none: 'none',
  all: 'all',
};
