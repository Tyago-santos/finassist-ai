import { Component, ElementRef, HostListener, OnInit, ViewChild, computed, inject, signal } from '@angular/core';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { ActivatedRoute } from '@angular/router';
import { ApiService } from '../../core/api.service';
import { AuthService } from '../../core/auth.service';
import { ToastService } from '../../core/toast.service';
import { ChatMessage, Conversation, ConversationDetail } from '../../core/models';
import { IconComponent } from '../../shared/icon.component';

interface ConversationGroup {
  label: string;
  items: Conversation[];
}

interface Suggestion {
  icon: string;
  text: string;
}

@Component({
  selector: 'app-assistant',
  standalone: true,
  imports: [ReactiveFormsModule, IconComponent],
  templateUrl: './assistant.component.html',
  styleUrl: './assistant.component.scss'
})
export class AssistantComponent implements OnInit {
  private readonly api = inject(ApiService);
  private readonly toast = inject(ToastService);
  private readonly route = inject(ActivatedRoute);
  readonly auth = inject(AuthService);

  @ViewChild('messagesEl') messagesEl?: ElementRef<HTMLDivElement>;
  @ViewChild('composerInput') composerInput?: ElementRef<HTMLTextAreaElement>;

  readonly conversations = signal<Conversation[]>([]);
  readonly active = signal<ConversationDetail | null>(null);
  readonly messages = signal<ChatMessage[]>([]);
  readonly loading = signal(true);
  readonly loadingMessages = signal(false);
  readonly sending = signal(false);
  readonly historyOpen = signal(false);
  readonly expanded = signal(false);
  readonly copiedId = signal<string | null>(null);
  readonly question = new FormControl('', { nonNullable: true });
  readonly skeletonRows = [1, 2, 3, 4];

  readonly greeting = computed(() => {
    const hour = new Date().getHours();
    const part = hour < 12 ? 'Bom dia' : hour < 18 ? 'Boa tarde' : 'Boa noite';
    const name = this.auth.firstName();
    return name && name !== 'você' ? `${part}, ${name}` : part;
  });

  readonly groupedConversations = computed<ConversationGroup[]>(() => {
    const now = new Date();
    const startOfToday = new Date(now.getFullYear(), now.getMonth(), now.getDate()).getTime();
    const order = ['Hoje', 'Ontem', 'Últimos 7 dias', 'Últimos 30 dias', 'Mais antigas'];
    const groups: Record<string, Conversation[]> = {};
    const sorted = [...this.conversations()].sort(
      (a, b) => this.timestamp(b.updatedAt || b.createdAt) - this.timestamp(a.updatedAt || a.createdAt)
    );

    for (const conversation of sorted) {
      const date = new Date(conversation.updatedAt || conversation.createdAt);
      const time = date.getTime();
      const dayDiff = Number.isNaN(time)
        ? 999
        : Math.round((startOfToday - new Date(date.getFullYear(), date.getMonth(), date.getDate()).getTime()) / 86_400_000);
      const label = dayDiff <= 0
        ? 'Hoje'
        : dayDiff === 1
          ? 'Ontem'
          : dayDiff < 7
            ? 'Últimos 7 dias'
            : dayDiff < 30
              ? 'Últimos 30 dias'
              : 'Mais antigas';
      (groups[label] ??= []).push(conversation);
    }

    return order.filter(label => groups[label]?.length).map(label => ({ label, items: groups[label] }));
  });

  readonly suggestions: Suggestion[] = [
    { icon: 'trending-down', text: 'Quanto gastei este mês?' },
    { icon: 'bar-chart', text: 'Onde estou gastando mais?' },
    { icon: 'target', text: 'Como estão meus orçamentos?' },
    { icon: 'piggy-bank', text: 'Quanto preciso guardar por mês?' },
    { icon: 'calendar', text: 'Qual é a previsão para os próximos meses?' },
    { icon: 'flag', text: 'Como estão minhas metas?' }
  ];

