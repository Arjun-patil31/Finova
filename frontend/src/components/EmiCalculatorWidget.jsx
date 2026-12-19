import { useEffect, useMemo, useState } from 'react'
import { Link } from 'react-router-dom'
import { Cell, Pie, PieChart, ResponsiveContainer, Tooltip } from 'recharts'
import { Calculator, ChevronDown, ChevronUp } from 'lucide-react'
import api from '../lib/api'

const LOAN_PRESETS = [
  { id: 'personal', label: 'Personal Loan', defaultAmount: 500000, maxAmount: 2500000, defaultRate: 11.5, maxTenureYears: 5 },
  { id: 'home', label: 'Home Loan', defaultAmount: 2500000, maxAmount: 10000000, defaultRate: 8.6, maxTenureYears: 25 },
  { id: 'vehicle', label: 'Vehicle Loan', defaultAmount: 800000, maxAmount: 3500000, defaultRate: 9.2, maxTenureYears: 7 },
  { id: 'education', label: 'Education Loan', defaultAmount: 1000000, maxAmount: 5000000, defaultRate: 9.5, maxTenureYears: 10 },
  { id: 'business', label: 'Business Loan', defaultAmount: 1500000, maxAmount: 7500000, defaultRate: 12.2, maxTenureYears: 7 },
]

function formatCurrency(val) {
  return new Intl.NumberFormat('en-IN', {
    style: 'currency',
    currency: 'INR',
    maximumFractionDigits: 0,
  }).format(val)
}

