import { useEffect, useRef, useState } from 'react'
import { Bot, MessageCircle, Send, X } from 'lucide-react'
import { chatApi } from '@/api'
import { Spinner } from './ui/States'

const GREETING = {
  role: 'assistant',
  content: "Hi! I'm the EventConnect assistant. Ask me about events, bookings or payments.",
}

export default function ChatWidget() {
  const [open, setOpen] = useState(false)
  const [messages, setMessages] = useState([GREETING])
  const [draft, setDraft] = useState('')
  const [sending, setSending] = useState(false)
  const scrollRef = useRef(null)

  useEffect(() => {
    scrollRef.current?.scrollTo({ top: scrollRef.current.scrollHeight, behavior: 'smooth' })
  }, [messages, open])

  const send = async (e) => {
    e.preventDefault()
    const message = draft.trim()
    if (!message || sending) return

    // The backend caps history at 20 turns, so only send the recent tail.
    const history = messages.filter((m) => m !== GREETING).slice(-18)
    setMessages((prev) => [...prev, { role: 'user', content: message }])
    setDraft('')
    setSending(true)

    try {
      const res = await chatApi.send(message, history)
      setMessages((prev) => [
        ...prev,
        { role: 'assistant', content: res?.reply ?? 'No reply received.' },
      ])
    } catch (err) {
      setMessages((prev) => [
        ...prev,
        { role: 'assistant', content: err.message ?? 'The assistant is unavailable right now.' },
      ])
    } finally {
      setSending(false)
    }
  }

  return (
    <>
      <button
        type="button"
        onClick={() => setOpen((v) => !v)}
        className="bg-brand-600 hover:bg-brand-700 fixed right-5 bottom-5 z-40 grid size-13 place-items-center rounded-full text-white shadow-lg transition hover:scale-105"
        aria-label={open ? 'Close assistant' : 'Open assistant'}
      >
        {open ? <X className="size-5.5" /> : <MessageCircle className="size-5.5" />}
      </button>

      {open && (
        <div className="animate-fade-in-up fixed right-5 bottom-22 z-40 flex h-[28rem] w-[min(22rem,calc(100vw-2.5rem))] flex-col overflow-hidden rounded-2xl bg-white shadow-2xl ring-1 ring-slate-200">
          <div className="bg-brand-600 flex items-center gap-2.5 px-4 py-3 text-white">
            <span className="grid size-8 place-items-center rounded-full bg-white/20">
              <Bot className="size-4.5" aria-hidden="true" />
            </span>
            <div>
              <p className="text-sm font-semibold">EventConnect Assistant</p>
              <p className="text-brand-100 text-[11px]">Powered by Gemini</p>
            </div>
          </div>

          <div ref={scrollRef} className="flex-1 space-y-3 overflow-y-auto bg-slate-50 p-3.5">
            {messages.map((m, i) => (
              <div
                key={i}
                className={`flex ${m.role === 'user' ? 'justify-end' : 'justify-start'}`}
              >
                <p
                  className={`max-w-[85%] rounded-2xl px-3.5 py-2 text-sm whitespace-pre-wrap ${
                    m.role === 'user'
                      ? 'bg-brand-600 rounded-br-sm text-white'
                      : 'rounded-bl-sm bg-white text-slate-700 ring-1 ring-slate-200'
                  }`}
                >
                  {m.content}
                </p>
              </div>
            ))}
            {sending && (
              <div className="flex justify-start">
                <span className="rounded-2xl rounded-bl-sm bg-white p-2.5 ring-1 ring-slate-200">
                  <Spinner className="size-4" />
                </span>
              </div>
            )}
          </div>

          <form onSubmit={send} className="flex gap-2 border-t border-slate-200 bg-white p-2.5">
            <input
              value={draft}
              onChange={(e) => setDraft(e.target.value)}
              placeholder="Ask a question…"
              maxLength={2000}
              className="focus:border-brand-500 focus:ring-brand-100 min-w-0 flex-1 rounded-lg border border-slate-300 px-3 py-2 text-sm focus:ring-2"
              aria-label="Message"
            />
            <button
              type="submit"
              disabled={sending || !draft.trim()}
              className="bg-brand-600 hover:bg-brand-700 grid size-9.5 shrink-0 place-items-center rounded-lg text-white transition disabled:bg-slate-200 disabled:text-slate-400"
              aria-label="Send message"
            >
              <Send className="size-4" />
            </button>
          </form>
        </div>
      )}
    </>
  )
}