  readonly toolLabels: Record<string, string> = {
    getFinancialSummary: 'Resumo financeiro',
    getExpensesByCategory: 'Gastos por categoria',
    getMonthlyTransactions: 'Movimentações do mês',
    compareMonthlyExpenses: 'Comparação mensal',
    getBudgetStatus: 'Orçamentos',
    getFinancialGoals: 'Metas',
    getRecurringExpenses: 'Assinaturas',
    getDebtSummary: 'Dívidas',
    simulateSavings: 'Simulação de economia',
    getFinancialForecast: 'Previsão',
    'spring-ai-tool-calling': 'Ferramentas financeiras'
  };

  private handledQuery = false;
  private detailRequest = 0;

  ngOnInit(): void {
    this.loadConversations();
    this.route.queryParamMap.subscribe(params => {
      const question = params.get('q');
      if (question && !this.handledQuery) {
        this.handledQuery = true;
        this.startWithQuestion(question);
      }
    });
  }

  @HostListener('document:keydown.escape')
  closeHistory(): void {
    if (this.historyOpen()) {
      this.historyOpen.set(false);
      return;
    }
    this.expanded.set(false);
  }

  toggleExpanded(): void {
    this.expanded.update(value => !value);
    this.historyOpen.set(false);
    setTimeout(() => this.resizeComposer());
  }

  loadConversations(): void {
    this.loading.set(true);
    this.api.conversations().subscribe({
      next: data => {
        this.conversations.set(data);
        this.loading.set(false);
        if (!this.active() && !this.handledQuery && data.length) {
          this.select(data[0].id);
        }
      },
      error: () => {
        this.loading.set(false);
        this.toast.error('Não foi possível carregar as conversas.');
      }
    });
  }

  newConversation(): void {
    if (this.sending()) return;
    this.detailRequest++;
    this.active.set(null);
    this.messages.set([]);
    this.loadingMessages.set(false);
    this.historyOpen.set(false);
    this.question.setValue('');
    this.resetComposerHeight();
    this.focusComposer();
  }

  select(id: string): void {
    if (this.sending()) return;
    if (this.active()?.id === id && !this.loadingMessages()) {
      this.historyOpen.set(false);
      return;
    }
    this.historyOpen.set(false);
    this.loadingMessages.set(true);
    const requestId = ++this.detailRequest;
    this.api.conversation(id).subscribe({
      next: detail => {
        if (requestId !== this.detailRequest) return;
        this.active.set(detail);
        this.messages.set(detail.messages);
        this.loadingMessages.set(false);
        this.scrollToBottom('auto');
      },
      error: () => {
        if (requestId !== this.detailRequest) return;
        this.loadingMessages.set(false);
        this.toast.error('Não foi possível carregar a conversa.');
      }
    });
  }

  send(text?: string): void {
    const content = (text ?? this.question.value).trim();
    if (!content || this.sending() || this.loadingMessages()) return;

    const active = this.active();
    if (!active) {
      this.sending.set(true);
      this.question.setValue('');
      this.resetComposerHeight();
      this.api.createConversation().subscribe({
        next: conversation => {
          this.sending.set(false);
          this.conversations.update(items => [conversation, ...items]);
          this.active.set({
            id: conversation.id,
            title: conversation.title,
            createdAt: conversation.createdAt,
            updatedAt: conversation.updatedAt,
            messages: []
          });
          this.messages.set([]);
          this.doSend(conversation.id, content, true);
        },
        error: () => {
          this.sending.set(false);
          this.question.setValue(content);
          setTimeout(() => this.resizeComposer());
          this.toast.error('Não foi possível iniciar a conversa.');
        }
      });
      return;
    }

    this.doSend(active.id, content, this.messages().length === 0);
  }

  askSuggestion(text: string): void {
    this.send(text);
  }

  removeActive(event: Event): void {
    const active = this.active();
    if (active) this.remove(active, event);
  }

