import { useEffect, useRef } from "react";
import type { ChatMessage, Meta } from "../types";
import { citationLabel, modeLabel } from "../lib/citations";

const SUGGESTIONS = [
  "How many days of paid annual leave do full-time Atlas Forge employees receive?",
  "What is the rate limit on the Atlas Forge platform API?",
  "How quickly must the primary on-call acknowledge a Sev-1 incident?",
];

type Props = {
  meta: Meta | null;
  offline: boolean;
  documentsLoaded: boolean;
  messages: ChatMessage[];
  busy: boolean;
  draft: string;
  activeKey: string | null;
  onDraft: (value: string) => void;
  onSend: (text: string) => void;
  onActivate: (key: string) => void;
};

export function ChatPanel({
  meta,
  offline,
  documentsLoaded,
  messages,
  busy,
  draft,
  activeKey,
  onDraft,
  onSend,
  onActivate,
}: Props) {
  const bottomRef = useRef<HTMLDivElement>(null);
  const areaRef = useRef<HTMLTextAreaElement>(null);

  useEffect(() => {
    bottomRef.current?.scrollIntoView({ behavior: "smooth", block: "end" });
  }, [messages]);

  function submit() {
    const text = draft.trim();
    if (!text || busy) return;
    onSend(text);
  }

  return (
    <section className="flex h-full min-h-0 flex-col">
      <header className="flex items-center justify-between gap-4 border-b border-line/80 px-6 py-4">
        <div>
          <p className="text-[11px] font-semibold uppercase tracking-[0.16em] text-ink-soft">Atlas Forge library</p>
          <h2 className="font-serif text-2xl tracking-tight text-ink">Ask with the source attached</h2>
        </div>
        {meta && (
          <span className="shrink-0 rounded-full border border-sage/30 bg-white/70 px-3 py-1 text-xs font-medium text-sage">
            {modeLabel(meta)}
          </span>
        )}
      </header>

      {meta?.notice && (
        <p className="mx-6 mt-4 rounded-xl border border-accent/30 bg-accent/10 px-3 py-2 text-sm text-accent-deep">
          {meta.notice}
        </p>
      )}
      {offline && (
        <p className="mx-6 mt-4 rounded-xl border border-accent/30 bg-white px-3 py-2 text-sm text-ink">
          The API is not reachable. Start the backend on port 8080.
        </p>
      )}

      <div className="min-h-0 flex-1 overflow-y-auto px-6 py-6">
        {messages.length === 0 ? (
          <EmptyState documentsLoaded={documentsLoaded} disabled={busy || offline} onSend={onSend} />
        ) : (
          <ol className="mx-auto flex max-w-3xl flex-col gap-6">
            {messages.map((message) => (
              <li key={message.id}>
                {message.role === "user" ? (
                  <div className="ml-auto max-w-[40rem] rounded-2xl rounded-br-md bg-ink px-4 py-3 text-[15px] leading-relaxed text-paper">
                    {message.content}
                  </div>
                ) : (
                  <AssistantMessage
                    message={message}
                    activeKey={activeKey}
                    onActivate={onActivate}
                  />
                )}
              </li>
            ))}
            <div ref={bottomRef} />
          </ol>
        )}
      </div>

      <form
        className="border-t border-line/80 px-6 py-4"
        onSubmit={(event) => {
          event.preventDefault();
          submit();
        }}
      >
        <div className="mx-auto flex max-w-3xl items-end gap-3 rounded-2xl border border-line bg-white px-3 py-2 shadow-[0_10px_30px_rgba(22,32,42,0.05)]">
          <textarea
            ref={areaRef}
            value={draft}
            rows={1}
            placeholder="Ask about the indexed documents"
            disabled={offline}
            onChange={(event) => {
              onDraft(event.target.value);
              event.target.style.height = "auto";
              event.target.style.height = `${Math.min(event.target.scrollHeight, 160)}px`;
            }}
            onKeyDown={(event) => {
              if (event.key === "Enter" && !event.shiftKey) {
                event.preventDefault();
                submit();
              }
            }}
            className="max-h-40 min-h-11 flex-1 resize-none bg-transparent py-2 text-[15px] text-ink outline-none placeholder:text-ink-soft/70"
          />
          <button
            type="submit"
            disabled={busy || offline || draft.trim().length === 0}
            className="mb-1 rounded-full bg-accent px-4 py-2 text-sm font-semibold text-white transition hover:bg-accent-deep disabled:cursor-not-allowed disabled:opacity-40"
          >
            Send
          </button>
        </div>
        <p className="mx-auto mt-2 max-w-3xl text-xs text-ink-soft">
          Atlas Forge is fictional. Answers stay inside the indexed passages.
        </p>
      </form>
    </section>
  );
}

