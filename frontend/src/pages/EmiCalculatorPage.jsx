import DashboardLayout from '../components/DashboardLayout'
import EmiCalculatorWidget from '../components/EmiCalculatorWidget'

export default function EmiCalculatorPage() {
  return (
    <DashboardLayout
      title="EMI Calculator"
      subtitle="Reducing-balance fixed-rate EMI simulator and amortization schedule"
    >
      <EmiCalculatorWidget embedded />
    </DashboardLayout>
  )
}