export default function EmiCalculatorWidget({ embedded = false, applyHref = '/register' }) {
  const [selectedType, setSelectedType] = useState(LOAN_PRESETS[0])
  const [principal, setPrincipal] = useState(LOAN_PRESETS[0].defaultAmount)
  const [annualRate, setAnnualRate] = useState(LOAN_PRESETS[0].defaultRate)
  const [tenureYears, setTenureYears] = useState(4)
  const [showSchedule, setShowSchedule] = useState(false)
  const [showAllRows, setShowAllRows] = useState(false)
  const [serverCalc, setServerCalc] = useState(null)

  useEffect(() => {
    let cancelled = false
    const timer = setTimeout(async () => {
      try {
        const res = await api.post('/emi/calculate', {
          principal,
          annualInterestRate: annualRate,
          tenureMonths: tenureYears * 12,
        })
        if (!cancelled) {
          setServerCalc(res.data?.data || null)
        }
      } catch {
        // Fallback to local calculation preview if offline
      }
    }, 180)
    return () => {
      cancelled = true
      clearTimeout(timer)
    }
  }, [principal, annualRate, tenureYears])

  const handleSelectType = (preset) => {
    setSelectedType(preset)
    setPrincipal(preset.defaultAmount)
    setAnnualRate(preset.defaultRate)
    setTenureYears(Math.min(4, preset.maxTenureYears))
  }

  const calculation = useMemo(() => {
    const months = tenureYears * 12
    const monthlyRate = annualRate / 12 / 100

    let emi = 0
    if (monthlyRate === 0) {
      emi = principal / months
    } else {
      const factor = Math.pow(1 + monthlyRate, months)
      emi = (principal * monthlyRate * factor) / (factor - 1)
    }

    const schedule = []
    let remaining = principal
    let totalInterest = 0
    for (let i = 1; i <= months; i++) {
      const interestPortion = remaining * monthlyRate
      let principalPortion = emi - interestPortion
      if (i === months) {
        principalPortion = remaining
      }
      remaining = Math.max(0, remaining - principalPortion)
      totalInterest += interestPortion
      schedule.push({
        installment: i,
        emi: Math.round(principalPortion + interestPortion),
        principal: Math.round(principalPortion),
        interest: Math.round(interestPortion),
        balance: Math.round(remaining),
      })
    }

    const totalPayable = principal + totalInterest
    const activeResult = serverCalc
      ? {
          monthlyEmi: Number(serverCalc.monthlyEmi),
          totalInterest: Number(serverCalc.totalInterestPayable),
          totalPayable: Number(serverCalc.totalPayable),
          months: serverCalc.tenureMonths,
          schedule: serverCalc.schedule.map((row) => ({
            installment: row.installmentNumber,
            dueDate: row.dueDate,
            emi: Number(row.emiAmount),
            principal: Number(row.principalComponent),
            interest: Number(row.interestComponent),
            balance: Number(row.closingPrincipal),
          })),
        }
      : {
          monthlyEmi: Math.round(emi),
          totalInterest: Math.round(totalInterest),
          totalPayable: Math.round(totalPayable),
          months,
          schedule,
        }

    return activeResult
  }, [principal, annualRate, tenureYears, serverCalc])

  const chartData = [
    { name: 'Principal Amount', value: principal },
    { name: 'Total Interest', value: calculation.totalInterest },
  ]
  const COLORS = ['#0F1F38', '#10B981']

  return (
    <div className="bg-white dark:bg-slate-900 rounded-3xl border border-slate-200/80 dark:border-slate-800 shadow-soft overflow-hidden">
      <div className="grid lg:grid-cols-12">
        {/* Left Controls */}
        <div className="lg:col-span-7 p-6 sm:p-8 space-y-6">
          <div className="flex items-center justify-between gap-4">
            <div>
              <span className="inline-flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wider text-emerald-600 dark:text-emerald-400">
                <Calculator className="w-3.5 h-3.5" /> Interactive Simulator
              </span>
              <h3 className="text-xl sm:text-2xl font-bold text-navy-900 dark:text-white mt-1">
                Calculate loan EMI &amp; repayment schedule
              </h3>
            </div>
          </div>

          {/* Segmented Loan Tabs */}
          <div className="flex flex-wrap gap-1.5 p-1.5 rounded-2xl bg-slate-100 dark:bg-slate-800/80">
            {LOAN_PRESETS.map((preset) => {
              const active = preset.id === selectedType.id
              return (
                <button
                  key={preset.id}
                  type="button"
                  onClick={() => handleSelectType(preset)}
                  className={`px-3.5 py-2 rounded-xl text-xs sm:text-sm font-semibold transition-all ${
                    active
                      ? 'bg-white dark:bg-slate-900 text-navy-900 dark:text-white shadow-sm'
                      : 'text-slate-600 dark:text-slate-400 hover:text-navy-900 dark:hover:text-white'
                  }`}
                >
                  {preset.label}
                </button>
              )
            })}
          </div>

          {/* Loan Amount Slider */}
          <div className="space-y-2.5">
            <div className="flex items-center justify-between">
              <label className="text-sm font-medium text-slate-600 dark:text-slate-300">Loan Amount</label>
              <span className="text-lg font-bold text-navy-900 dark:text-white">
                {formatCurrency(principal)}
              </span>
            </div>
            <input
              type="range"
              min={50000}
              max={selectedType.maxAmount}
              step={25000}
              value={principal}
              onChange={(e) => setPrincipal(Number(e.target.value))}
              className="w-full h-2 bg-slate-200 dark:bg-slate-700 rounded-lg appearance-none cursor-pointer accent-emerald-500"
            />
            <div className="flex justify-between text-xs text-slate-400">
              <span>₹50,000</span>
              <span>{formatCurrency(selectedType.maxAmount)}</span>
            </div>
          </div>

          {/* Interest Rate Slider */}
          <div className="space-y-2.5">
            <div className="flex items-center justify-between">
              <label className="text-sm font-medium text-slate-600 dark:text-slate-300">Annual Interest Rate</label>
              <span className="text-lg font-bold text-navy-900 dark:text-white">{annualRate.toFixed(1)}%</span>
            </div>
            <input
              type="range"
              min={0}
              max={24}
              step={0.1}
              value={annualRate}
              onChange={(e) => setAnnualRate(Number(e.target.value))}
              className="w-full h-2 bg-slate-200 dark:bg-slate-700 rounded-lg appearance-none cursor-pointer accent-emerald-500"
            />
            <div className="flex justify-between text-xs text-slate-400">
              <span>0% (Zero-interest promo)</span>
              <span>24%</span>
            </div>
          </div>

          {/* Tenure Slider */}
          <div className="space-y-2.5">
            <div className="flex items-center justify-between">
              <label className="text-sm font-medium text-slate-600 dark:text-slate-300">Loan Tenure</label>
              <span className="text-lg font-bold text-navy-900 dark:text-white">
                {tenureYears} {tenureYears === 1 ? 'Year' : 'Years'} ({calculation.months} EMIs)
              </span>
            </div>
            <input
              type="range"
              min={1}
              max={selectedType.maxTenureYears}
              step={1}
              value={tenureYears}
              onChange={(e) => setTenureYears(Number(e.target.value))}
              className="w-full h-2 bg-slate-200 dark:bg-slate-700 rounded-lg appearance-none cursor-pointer accent-emerald-500"
            />
            <div className="flex justify-between text-xs text-slate-400">
              <span>1 Year</span>
              <span>{selectedType.maxTenureYears} Years</span>
            </div>
          </div>
        </div>

        {/* Right Breakdown & Donut */}
        <div className="lg:col-span-5 bg-slate-50/80 dark:bg-slate-800/40 p-6 sm:p-8 flex flex-col justify-between border-t lg:border-t-0 lg:border-l border-slate-200/80 dark:border-slate-800">
          <div className="relative h-56 w-full">
            <ResponsiveContainer width="100%" height="100%">
              <PieChart>
                <Pie
                  data={chartData}
                  cx="50%"
                  cy="50%"
                  innerRadius={62}
                  outerRadius={86}
                  paddingAngle={3}
                  dataKey="value"
                  stroke="none"
                >
                  {chartData.map((entry, index) => (
                    <Cell key={entry.name} fill={COLORS[index % COLORS.length]} />
                  ))}
                </Pie>
                <Tooltip formatter={(v) => formatCurrency(v)} />
              </PieChart>
            </ResponsiveContainer>
            <div className="absolute inset-0 flex flex-col items-center justify-center pointer-events-none">
              <span className="text-xs font-medium text-slate-500 dark:text-slate-400">Monthly EMI</span>
              <span className="text-2xl font-extrabold text-navy-900 dark:text-white">
                {formatCurrency(calculation.monthlyEmi)}
              </span>
            </div>
          </div>

          <div className="space-y-3 mt-4 pt-4 border-t border-slate-200 dark:border-slate-700/70">
            <div className="flex items-center justify-between text-sm">
              <span className="flex items-center gap-2 text-slate-600 dark:text-slate-300">
                <span className="w-2.5 h-2.5 rounded-full bg-navy-800 dark:bg-navy-500" />
                Loan Principal
              </span>
              <span className="font-semibold text-navy-900 dark:text-white">{formatCurrency(principal)}</span>
            </div>
            <div className="flex items-center justify-between text-sm">
              <span className="flex items-center gap-2 text-slate-600 dark:text-slate-300">
                <span className="w-2.5 h-2.5 rounded-full bg-emerald-500" />
                Total Interest Payable
              </span>
              <span className="font-semibold text-emerald-600 dark:text-emerald-400">
                {formatCurrency(calculation.totalInterest)}
              </span>
            </div>
            <div className="flex items-center justify-between text-base pt-2 border-t border-slate-200 dark:border-slate-700/70">
              <span className="font-bold text-navy-900 dark:text-white">Total Payment</span>
              <span className="font-extrabold text-navy-900 dark:text-white">
                {formatCurrency(calculation.totalPayable)}
              </span>
            </div>
          </div>

          <div className="mt-6 flex flex-col gap-2.5">
            {!embedded && (
              <Link
                to={applyHref}
                className="w-full text-center py-3 px-4 rounded-xl bg-navy-900 hover:bg-navy-800 dark:bg-emerald-500 dark:hover:bg-emerald-600 text-white dark:text-navy-950 font-semibold text-sm transition"
              >
                Apply for {selectedType.label}
              </Link>
            )}
            <button
              type="button"
              onClick={() => setShowSchedule((s) => !s)}
              className="w-full inline-flex items-center justify-center gap-1.5 py-2.5 px-4 rounded-xl border border-slate-200 dark:border-slate-700 text-xs font-semibold text-slate-700 dark:text-slate-300 hover:bg-white dark:hover:bg-slate-800 transition"
            >
              {showSchedule ? 'Hide' : 'Preview'} Amortization Schedule
              {showSchedule ? <ChevronUp className="w-4 h-4" /> : <ChevronDown className="w-4 h-4" />}
            </button>
          </div>
        </div>
      </div>

      {showSchedule && (
        <div className="border-t border-slate-200 dark:border-slate-800 p-6 max-h-72 overflow-y-auto bg-slate-50/40 dark:bg-slate-900/60">
          <table className="w-full text-left text-xs sm:text-sm">
            <thead className="text-slate-500 dark:text-slate-400 border-b border-slate-200 dark:border-slate-800">
              <tr>
                <th className="py-2 font-semibold">Month</th>
                <th className="py-2 font-semibold">Due Date</th>
                <th className="py-2 font-semibold">EMI</th>
                <th className="py-2 font-semibold">Principal</th>
                <th className="py-2 font-semibold">Interest</th>
                <th className="py-2 font-semibold">Closing Balance</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-100 dark:divide-slate-800">
              {(showAllRows ? calculation.schedule : calculation.schedule.slice(0, 12)).map((row) => (
                <tr key={row.installment}>
                  <td className="py-2 font-medium text-navy-900 dark:text-white">#{row.installment}</td>
                  <td className="py-2 text-slate-400">{row.dueDate || '—'}</td>
                  <td className="py-2">{formatCurrency(row.emi)}</td>
                  <td className="py-2 text-emerald-600 dark:text-emerald-400">{formatCurrency(row.principal)}</td>
                  <td className="py-2 text-slate-500">{formatCurrency(row.interest)}</td>
                  <td className="py-2 font-medium">{formatCurrency(row.balance)}</td>
                </tr>
              ))}
            </tbody>
          </table>
          {calculation.schedule.length > 12 && (
            <div className="flex items-center justify-between text-xs text-slate-400 mt-3">
              <span>
                Showing {showAllRows ? calculation.schedule.length : 12} of {calculation.schedule.length} installments (backend BigDecimal schedule).
              </span>
              <button
                type="button"
                onClick={() => setShowAllRows((v) => !v)}
                className="font-semibold text-emerald-600 hover:underline"
              >
                {showAllRows ? 'Show first 12' : `Show all ${calculation.schedule.length}`}
              </button>
            </div>
          )}
        </div>
      )}
    </div>
  )
}
