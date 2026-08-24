export const UI_MESSAGES = {
  LOGIN: {
    TITLE: 'Login',
    SUBTITLE_BOLD: 'Seja bem-vindo',
    SUBTITLE: 'Forneça suas credenciais abaixo para acessar o sistema',
    ALERT_PASSWORD: 'Para resetar sua senha, contate o admin'
  },
  FILTER: {
    APPLY: 'Aplicar',
    CLEAN: 'Limpar filtros',
  }
};

export type UITextKey = keyof typeof UI_MESSAGES;
