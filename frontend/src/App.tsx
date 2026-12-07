import { useCallback, useEffect, useState } from "react";
import { deleteDocument, getMeta, listDocuments, loadSamples, streamChat, uploadDocument } from "./api";
import { ChatPanel } from "./components/ChatPanel";
import { Sidebar } from "./components/Sidebar";
import type { ChatMessage, Meta, StoredDocument } from "./types";

function uid(): string {
  return crypto.randomUUID();
}

export function App() {
  const [meta, setMeta] = useState<Meta | null>(null);
  const [documents, setDocuments] = useState<StoredDocument[]>([]);
  const [messages, setMessages] = useState<ChatMessage[]>([]);
  const [draft, setDraft] = useState("");
  const [libraryBusy, setLibraryBusy] = useState(false);
  const [chatBusy, setChatBusy] = useState(false);
  const [offline, setOffline] = useState(false);
  const [banner, setBanner] = useState<string | null>(null);
  const [activeKey, setActiveKey] = useState<string | null>(null);

  const refresh = useCallback(async () => {
    try {
      const [nextMeta, nextDocs] = await Promise.all([getMeta(), listDocuments()]);
      setMeta(nextMeta);
      setDocuments(nextDocs);
      setOffline(false);
    } catch {
      setOffline(true);
    }
  }, []);

  useEffect(() => {
    void refresh();
  }, [refresh]);

  async function handleLoadSamples() {
    setLibraryBusy(true);
    setBanner(null);
    try {
      const result = await loadSamples();
      await refresh();
      if (result.loaded.length === 0 && result.skipped.length > 0) {
        setBanner("Sample documents are already in the library.");
      }
    } catch (error) {
      setBanner(error instanceof Error ? error.message : "Could not load samples.");
    } finally {
      setLibraryBusy(false);
    }
  }

  async function handleUpload(file: File) {
    setLibraryBusy(true);
    setBanner(null);
    try {
      await uploadDocument(file);
      await refresh();
    } catch (error) {
      setBanner(error instanceof Error ? error.message : "Upload failed.");
    } finally {
      setLibraryBusy(false);
    }
  }

  async function handleDelete(id: string) {
    setLibraryBusy(true);
    setBanner(null);
    try {
      await deleteDocument(id);
      await refresh();
    } catch (error) {
      setBanner(error instanceof Error ? error.message : "Could not delete that document.");
    } finally {
      setLibraryBusy(false);
    }
  }

  async function handleSend(text: string) {
    const question = text.trim();
    if (!question || chatBusy) return;
    const history = messages
      .filter((message) => !message.pending && !message.error && message.content)
      .slice(-6)
      .map((message) => ({ role: message.role, content: message.content }));
    const userId = uid();
    const assistantId = uid();
    setMessages((current) => [
      ...current,
      { id: userId, role: "user", content: question },
      { id: assistantId, role: "assistant", content: "", pending: true, citations: [] },
    ]);
    setDraft("");
    setChatBusy(true);
    setBanner(null);
    try {
      await streamChat(question, history, (event) => {
        if (event.type === "token") {
          setMessages((current) => current.map((message) => (
            message.id === assistantId
              ? { ...message, content: message.content + event.text, pending: true }
              : message
          )));
        } else if (event.type === "sources") {
          setMessages((current) => current.map((message) => (
            message.id === assistantId ? { ...message, citations: event.citations } : message
          )));
          if (event.citations[0]) setActiveKey(`${assistantId}:${event.citations[0].number}`);
        } else if (event.type === "done") {
          setMessages((current) => current.map((message) => (
            message.id === assistantId
              ? {
                  ...message,
                  content: event.answer.answer,
                  citations: event.answer.citations,
                  pending: false,
                }
              : message
          )));
        } else if (event.type === "error") {
          throw new Error(event.message);
        }
      });
      setMessages((current) => current.map((message) => (
        message.id === assistantId ? { ...message, pending: false } : message
      )));
    } catch (error) {
      const message = error instanceof Error ? error.message : "The answer failed.";
      setMessages((current) => current.map((item) => (
        item.id === assistantId ? { ...item, content: message, pending: false, error: true } : item
      )));
    } finally {
      setChatBusy(false);
    }
  }

  return (
    <div className="h-full lg:grid lg:grid-cols-[320px_minmax(0,1fr)]">
      <Sidebar
        documents={documents}
        busy={libraryBusy}
        onLoadSamples={() => void handleLoadSamples()}
        onUpload={(file) => void handleUpload(file)}
        onDelete={(id) => void handleDelete(id)}
      />
      <main className="flex min-h-screen min-w-0 flex-col lg:h-screen">
        {banner && (
          <p className="border-b border-line bg-white/80 px-6 py-2 text-sm text-ink">{banner}</p>
        )}
        <div className="min-h-0 flex-1">
          <ChatPanel
            meta={meta}
            offline={offline}
            documentsLoaded={documents.length > 0}
            messages={messages}
            busy={chatBusy}
            draft={draft}
            activeKey={activeKey}
            onDraft={setDraft}
            onSend={(text) => void handleSend(text)}
            onActivate={setActiveKey}
          />
        </div>
      </main>
    </div>
  );
}
