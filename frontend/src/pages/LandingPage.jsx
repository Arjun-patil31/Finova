import { useState } from 'react'
import { Link } from 'react-router-dom'
import { motion } from 'framer-motion'
import { ArrowRight, BadgeCheck, Building2, CheckCircle2, ChevronDown, CreditCard, Globe, Landmark, Lock, ShieldCheck, Sparkles, TrendingUp, UserCheck, Wallet } from 'lucide-react'
import { useNavigate } from 'react-router-dom'
import BrandLogo from '../components/BrandLogo'
import ColorThemePicker from '../components/ColorThemePicker'
import EmiCalculatorWidget from '../components/EmiCalculatorWidget'
import { useAuth, getDashboardRouteForUser } from '../context/AuthContext'

const FEATURES = [
  {
    icon: Wallet,
    title: 'Savings & Current Accounts',
    desc: 'Instant virtual account & IFSC generation upon KYC approval, daily transfer limits, and live balance tracking.',
  },
  {
    icon: ArrowRight,
    title: 'ACID-Safe Fund Transfers',
    desc: 'Row-locked transfers, idempotency protection, saved beneficiaries, and immutable double-entry ledger entries.',
  },
  {
    icon: Landmark,
    title: 'End-to-End Loan Origination',
    desc: 'Personal, Home, Vehicle, Education, and Business loans with transparent terms and officer underwriting.',
  },
  {
    icon: TrendingUp,
    title: 'Explainable Credit Risk Engine',
    desc: '100-point rule-based scoring across income, credit score, stability, obligations, and repayment history.',
  },
  {
    icon: ShieldCheck,
    title: 'Fraud & Audit Governance',
    desc: 'Automated suspicious activity alerts, login rate limiting, account lockout, and tamper-resistant audit trails.',
  },
  {
    icon: BadgeCheck,
    title: 'OpenPDF Statements & Letters',
    desc: 'Download branded simulated statements, transaction receipts, approval letters, and amortization schedules.',
  },
]

const LOAN_PRODUCTS = [
  { name: 'Personal Loan', rate: '11.5% p.a.', range: '₹50K – ₹25L', tenure: 'Up to 5 Years', desc: 'Flexible unsecured financing for personal milestones.' },
  { name: 'Home Loan', rate: '8.6% p.a.', range: '₹5L – ₹1Cr', tenure: 'Up to 25 Years', desc: 'Long-tenure housing finance with reducing-balance EMIs.' },
  { name: 'Vehicle Loan', rate: '9.2% p.a.', range: '₹1L – ₹35L', tenure: 'Up to 7 Years', desc: 'Fast approval for two-wheelers and four-wheelers.' },
  { name: 'Education Loan', rate: '9.5% p.a.', range: '₹1L – ₹50L', tenure: 'Up to 10 Years', desc: 'Support domestic and international higher education.' },
  { name: 'Business Loan', rate: '12.2% p.a.', range: '₹2L – ₹75L', tenure: 'Up to 7 Years', desc: 'Working capital and expansion financing for SMEs.' },
]

const FAQS = [
  {
    q: 'Is Finova connected to real bank networks or real money?',
    a: 'No. Finova is a simulated digital banking and loan management portfolio platform. All balances, KYC documents, IFSC codes, credit scores, and payments are strictly fictional demonstration data.',
  },
  {
    q: 'How does Finova prevent duplicate transfers or negative balances?',
    a: 'Every monetary transfer executes inside a PostgreSQL ACID transaction with consistent row-level locking, balance and daily limit validation, idempotency keys, and a balanced double-entry ledger.',
  },
  {
    q: 'How are loan applications reviewed and approved?',
    a: 'Customers submit employment, income, and obligation details. Finova computes an explainable 100-point demonstration risk score, and an authorized Loan Officer performs final verification and approval.',
  },
  {
    q: 'Can administrators edit account balances directly?',
    a: 'No. For accounting integrity, balances can only change through validated transaction services and immutable double-entry ledger entries.',
  },
]

