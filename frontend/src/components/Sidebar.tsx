import { useRef, useState } from "react";
import type { StoredDocument } from "../types";
import { fileKind, formatBytes } from "../lib/citations";

type Props = {
  documents: StoredDocument[];
  busy: boolean;
  onLoadSamples: () => void;
  onUpload: (file: File) => void;
  onDelete: (id: string) => void;
};

export function Sidebar({ documents, busy, onLoadSamples, onUpload, onDelete }: Props) {
  const inputRef = useRef<HTMLInputElement>(null);
  const [dragOver, setDragOver] = useState(false);
  const [confirmId, setConfirmId] = useState<string | null>(null);

  function take(file: File | undefined) {
    if (!file || busy) return;
    onUpload(file);
  }

  return (
    <aside className="flex h-full flex-col bg-sidebar text-paper">
      <div className="px-5 pb-4 pt-6">
        <div className="flex items-center gap-3">
          <Mark />
          <div>
            <p className="text-[11px] font-medium uppercase tracking-[0.18em] text-paper/50">Portfolio 04</p>
            <h1 className="text-xl font-semibold tracking-tight">DocMind</h1>
          </div>
        </div>
        <p className="mt-4 text-sm leading-relaxed text-paper/70">
          Ask a library. Every answer keeps the passage it came from.
        </p>
      </div>

      <div className="px-4">
        <button
          type="button"
          onClick={onLoadSamples}
          disabled={busy}
          className="w-full rounded-xl bg-accent px-3 py-2.5 text-sm font-semibold text-white transition hover:bg-accent-deep disabled:cursor-wait disabled:opacity-60"
        >
          {busy ? "Indexing…" : "Load sample docs"}
        </button>
      </div>

      <div
        className={`mx-4 mt-3 rounded-xl border border-dashed px-3 py-4 text-center text-sm transition ${
          dragOver ? "border-accent bg-sidebar-raised" : "border-white/15 bg-sidebar-raised/60"
        }`}
        onDragOver={(event) => {
          event.preventDefault();
          setDragOver(true);
        }}
        onDragLeave={() => setDragOver(false)}
        onDrop={(event) => {
          event.preventDefault();
          setDragOver(false);
          take(event.dataTransfer.files[0]);
        }}
      >
        <p className="text-paper/80">Drop a PDF, Markdown, or text file</p>
        <button
          type="button"
          onClick={() => inputRef.current?.click()}
          disabled={busy}
          className="mt-2 text-sm font-medium text-accent underline-offset-2 hover:underline disabled:opacity-60"
        >
          or browse
        </button>
        <input
          ref={inputRef}
          type="file"
          accept=".pdf,.md,.markdown,.txt,application/pdf,text/plain,text/markdown"
          className="hidden"
          onChange={(event) => {
            take(event.target.files?.[0]);
            event.target.value = "";
          }}
        />
      </div>

      <div className="mt-5 flex items-baseline justify-between px-5">
        <h2 className="text-[11px] font-semibold uppercase tracking-[0.16em] text-paper/45">Library</h2>
        <span className="text-xs text-paper/40">{documents.length}</span>
      </div>

      <ul className="mt-2 flex-1 space-y-1 overflow-y-auto px-3 pb-4">
        {documents.length === 0 && (
          <li className="px-2 py-6 text-sm text-paper/45">Nothing indexed yet.</li>
        )}
        {documents.map((document) => {
          const kind = fileKind(document.name, document.mediaType);
          const confirming = confirmId === document.id;
          return (
            <li key={document.id} className="rounded-xl px-2 py-2 hover:bg-white/5">
              <div className="flex items-start gap-2">
                <span className="mt-0.5 rounded bg-white/10 px-1.5 py-0.5 text-[10px] font-semibold tracking-wide text-paper/80">
                  {kind}
                </span>
                <div className="min-w-0 flex-1">
                  <p className="truncate text-sm font-medium text-paper/95" title={document.name}>
                    {document.name}
                  </p>
                  <p className="text-xs text-paper/45">
                    {document.chunkCount} {document.chunkCount === 1 ? "chunk" : "chunks"} · {formatBytes(document.byteSize)}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => {
                    if (confirming) {
                      onDelete(document.id);
                      setConfirmId(null);
                    } else {
                      setConfirmId(document.id);
                    }
                  }}
                  className="shrink-0 text-xs text-paper/50 hover:text-paper"
                >
                  {confirming ? "Remove" : "Delete"}
                </button>
              </div>
            </li>
          );
        })}
      </ul>

      <p className="border-t border-white/10 px-5 py-3 text-xs text-paper/40">
        Sanaa Ouachhal · Casablanca
      </p>
    </aside>
  );
}

function Mark() {
  return (
    <svg width="36" height="36" viewBox="0 0 36 36" aria-hidden="true" className="shrink-0">
      <rect width="36" height="36" rx="10" fill="#d86a32" />
      <path d="M11 9h10.5L26 13.5V27H11z" fill="none" stroke="#fff8f3" strokeWidth="1.6" />
      <path d="M21.5 9V13.5H26" fill="none" stroke="#fff8f3" strokeWidth="1.6" />
      <path d="M14 18h8M14 22h5" stroke="#fff8f3" strokeWidth="1.4" strokeLinecap="round" />
    </svg>
  );
}