  remove(conversation: { id: string; title: string }, event: Event): void {
    event.stopPropagation();
    if (this.sending()) return;
    if (!confirm(`Excluir a conversa "${conversation.title}"?`)) return;

    this.api.deleteConversation(conversation.id).subscribe({
      next: () => {
        this.conversations.update(items => items.filter(item => item.id !== conversation.id));
        if (this.active()?.id === conversation.id) {
          const next = this.conversations()[0];
          if (next) {
            this.select(next.id);
          } else {
            this.newConversation();
          }
        }
        this.toast.notify('Conversa excluída.');
      },
      error: () => this.toast.error('Não foi possível excluir a conversa.')
    });
  }

  copyMessage(message: ChatMessage): void {
    const markCopied = () => {
      this.copiedId.set(message.id);
      window.setTimeout(() => {
        if (this.copiedId() === message.id) this.copiedId.set(null);
      }, 1600);
    };

    if (navigator.clipboard?.writeText) {
      navigator.clipboard.writeText(message.content).then(markCopied).catch(() => this.fallbackCopy(message.content, markCopied));
    } else {
      this.fallbackCopy(message.content, markCopied);
    }
  }

  onComposerKeydown(event: KeyboardEvent): void {
    if (event.key === 'Enter' && !event.shiftKey && !event.isComposing) {
      event.preventDefault();
      this.send();
    }
  }

  resizeComposer(): void {
    const element = this.composerInput?.nativeElement;
    if (!element) return;
    element.style.height = 'auto';
    element.style.height = `${Math.min(element.scrollHeight, 180)}px`;
  }

  toolLabel(tool: string): string {
    return this.toolLabels[tool] ?? tool;
  }

  formatTime(iso: string): string {
    const date = new Date(iso);
    if (Number.isNaN(date.getTime())) return '';
    return new Intl.DateTimeFormat('pt-BR', { hour: '2-digit', minute: '2-digit' }).format(date);
  }