function EmptyState({
  documentsLoaded,
  disabled,
  onSend,
}: {
  documentsLoaded: boolean;
  disabled: boolean;
  onSend: (text: string) => void;
}) {
  return (
    <div className="mx-auto max-w-3xl pt-8">
      <p className="text-[11px] font-semibold uppercase tracking-[0.18em] text-accent-deep">Retrieval, then the answer</p>
      <h3 className="mt-2 max-w-xl font-serif text-4xl leading-tight tracking-tight text-ink">
        Read the library before you answer.
      </h3>
      <p className="mt-3 max-w-lg text-base leading-relaxed text-ink-soft">
        DocMind chunks each file, embeds it, and cites the passage behind a reply.
        Load the three sample documents, or upload one of your own.
      </p>
      {documentsLoaded && (
        <div className="mt-8 flex flex-col gap-2">
          {SUGGESTIONS.map((suggestion) => (
            <button
              key={suggestion}
              type="button"
              disabled={disabled}
              onClick={() => onSend(suggestion)}
              className="rounded-xl border border-line bg-white/80 px-4 py-3 text-left text-sm text-ink transition hover:border-accent/50 hover:bg-white disabled:opacity-50"
            >
              {suggestion}
            </button>
          ))}
        </div>
      )}
    </div>
  );
}

function AssistantMessage({
  message,
  activeKey,
  onActivate,
}: {
  message: ChatMessage;
  activeKey: string | null;
  onActivate: (key: string) => void;
}) {
  return (
    <div>
      <p className="font-serif text-[17px] leading-8 text-ink">
        <AnswerText
          text={message.content}
          pending={message.pending}
          error={message.error}
          onCite={(number) => onActivate(`${message.id}:${number}`)}
        />
        {message.pending && <span className="caret ml-0.5 inline-block h-4 w-2 translate-y-0.5 bg-accent align-middle" />}
      </p>
      {message.citations && message.citations.length > 0 && (
        <ul className="mt-4 grid gap-2 sm:grid-cols-2">
          {message.citations.map((citation) => {
            const key = `${message.id}:${citation.number}`;
            const open = activeKey === key;
            return (
              <li key={key}>
                <button
                  type="button"
                  onClick={() => onActivate(key)}
                  className={`h-full w-full rounded-xl border bg-white px-3 py-3 text-left transition ${
                    open ? "border-sea shadow-[0_8px_24px_rgba(30,77,107,0.12)]" : "border-line hover:border-sea/40"
                  }`}
                >
                  <span className="text-xs font-semibold text-sea">{citationLabel(citation)}</span>
                  <span className={`mt-1 block text-sm leading-relaxed text-ink-soft ${open ? "" : "line-clamp-3"}`}>
                    {open ? citation.text : citation.snippet}
                  </span>
                </button>
              </li>
            );
          })}
        </ul>
      )}
    </div>
  );
}

function AnswerText({
  text,
  pending,
  error,
  onCite,
}: {
  text: string;
  pending?: boolean;
  error?: boolean;
  onCite: (number: number) => void;
}) {
  if (error) return <span className="text-accent-deep">{text || "The answer failed."}</span>;
  if (!text && pending) return <span className="text-ink-soft">Searching the library…</span>;
  const parts = text.split(/(\[\d+\])/g);
  return (
    <>
      {parts.map((part, index) => {
        const match = part.match(/^\[(\d+)\]$/);
        if (!match) return <span key={index}>{part}</span>;
        const number = Number(match[1]);
        return (
          <button
            key={index}
            type="button"
            onClick={() => onCite(number)}
            className="mx-0.5 inline-flex min-w-6 items-center justify-center rounded-md bg-sea/10 px-1 text-sm font-semibold text-sea hover:bg-sea/20"
          >
            [{number}]
          </button>
        );
      })}
    </>
  );
}