export default function LandingPage() {
  const { isAuthenticated, user } = useAuth()
  const navigate = useNavigate()
  const [openFaq, setOpenFaq] = useState(0)

  const dashboardHref = isAuthenticated ? getDashboardRouteForUser(user) : '/login'

  const cardShakeHover = {
    y: -6,
    scale: 1.02,
    rotate: [0, -1.6, 1.6, -1.1, 1.1, 0],
    transition: { duration: 0.45, ease: 'easeInOut' },
  }

  return (
    <div className="min-h-screen bg-navy-950 text-white">
      {/* Top Hero Wrapper */}
      <div className="hero-fluted text-white">
        {/* Navigation */}
        <header className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-20 flex items-center justify-between">
          <Link to="/">
            <BrandLogo />
          </Link>

          <nav className="hidden md:flex items-center gap-8 text-sm font-medium text-slate-300">
            <a href="#features" className="hover:text-white transition">Features</a>
            <a href="#loans" className="hover:text-white transition">Loans</a>
            <a href="#emi-calculator" className="hover:text-white transition">EMI Calculator</a>
            <a href="#security" className="hover:text-white transition">Security</a>
            <a href="#faq" className="hover:text-white transition">FAQ</a>
          </nav>

          <div className="flex items-center gap-3">
            <ColorThemePicker variant="compact" surface="dark" />
            {isAuthenticated ? (
              <Link
                to={dashboardHref}
                className="inline-flex items-center gap-2 px-4 py-2.5 rounded-full bg-emerald-400 hover:bg-emerald-300 text-navy-950 font-semibold text-sm transition"
              >
                Open Dashboard <ArrowRight className="w-4 h-4" />
              </Link>
            ) : (
              <>
                <Link
                  to="/login"
                  className="px-4 py-2 text-sm font-medium text-slate-200 hover:text-white transition"
                >
                  Sign In
                </Link>
                <Link
                  to="/register"
                  className="inline-flex items-center gap-1.5 px-5 py-2.5 rounded-full bg-emerald-400 hover:bg-emerald-300 text-navy-950 font-semibold text-sm transition shadow-lg shadow-emerald-500/20"
                >
                  Get Started <ArrowRight className="w-4 h-4" />
                </Link>
              </>
            )}
          </div>
        </header>

        {/* Hero Section */}
        <section className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 pt-10 pb-20 lg:pt-14 lg:pb-24 text-center">
          <motion.div
            initial={{ opacity: 0, y: 16 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.45 }}
            className="max-w-3xl mx-auto"
          >
            <div className="inline-flex items-center gap-2 px-4 py-1.5 rounded-full bg-white/10 border border-white/15 text-xs font-medium text-emerald-200 backdrop-blur-sm mb-6">
              <Globe className="w-3.5 h-3.5 text-emerald-400" />
              <span>Finova Simulated Digital Banking &amp; Loan Platform</span>
            </div>

            <h1 className="text-4xl sm:text-5xl lg:text-6xl font-extrabold tracking-tight leading-[1.1]">
              Banking Smarter.{' '}
              <span className="text-transparent bg-clip-text bg-gradient-to-r from-emerald-300 to-emerald-500">
                Borrowing Better.
              </span>
            </h1>

            <p className="mt-5 text-base sm:text-lg text-slate-300 max-w-2xl mx-auto leading-relaxed">
              Manage virtual accounts, execute ACID-safe double-entry transfers, verify KYC, evaluate credit risk,
              and calculate reducing-balance EMIs in one unified fintech architecture.
            </p>

            <div className="mt-8 flex flex-wrap items-center justify-center gap-4">
              <Link
                to="/register"
                className="inline-flex items-center gap-2 px-7 py-3.5 rounded-full bg-emerald-400 hover:bg-emerald-300 text-navy-950 font-bold text-sm sm:text-base transition shadow-xl shadow-emerald-500/25"
              >
                Create Demo Account <ArrowRight className="w-4 h-4" />
              </Link>
              <a
                href="#emi-calculator"
                className="inline-flex items-center gap-2 px-6 py-3.5 rounded-full bg-white/10 hover:bg-white/15 border border-white/15 text-white font-semibold text-sm sm:text-base transition backdrop-blur-sm"
              >
                Try EMI Calculator
              </a>
            </div>
          </motion.div>

          {/* Hero Showcase Cards */}
          <motion.div
            initial={{ opacity: 0, y: 24 }}
            animate={{ opacity: 1, y: 0 }}
            transition={{ duration: 0.55, delay: 0.1 }}
            className="mt-14 grid md:grid-cols-3 gap-5 max-w-5xl mx-auto text-left"
          >
            <motion.div
              whileHover={cardShakeHover}
              whileTap={{ scale: 0.99 }}
              onClick={() => document.getElementById('security')?.scrollIntoView({ behavior: 'smooth' })}
              className="cursor-pointer rounded-3xl bg-gradient-to-br from-emerald-200 to-emerald-400 text-navy-950 p-6 shadow-2xl border border-emerald-200/60 hover:shadow-emerald-500/30 transition-shadow"
            >
              <div className="flex items-center justify-between">
                <span className="text-xs font-bold uppercase tracking-wider opacity-75">Architecture</span>
                <Sparkles className="w-5 h-5" />
              </div>
              <p className="mt-3 text-3xl font-extrabold">ACID + JWT</p>
              <p className="mt-1 text-sm font-medium text-navy-900/80">
                PostgreSQL 17, Flyway migrations, row-level locking, and double-entry ledger integrity.
              </p>
              <p className="mt-3 text-[11px] font-bold uppercase tracking-wider opacity-70">Explore Security →</p>
            </motion.div>

            <motion.div
              whileHover={cardShakeHover}
              whileTap={{ scale: 0.99 }}
              onClick={() => navigate(isAuthenticated ? dashboardHref : '/register')}
              className="cursor-pointer rounded-3xl bg-white/10 border border-white/15 hover:border-emerald-400/50 backdrop-blur-md p-6 shadow-2xl hover:shadow-emerald-500/20 transition-colors"
            >
              <div className="flex items-center justify-between text-xs text-slate-300">
                <span>Sample Account Preview</span>
                <span className="px-2 py-0.5 rounded-full bg-emerald-400/20 text-emerald-300 font-semibold">DEMO UI</span>
              </div>
              <p className="mt-4 text-xs text-slate-400">Illustrative Virtual Balance</p>
              <p className="text-3xl font-extrabold text-white mt-0.5">₹2,48,500.00</p>
              <div className="mt-5 grid grid-cols-3 gap-2 text-center">
                <div className="rounded-xl bg-white/10 py-2 text-xs font-medium">Transfer</div>
                <div className="rounded-xl bg-white/10 py-2 text-xs font-medium">Pay EMI</div>
                <div className="rounded-xl bg-white/10 py-2 text-xs font-medium">PDF</div>
              </div>
            </motion.div>

            <motion.div
              whileHover={cardShakeHover}
              whileTap={{ scale: 0.99 }}
              onClick={() => document.getElementById('emi-calculator')?.scrollIntoView({ behavior: 'smooth' })}
              className="cursor-pointer rounded-3xl bg-white/10 border border-white/15 hover:border-emerald-400/50 backdrop-blur-md p-6 shadow-2xl hover:shadow-emerald-500/20 transition-colors"
            >
              <div className="flex items-center justify-between">
                <span className="px-2.5 py-1 rounded-full bg-white/10 text-xs font-medium text-slate-200">
                  Credit Risk Model
                </span>
                <Lock className="w-4 h-4 text-emerald-400" />
              </div>
              <p className="mt-4 text-3xl font-extrabold text-white">100-Pt Score</p>
              <p className="mt-1 text-sm text-slate-300">
                Transparent rule-based eligibility scoring with officer underwriting and full audit logs.
              </p>
              <p className="mt-3 text-[11px] font-semibold text-emerald-300">Try EMI Simulator →</p>
            </motion.div>
          </motion.div>
        </section>
      </div>

      {/* Features */}
      <section id="features" className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-20">
        <div className="text-center max-w-2xl mx-auto">
          <span className="text-xs font-bold uppercase tracking-widest text-emerald-400">Platform Capabilities</span>
          <h2 className="mt-2 text-3xl sm:text-4xl font-extrabold text-white">
            Everything required for modern digital banking
          </h2>
          <p className="mt-3 text-slate-300">
            Built with Spring Boot, Java 21, PostgreSQL, and React for end-to-end reliability.
          </p>
        </div>

        <div className="mt-12 grid sm:grid-cols-2 lg:grid-cols-3 gap-6">
          {FEATURES.map((feat) => {
            const Icon = feat.icon
            return (
              <motion.div
                key={feat.title}
                whileHover={{ y: -4, rotate: [0, -0.6, 0.6, 0], transition: { duration: 0.3 } }}
                className="bg-white/5 rounded-2xl p-6 border border-white/10 hover:border-emerald-400/40 backdrop-blur-sm shadow-2xl transition-colors"
              >
                <div className="w-11 h-11 rounded-xl bg-emerald-400/15 border border-emerald-400/30 text-emerald-300 flex items-center justify-center">
                  <Icon className="w-5 h-5" />
                </div>
                <h3 className="mt-4 text-lg font-bold text-white">{feat.title}</h3>
                <p className="mt-2 text-sm text-slate-300 leading-relaxed">{feat.desc}</p>
              </motion.div>
            )
          })}
        </div>
      </section>

      {/* Loan Products */}
      <section id="loans" className="bg-navy-900/60 border-y border-white/10 py-20">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8">
          <div className="flex flex-col md:flex-row md:items-end justify-between gap-4">
            <div>
              <span className="text-xs font-bold uppercase tracking-widest text-emerald-400">Simulated Loan Suite</span>
              <h2 className="mt-2 text-3xl font-extrabold text-white">Tailored credit products</h2>
            </div>
            <Link
              to="/register"
              className="inline-flex items-center gap-2 text-sm font-semibold text-emerald-300 hover:text-emerald-200"
            >
              Register to apply <ArrowRight className="w-4 h-4" />
            </Link>
          </div>

          <div className="mt-10 grid sm:grid-cols-2 lg:grid-cols-5 gap-4">
            {LOAN_PRODUCTS.map((loan) => (
              <motion.div
                key={loan.name}
                whileHover={{ y: -4, rotate: [0, -0.8, 0.8, 0], transition: { duration: 0.3 } }}
                className="rounded-2xl border border-white/10 hover:border-emerald-400/40 p-5 bg-white/5 backdrop-blur-sm transition-colors flex flex-col justify-between"
              >
                <div>
                  <span className="inline-block px-2.5 py-1 rounded-full bg-emerald-400/15 border border-emerald-400/25 text-emerald-300 text-xs font-bold">
                    From {loan.rate}
                  </span>
                  <h3 className="mt-3 text-base font-bold text-white">{loan.name}</h3>
                  <p className="mt-1.5 text-xs text-slate-300 leading-relaxed">{loan.desc}</p>
                </div>
                <div className="mt-5 pt-4 border-t border-white/10 text-xs space-y-1 text-slate-300">
                  <div className="flex justify-between">
                    <span>Amount</span>
                    <span className="font-semibold text-white">{loan.range}</span>
                  </div>
                  <div className="flex justify-between">
                    <span>Tenure</span>
                    <span className="font-semibold text-white">{loan.tenure}</span>
                  </div>
                </div>
              </motion.div>
            ))}
          </div>
        </div>
      </section>

      {/* Interactive EMI Calculator */}
      <section id="emi-calculator" className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-20">
        <div className="text-center max-w-2xl mx-auto mb-10">
          <span className="text-xs font-bold uppercase tracking-widest text-emerald-400">Plan Your Repayments</span>
          <h2 className="mt-2 text-3xl sm:text-4xl font-extrabold text-white">
            Interactive EMI Calculator
          </h2>
          <p className="mt-3 text-slate-300">
            Adjust loan amount, interest rate, and tenure to preview monthly EMIs and amortization schedules.
          </p>
        </div>
        <div className="dark">
          <EmiCalculatorWidget />
        </div>
      </section>

      {/* Security & How it Works */}
      <section id="security" className="hero-fluted border-y border-white/10 text-white py-20">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 grid lg:grid-cols-2 gap-12 items-center">
          <div>
            <span className="text-xs font-bold uppercase tracking-widest text-emerald-400">Bank-Grade Engineering</span>
            <h2 className="mt-2 text-3xl sm:text-4xl font-extrabold">
              Security &amp; consistency enforced at every layer
            </h2>
            <p className="mt-4 text-slate-300 leading-relaxed">
              Every API enforces role-based access control, ownership checks, BCrypt password hashing, refresh-token
              rotation, and account lockout protection.
            </p>
            <div className="mt-8 grid sm:grid-cols-2 gap-4">
              {[
                'BCrypt password hashing',
                'Short-lived JWT + rotating refresh tokens',
                'Account lock after 5 failed attempts',
                'Double-entry ledger & row locking',
              ].map((item) => (
                <div key={item} className="flex items-start gap-2.5 text-sm text-slate-200">
                  <CheckCircle2 className="w-5 h-5 text-emerald-400 shrink-0 mt-0.5" />
                  <span>{item}</span>
                </div>
              ))}
            </div>
          </div>

          <div className="bg-white/5 border border-white/10 rounded-3xl p-6 sm:p-8 space-y-5">
            <h3 className="text-lg font-bold text-white">How Finova Works</h3>
            {[
              { icon: UserCheck, step: '01', title: 'Register & Verify KYC', desc: 'Create a customer profile and upload sample KYC documents for officer verification.' },
              { icon: CreditCard, step: '02', title: 'Open Accounts & Transact', desc: 'Manage Savings & Current accounts, transfer to beneficiaries, and track ledgers.' },
              { icon: Building2, step: '03', title: 'Apply & Repay Loans', desc: 'Get instant risk scoring, officer approval, atomic disbursement, and EMI tracking.' },
            ].map((s) => {
              const Icon = s.icon
              return (
                <div key={s.step} className="flex items-start gap-4 p-4 rounded-2xl bg-white/5 border border-white/10">
                  <div className="w-10 h-10 rounded-xl bg-emerald-400/20 text-emerald-300 flex items-center justify-center shrink-0">
                    <Icon className="w-5 h-5" />
                  </div>
                  <div>
                    <div className="text-xs font-bold text-emerald-400">STEP {s.step}</div>
                    <h4 className="font-bold text-white mt-0.5">{s.title}</h4>
                    <p className="text-xs text-slate-300 mt-1">{s.desc}</p>
                  </div>
                </div>
              )
            })}
          </div>
        </div>
      </section>

      {/* FAQ */}
      <section id="faq" className="max-w-4xl mx-auto px-4 sm:px-6 lg:px-8 py-20">
        <div className="text-center mb-10">
          <span className="text-xs font-bold uppercase tracking-widest text-emerald-400">Support &amp; Clarity</span>
          <h2 className="mt-2 text-3xl font-extrabold text-white">Frequently Asked Questions</h2>
        </div>

        <div className="space-y-3">
          {FAQS.map((faq, idx) => {
            const isOpen = openFaq === idx
            return (
              <div key={faq.q} className="bg-white/5 rounded-2xl border border-white/10 overflow-hidden">
                <button
                  type="button"
                  onClick={() => setOpenFaq(isOpen ? -1 : idx)}
                  className="w-full px-6 py-4 text-left flex items-center justify-between gap-4 font-semibold text-white"
                >
                  <span>{faq.q}</span>
                  <ChevronDown className={`w-4 h-4 text-slate-400 transition-transform ${isOpen ? 'rotate-180' : ''}`} />
                </button>
                {isOpen && <div className="px-6 pb-4 text-sm text-slate-300 leading-relaxed">{faq.a}</div>}
              </div>
            )
          })}
        </div>
      </section>

      {/* Footer */}
      <footer className="bg-navy-950 text-slate-400 py-12 border-t border-white/10">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 flex flex-col md:flex-row items-center justify-between gap-6">
          <div>
            <BrandLogo />
            <p className="text-xs mt-2 text-slate-400">
              Banking Smarter. Borrowing Better. — Simulated Java Full-Stack Banking &amp; Loan Portfolio Platform.
            </p>
          </div>
          <div className="flex flex-wrap items-center gap-6 text-xs">
            <Link to="/login" className="hover:text-white transition">Sign In</Link>
            <Link to="/register" className="hover:text-white transition">Register</Link>
            <a href="/swagger-ui.html" target="_blank" rel="noreferrer" className="hover:text-white transition">
              API Docs (Swagger)
            </a>
          </div>
        </div>
      </footer>
    </div>
  )
}
