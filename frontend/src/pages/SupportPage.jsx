import { useCallback, useEffect, useState } from 'react'
import toast from 'react-hot-toast'
import { Bot, HelpCircle, MessageSquarePlus, Send } from 'lucide-react'
import DashboardLayout from '../components/DashboardLayout'
import api, { extractErrorMessage } from '../lib/api'

const PRESET_QUESTIONS = [
  'How does KYC verification work?',
  'How do EMI repayments and auto-debit work?',
  'How are transfers protected against duplicates?',
  'How is the 100-point risk score calculated?',
]

export default function SupportPage() {
  const [tickets, setTickets] = useState([])
  const [loading, setLoading] = useState(true)
  const [submitting, setSubmitting] = useState(false)
  const [form, setForm] = useState({
    category: 'GENERAL',
    priority: 'MEDIUM',
    subject: '',
    description: '',
  })

  const [faqInput, setFaqInput] = useState('')
  const [faqAnswer, setFaqAnswer] = useState(null)
  const [askingFaq, setAskingFaq] = useState(false)

  const loadTickets = useCallback(async () => {
    setLoading(true)
    try {
      const res = await api.get('/support/tickets/me')
      setTickets(res.data?.data || [])
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setLoading(false)
    }
  }, [])

  useEffect(() => {
    loadTickets()
  }, [loadTickets])

  const handleSubmitTicket = async (e) => {
    e.preventDefault()
    setSubmitting(true)
    try {
      await api.post('/support/tickets', form)
      toast.success('Support ticket created!')
      setForm({ category: 'GENERAL', priority: 'MEDIUM', subject: '', description: '' })
      loadTickets()
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setSubmitting(false)
    }
  }

  const askFaq = async (questionText) => {
    const q = (questionText ?? faqInput).trim()
    if (!q) return
    setFaqInput(q)
    setAskingFaq(true)
    try {
      const res = await api.post('/support/faq', { question: q })
      setFaqAnswer(res.data?.data)
    } catch (err) {
      toast.error(extractErrorMessage(err))
    } finally {
      setAskingFaq(false)
    }
  }

  return (
    <DashboardLayout
      title="Customer Support & FAQ Assistant"
      subtitle="Submit support requests to administrators or ask Finova's rule-based banking FAQ assistant"
    >
      <div className="grid lg:grid-cols-12 gap-6">
        {/* Left: Create Ticket & History */}
        <div className="lg:col-span-7 space-y-6">
          <form
            onSubmit={handleSubmitTicket}
            className="bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-4"
          >
            <h2 className="text-base font-bold text-navy-900 dark:text-white flex items-center gap-2">
              <MessageSquarePlus className="w-4 h-4 text-emerald-500" /> Raise a Support Ticket
            </h2>
            <div className="grid sm:grid-cols-2 gap-3">
              <div>
                <label className="text-xs text-slate-500 block mb-1">Category</label>
                <select
                  value={form.category}
                  onChange={(e) => setForm({ ...form, category: e.target.value })}
                  className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
                >
                  <option value="GENERAL">GENERAL</option>
                  <option value="ACCOUNT">ACCOUNT</option>
                  <option value="TRANSACTION">TRANSACTION</option>
                  <option value="LOAN">LOAN</option>
                  <option value="EMI">EMI</option>
                  <option value="KYC">KYC</option>
                </select>
              </div>
              <div>
                <label className="text-xs text-slate-500 block mb-1">Priority</label>
                <select
                  value={form.priority}
                  onChange={(e) => setForm({ ...form, priority: e.target.value })}
                  className="w-full px-3 py-2 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
                >
                  <option value="LOW">LOW</option>
                  <option value="MEDIUM">MEDIUM</option>
                  <option value="HIGH">HIGH</option>
                </select>
              </div>
            </div>
            <div>
              <label className="text-xs text-slate-500 block mb-1">Subject</label>
              <input
                required
                minLength={4}
                maxLength={150}
                value={form.subject}
                onChange={(e) => setForm({ ...form, subject: e.target.value })}
                placeholder="Brief summary of your question or issue"
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
              />
            </div>
            <div>
              <label className="text-xs text-slate-500 block mb-1">Description</label>
              <textarea
                required
                minLength={10}
                maxLength={2000}
                rows={3}
                value={form.description}
                onChange={(e) => setForm({ ...form, description: e.target.value })}
                placeholder="Provide reference numbers or details..."
                className="w-full px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
              />
            </div>
            <button
              type="submit"
              disabled={submitting}
              className="px-5 py-2.5 rounded-xl bg-navy-900 dark:bg-emerald-500 text-white dark:text-navy-950 text-xs font-semibold"
            >
              {submitting ? 'Submitting...' : 'Submit Ticket'}
            </button>
          </form>

          <div className="bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-4">
            <h2 className="text-base font-bold text-navy-900 dark:text-white flex items-center gap-2">
              <HelpCircle className="w-4 h-4 text-emerald-500" /> My Support Tickets ({tickets.length})
            </h2>
            {loading ? (
              <div className="h-24 bg-slate-100 dark:bg-slate-800 rounded-2xl animate-pulse" />
            ) : tickets.length === 0 ? (
              <p className="text-xs text-slate-500">No support tickets logged yet.</p>
            ) : (
              <div className="space-y-3">
                {tickets.map((t) => (
                  <div key={t.id} className="p-4 rounded-2xl border border-slate-200 dark:border-slate-800 space-y-2">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className="font-mono text-xs font-bold">{t.ticketNumber}</span>
                      <div className="flex gap-1.5">
                        <span className="px-2 py-0.5 rounded-full bg-slate-100 dark:bg-slate-800 text-[10px] font-semibold">
                          {t.category}
                        </span>
                        <span className="px-2 py-0.5 rounded-full bg-emerald-500/15 text-emerald-600 text-[10px] font-bold">
                          {t.status}
                        </span>
                      </div>
                    </div>
                    <p className="text-sm font-semibold text-navy-900 dark:text-white">{t.subject}</p>
                    <p className="text-xs text-slate-500">{t.description}</p>
                    {t.adminResponse && (
                      <div className="p-3 rounded-xl bg-emerald-500/10 text-xs text-emerald-800 dark:text-emerald-200">
                        <strong>Admin Response:</strong> {t.adminResponse}
                      </div>
                    )}
                  </div>
                ))}
              </div>
            )}
          </div>
        </div>

        {/* Right: Rule-Based FAQ Assistant */}
        <div className="lg:col-span-5">
          <div className="bg-white dark:bg-slate-900 rounded-3xl p-6 border border-slate-200 dark:border-slate-800 shadow-card space-y-4">
            <div className="flex items-center gap-2">
              <Bot className="w-5 h-5 text-emerald-500" />
              <div>
                <h2 className="text-base font-bold text-navy-900 dark:text-white">Banking FAQ Assistant</h2>
                <p className="text-[11px] text-slate-500">Rule-based general help (no access to sensitive account data)</p>
              </div>
            </div>

            <div className="flex flex-wrap gap-2">
              {PRESET_QUESTIONS.map((q) => (
                <button
                  key={q}
                  type="button"
                  onClick={() => askFaq(q)}
                  className="text-left px-3 py-1.5 rounded-xl bg-slate-100 dark:bg-slate-800 text-[11px] font-medium hover:bg-emerald-500/10 hover:text-emerald-600 transition"
                >
                  {q}
                </button>
              ))}
            </div>

            <form
              onSubmit={(e) => {
                e.preventDefault()
                askFaq()
              }}
              className="flex gap-2"
            >
              <input
                value={faqInput}
                onChange={(e) => setFaqInput(e.target.value)}
                placeholder="Ask about KYC, EMI, transfers, PDFs..."
                className="flex-1 px-3.5 py-2.5 rounded-xl border border-slate-200 dark:border-slate-700 bg-transparent text-xs"
              />
              <button
                type="submit"
                disabled={askingFaq}
                className="px-4 py-2.5 rounded-xl bg-emerald-500 text-navy-950 font-bold text-xs inline-flex items-center gap-1"
              >
                <Send className="w-3.5 h-3.5" /> Ask
              </button>
            </form>

            {faqAnswer && (
              <div className="p-4 rounded-2xl bg-slate-50 dark:bg-slate-800/50 border border-slate-200 dark:border-slate-700 space-y-2 text-xs">
                <p className="font-bold text-emerald-600">{faqAnswer.topic}</p>
                <p className="text-slate-700 dark:text-slate-200 leading-relaxed">{faqAnswer.answer}</p>
                <p className="text-[10px] text-slate-400">{faqAnswer.disclaimer}</p>
              </div>
            )}
          </div>
        </div>
      </div>
    </DashboardLayout>
  )
}
