export interface AssistantReply {
  answer: string;
  notice?: string;
  source: 'AI' | 'FAQ';
  links: { label: string; path: string }[];
}

export interface AssistantTurn {
  role: 'USER' | 'ASSISTANT';
  text: string;
}
