import { useEffect, useRef, useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { ArrowRight, Bot, Send, Sparkles, X } from 'lucide-react'
import api, { extractErrorMessage } from '../lib/api'

const INITIAL_PROMPTS = [
  'How do I open a Savings account?',
  'How is Loan EMI calculated?',
  'What is Credit Risk scoring?',
  'How does KYC verification work?',
]

const WELCOME_MESSAGE = {
  id: 'welcome',
  role: 'assistant',
  text: 'Hello! I am the Finova AI Banking Assistant. Ask me about demo accounts, KYC uploads, fund transfers, loan eligibility, EMI schedules, or PDF statements.',
  suggestions: INITIAL_PROMPTS,
  disclaimer:
    'Simulated educational guide only — no access to personal banking records or automated financial decisions.',
}

export default function AiChatbotWidget() {
  const navigate = useNavigate()
  const [open, setOpen] = useState(false)
  const [input, setInput] = useState('')
  const [sending, setSending] = useState(false)
  const [messages, setMessages] = useState([WELCOME_MESSAGE])
  const scrollRef = useRef(null)

  useEffect(() => {
    if (open && scrollRef.current) {
      scrollRef.current.scrollTop = scrollRef.current.scrollHeight
    }
  }, [open, messages])

  const sendQuestion = async (rawQuestion) => {
    const question = rawQuestion.trim()
    if (!question || sending) return

    const userMsg = {
      id: `user-${Date.now()}`,
      role: 'user',
      text: question,
    }
    setMessages((prev) => [...prev, userMsg])
    setInput('')
    setSending(true)

    try {
      const res = await api.post('/public/assistant', { question })
      const payload = res.data?.data
      setMessages((prev) => [
        ...prev,
        {
          id: `bot-${Date.now()}`,
          role: 'assistant',
          text: payload?.answer || 'I can help explain Finova accounts, transfers, KYC, loans, and EMI.',
          topic: payload?.topic,
          suggestions: payload?.suggestions || [],
          suggestedRoute: payload?.suggestedRoute || null,
          disclaimer: payload?.disclaimer || '',
        },
      ])
    } catch (err) {
      setMessages((prev) => [
        ...prev,
        {
          id: `bot-err-${Date.now()}`,
          role: 'assistant',
          text: extractErrorMessage(err, 'Unable to reach the Finova assistant right now. Please try again.'),
          suggestions: INITIAL_PROMPTS.slice(0, 2),
        },
      ])
    } finally {
      setSending(false)
    }
  }

  const handleSubmit = (e) => {
    e.preventDefault()
    sendQuestion(input)
  }

  return (
    <div className="fixed bottom-5 right-5 z-50 flex flex-col items-end">
      {open && (
        <div className="mb-3 w-[360px] max-w-[calc(100vw-2rem)] rounded-2xl border border-slate-200 dark:border-slate-700 bg-white dark:bg-slate-900 shadow-2xl overflow-hidden flex flex-col max-h-[540px]">
          <div className="px-4 py-3.5 bg-navy-900 text-white flex items-center justify-between">
            <div className="flex items-center gap-2.5">
              <div className="w-8 h-8 rounded-xl bg-emerald-500 text-navy-950 flex items-center justify-center">
                <Bot className="w-4 h-4" />
              </div>
              <div>
                <div className="flex items-center gap-1.5">
                  <p className="text-sm font-bold leading-none">Finova AI Assistant</p>
                  <Sparkles className="w-3.5 h-3.5 text-emerald-400" />
                </div>
                <p className="text-[11px] text-slate-300 mt-1">Banking & Loan Guide • No private DB access</p>
              </div>
            </div>
            <button
              type="button"
              onClick={() => setOpen(false)}
              aria-label="Close AI assistant"
              className="p-1.5 rounded-lg text-slate-300 hover:text-white hover:bg-white/10 transition"
            >
              <X className="w-4 h-4" />
            </button>
          </div>

          <div ref={scrollRef} className="flex-1 overflow-y-auto p-4 space-y-3 bg-slate-50/70 dark:bg-slate-950/60">
            {messages.map((msg) => (
              <div
                key={msg.id}
                className={`flex flex-col ${msg.role === 'user' ? 'items-end' : 'items-start'}`}
              >
                <div
                  className={`max-w-[88%] rounded-2xl px-3.5 py-2.5 text-xs leading-relaxed ${
                    msg.role === 'user'
                      ? 'bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 font-medium rounded-br-sm'
                      : 'bg-white dark:bg-slate-900 text-slate-700 dark:text-slate-200 border border-slate-200 dark:border-slate-800 rounded-bl-sm shadow-sm'
                  }`}
                >
                  {msg.topic && (
                    <span className="inline-block mb-1 px-2 py-0.5 rounded-full bg-emerald-500/15 text-emerald-700 dark:text-emerald-300 text-[10px] font-semibold">
                      {msg.topic}
                    </span>
                  )}
                  <p>{msg.text}</p>
                  {msg.suggestedRoute && (
                    <button
                      type="button"
                      onClick={() => {
                        setOpen(false)
                        navigate(msg.suggestedRoute)
                      }}
                      className="mt-2 inline-flex items-center gap-1 text-[11px] font-semibold text-emerald-600 dark:text-emerald-400 hover:underline"
                    >
                      Open related section <ArrowRight className="w-3 h-3" />
                    </button>
                  )}
                  {msg.disclaimer && (
                    <p className="mt-2 pt-1.5 border-t border-slate-100 dark:border-slate-800 text-[10px] text-slate-400">
                      {msg.disclaimer}
                    </p>
                  )}
                </div>

                {msg.role === 'assistant' && msg.suggestions?.length > 0 && (
                  <div className="mt-2 flex flex-wrap gap-1.5 max-w-[95%]">
                    {msg.suggestions.map((suggestion) => (
                      <button
                        key={suggestion}
                        type="button"
                        disabled={sending}
                        onClick={() => sendQuestion(suggestion)}
                        className="px-2.5 py-1 rounded-full bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-700 text-[11px] text-navy-900 dark:text-slate-200 hover:border-emerald-500 hover:text-emerald-600 dark:hover:text-emerald-400 transition disabled:opacity-50"
                      >
                        {suggestion}
                      </button>
                    ))}
                  </div>
                )}
              </div>
            ))}

            {sending && (
              <div className="flex items-start">
                <div className="rounded-2xl px-3.5 py-2 bg-white dark:bg-slate-900 border border-slate-200 dark:border-slate-800 text-xs text-slate-400">
                  Thinking...
                </div>
              </div>
            )}
          </div>

          <form
            onSubmit={handleSubmit}
            className="p-3 border-t border-slate-200 dark:border-slate-800 bg-white dark:bg-slate-900 flex items-center gap-2"
          >
            <input
              type="text"
              value={input}
              onChange={(e) => setInput(e.target.value)}
              placeholder="Ask about loans, EMI, KYC, transfers..."
              className="flex-1 px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-slate-50 dark:bg-slate-950 text-xs focus:outline-none focus:ring-2 focus:ring-emerald-500"
            />
            <button
              type="submit"
              disabled={sending || !input.trim()}
              aria-label="Send message"
              className="p-2.5 rounded-xl bg-emerald-500 hover:bg-emerald-600 text-navy-950 disabled:opacity-40 transition"
            >
              <Send className="w-4 h-4" />
            </button>
          </form>
        </div>
      )}

      <button
        type="button"
        onClick={() => setOpen((prev) => !prev)}
        aria-label={open ? 'Minimize Finova AI Assistant' : 'Open Finova AI Assistant'}
        className="inline-flex items-center gap-2 px-4 py-3 rounded-full bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 font-semibold text-sm shadow-xl hover:scale-105 transition"
      >
        <Bot className="w-5 h-5" />
        <span className="hidden sm:inline">{open ? 'Close AI' : 'Finova AI'}</span>
      </button>
    </div>
  )
}