  renderMarkdown(content: string): string {
    const lines = (content ?? '').replace(/\r\n?/g, '\n').split('\n');
    const html: string[] = [];
    let paragraph: string[] = [];
    let listType: 'ul' | 'ol' | null = null;
    let i = 0;

    const flushParagraph = () => {
      if (!paragraph.length) return;
      html.push(`<p>${paragraph.map(line => this.renderInlineMarkdown(line)).join('<br>')}</p>`);
      paragraph = [];
    };

    const closeList = () => {
      if (!listType) return;
      html.push(`</${listType}>`);
      listType = null;
    };

    while (i < lines.length) {
      const line = lines[i].trim();

      if (line.startsWith('```')) {
        flushParagraph();
        closeList();
        const language = line.slice(3).trim().replace(/[^a-zA-Z0-9_+-]/g, '');
        const code: string[] = [];
        i++;
        while (i < lines.length && !lines[i].trim().startsWith('```')) {
          code.push(lines[i]);
          i++;
        }
        i++;
        html.push(`<pre><code${language ? ` class="language-${language}"` : ''}>${this.escapeHtml(code.join('\n'))}</code></pre>`);
        continue;
      }

      if (line.includes('|') && i + 1 < lines.length && this.isTableSeparator(lines[i + 1])) {
        flushParagraph();
        closeList();
        const headers = this.splitTableRow(line);
        const alignments = this.splitTableRow(lines[i + 1]).map(cell => this.tableAlignment(cell));
        const rows: string[][] = [];
        i += 2;
        while (i < lines.length && lines[i].trim().includes('|') && lines[i].trim() !== '') {
          rows.push(this.splitTableRow(lines[i]));
          i++;
        }
        const headerCells = headers
          .map((header, index) => `<th${alignments[index] ? ` class="${alignments[index]}"` : ''}>${this.renderInlineMarkdown(header)}</th>`)
          .join('');
        const bodyRows = rows
          .map(row => `<tr>${headers
            .map((_, index) => `<td${alignments[index] ? ` class="${alignments[index]}"` : ''}>${this.renderInlineMarkdown(row[index] ?? '')}</td>`)
            .join('')}</tr>`)
          .join('');
        html.push(`<div class="md-table-wrap"><table><thead><tr>${headerCells}</tr></thead><tbody>${bodyRows}</tbody></table></div>`);
        continue;
      }

      const heading = /^(#{1,4})\s+(.+)$/.exec(line);
      if (heading) {
        flushParagraph();
        closeList();
        const level = Math.min(Math.max(heading[1].length + 1, 2), 4);
        html.push(`<h${level}>${this.renderInlineMarkdown(heading[2])}</h${level}>`);
        i++;
        continue;
      }

      if (/^(-{3,}|\*{3,}|_{3,})$/.test(line)) {
        flushParagraph();
        closeList();
        html.push('<hr>');
        i++;
        continue;
      }

      if (line.startsWith('>')) {
        flushParagraph();
        closeList();
        const quote: string[] = [];
        while (i < lines.length && lines[i].trim().startsWith('>')) {
          quote.push(lines[i].trim().replace(/^>\s?/, ''));
          i++;
        }
        html.push(`<blockquote>${quote.map(item => this.renderInlineMarkdown(item)).join('<br>')}</blockquote>`);
        continue;
      }

      const unordered = /^[-*•]\s+(.+)$/.exec(line);
      if (unordered) {
        flushParagraph();
        if (listType !== 'ul') {
          closeList();
          html.push('<ul>');
          listType = 'ul';
        }
        html.push(`<li>${this.renderInlineMarkdown(unordered[1])}</li>`);
        i++;
        continue;
      }

      const ordered = /^\d+[.)]\s+(.+)$/.exec(line);
      if (ordered) {
        flushParagraph();
        if (listType !== 'ol') {
          closeList();
          html.push('<ol>');
          listType = 'ol';
        }
        html.push(`<li>${this.renderInlineMarkdown(ordered[1])}</li>`);
        i++;
        continue;
      }

      if (!line) {
        flushParagraph();
        closeList();
        i++;
        continue;
      }

      closeList();
      paragraph.push(line);
      i++;
    }

    flushParagraph();
    closeList();
    return html.join('');
  }

  private doSend(conversationId: string, content: string, firstExchange: boolean): void {
    this.sending.set(true);
    this.question.setValue('');
    this.resetComposerHeight();

    const optimistic: ChatMessage = {
      id: `temp-${Date.now()}`,
      role: 'USER',
      content,
      toolsUsed: [],
      createdAt: new Date().toISOString()
    };
    this.messages.update(items => [...items, optimistic]);
    this.scrollToBottom();

    this.api.sendMessage(conversationId, content).subscribe({
      next: exchange => {
        if (this.active()?.id === conversationId) {
          this.messages.update(items => [
            ...items.filter(item => item.id !== optimistic.id),
            exchange.userMessage,
            exchange.assistantMessage
          ]);
        }
        this.sending.set(false);
        this.scrollToBottom();
        this.refreshConversations();

        const active = this.active();
        if (firstExchange && active && active.id === conversationId) {
          const title = this.titleFrom(content);
          this.active.set({ ...active, title });
          this.conversations.update(items => items.map(item => item.id === conversationId ? { ...item, title } : item));
        }
        this.focusComposer();
      },
      error: response => {
        this.sending.set(false);
        this.messages.update(items => items.filter(item => item.id !== optimistic.id));
        if (!this.question.value.trim()) {
          this.question.setValue(content);
          setTimeout(() => this.resizeComposer());
        }
        this.toast.error(response.error?.message ?? 'Não foi possível enviar a mensagem.');
      }
    });
  }

