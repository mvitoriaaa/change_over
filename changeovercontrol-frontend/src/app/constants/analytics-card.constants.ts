export const ANALYTICS_CARD_MESSAGES = {
  DETECTED_PATTERNS: {
    TITLE: 'PADRÕES DETECTADOS',
    VALUE: '12',
    SUBTITLE: 'Tipos de problema recorrentes identificados',
    COLOR: '#143A7B',
  },

  RECOGNIZED: {
    TITLE: 'RECONHECIDAS',
    VALUE: '87%',
    SUBTITLE: 'Ocorrências pertencentes a um padrão conhecido',
    COLOR: '#1DB954',
  },

  NEW_UNRECOGNIZED: {
    TITLE: 'NOVAS / NÃO RECONHECIDAS',
    VALUE: '29',
    SUBTITLE: 'Sem correspondência com padrões existentes',
    COLOR: '#E58A00',
  },

  ACTIVITIES_WITH_OCCURRENCES: {
    TITLE: 'ATIVIDADES COM OCORRÊNCIAS',
    VALUE: '143',
    SUBTITLE: 'Atividades do checklist que geraram ocorrências',
    COLOR: '#143A7B',
  },
};

export type AnalyticsCardKey = keyof typeof ANALYTICS_CARD_MESSAGES;
