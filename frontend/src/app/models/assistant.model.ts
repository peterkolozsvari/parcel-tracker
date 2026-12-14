export interface AssistantReply {
  answer: string;
  source: 'AI' | 'FAQ';
  links: { label: string; path: string }[];
}