  private startWithQuestion(question: string): void {
    const content = question.trim();
    if (!content || this.sending()) return;
    this.detailRequest++;
    this.sending.set(true);
    this.api.createConversation().subscribe({
      next: conversation => {
        this.sending.set(false);
        this.conversations.update(items => [conversation, ...items]);
        this.active.set({
          id: conversation.id,
          title: conversation.title,
          createdAt: conversation.createdAt,
          updatedAt: conversation.updatedAt,
          messages: []
        });
        this.messages.set([]);
        this.doSend(conversation.id, content, true);
      },
      error: () => {
        this.sending.set(false);
        this.question.setValue(content);
        setTimeout(() => this.resizeComposer());
        this.toast.error('Não foi possível iniciar a conversa.');
      }
    });
  }

  private refreshConversations(): void {
    this.api.conversations().subscribe({
      next: data => this.conversations.set(data),
      error: () => undefined
    });
  }

  private scrollToBottom(behavior: ScrollBehavior = 'smooth'): void {
    setTimeout(() => {
      const element = this.messagesEl?.nativeElement;
      if (!element) return;
      element.scrollTo({ top: element.scrollHeight, behavior });
    }, 50);
  }

  private resetComposerHeight(): void {
    setTimeout(() => this.resizeComposer());
  }

  private focusComposer(): void {
    if (typeof window === 'undefined' || window.matchMedia('(max-width: 760px)').matches) return;
    setTimeout(() => this.composerInput?.nativeElement.focus(), 40);
  }

  private fallbackCopy(text: string, done: () => void): void {
    const area = document.createElement('textarea');
    area.value = text;
    area.style.position = 'fixed';
    area.style.opacity = '0';
    document.body.appendChild(area);
    area.select();
    try {
      document.execCommand('copy');
      done();
    } catch {
      // Ignore clipboard errors and let the user copy manually.
    }
    document.body.removeChild(area);
  }

  private titleFrom(content: string): string {
    const clean = content.trim().replace(/\s+/g, ' ');
    return clean.length <= 60 ? clean : `${clean.slice(0, 57)}...`;
  }

  private timestamp(value: string): number {
    const time = new Date(value).getTime();
    return Number.isNaN(time) ? 0 : time;
  }

  private isTableSeparator(line: string): boolean {
    const cells = this.splitTableRow(line);
    return cells.length > 0 && cells.every(cell => /^:?-{2,}:?$/.test(cell));
  }

  private splitTableRow(line: string): string[] {
    return line.trim().replace(/^\|/, '').replace(/\|$/, '').split('|').map(cell => cell.trim());
  }

  private tableAlignment(cell: string): string {
    const value = cell.trim();
    if (value.startsWith(':') && value.endsWith(':')) return 'align-center';
    if (value.endsWith(':')) return 'align-right';
    if (value.startsWith(':')) return 'align-left';
    return '';
  }

  private renderInlineMarkdown(text: string): string {
    const codeSpans: string[] = [];
    let value = this.escapeHtml(text);
    value = value.replace(/`([^`]+)`/g, (_match, code: string) => {
      codeSpans.push(`<code>${code}</code>`);
      return `\u0000${codeSpans.length - 1}\u0000`;
    });
    value = value.replace(/\[([^\]]+)\]\((https?:\/\/[^\s)]+)\)/g, (_match, label: string, url: string) =>
      `<a href="${url}" target="_blank" rel="noopener noreferrer">${label}</a>`);
    value = value.replace(/\*\*([^*]+)\*\*/g, '<strong>$1</strong>');
    value = value.replace(/__([^_]+)__/g, '<strong>$1</strong>');
    value = value.replace(/(^|[^*])\*([^*\n]+)\*(?!\*)/g, '$1<em>$2</em>');
    value = value.replace(/(^|[^_])_([^_\n]+)_(?!_)/g, '$1<em>$2</em>');
    value = value.replace(/\u0000(\d+)\u0000/g, (_match, index: string) => codeSpans[Number(index)] ?? '');
    return value;
  }

  private escapeHtml(value: string): string {
    return value
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }
}
