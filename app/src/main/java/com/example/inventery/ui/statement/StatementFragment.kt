package com.example.inventery.ui.statement

import android.app.DatePickerDialog
import android.content.Intent
import android.os.Bundle
import android.view.*
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.inventery.databinding.FragmentStatementBinding
import com.example.inventery.databinding.ItemTopProductBinding
import androidx.recyclerview.widget.RecyclerView
import com.github.mikephil.charting.charts.BarChart
import com.github.mikephil.charting.data.*
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter
import java.text.SimpleDateFormat
import java.util.*

class StatementFragment : Fragment() {

    private var _b: FragmentStatementBinding? = null
    private val b get() = _b!!
    private val vm: StatementViewModel by viewModels()

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentStatementBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        // Weekly chart
        vm.allBills.observe(viewLifecycleOwner) { bills ->
            val weekly = vm.weeklyRevenue(bills)
            setupBarChart(b.barChart, weekly)
        }

        // Today quick metrics
        vm.todayRevenue.observe(viewLifecycleOwner) {
            b.tvTodayRevenue.text = "Rs. %.2f".format(it)
        }
        vm.todayBillCount.observe(viewLifecycleOwner) {
            b.tvTodayBills.text = "$it bills"
        }
        vm.allProducts.observe(viewLifecycleOwner) {
            b.tvTotalProducts.text = "${it.size} products"
        }
        vm.lowStockProducts.observe(viewLifecycleOwner) {
            b.tvLowStock.text = "${it.size} low stock"
        }

        // Date-specific statement
        val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        vm.selectedDateMs.observe(viewLifecycleOwner) { ms ->
            b.tvStatementDate.text = fmt.format(Date(ms))
        }

        val topAdapter = TopProductAdapter()
        b.recyclerTopProducts.layoutManager = LinearLayoutManager(requireContext())
        b.recyclerTopProducts.adapter = topAdapter

        vm.dayBills.observe(viewLifecycleOwner) { bills ->
            val totalRevenue = bills.sumOf { it.bill.totalAmount }
            val totalItems = bills.sumOf { bwi -> bwi.items.sumOf { it.quantity } }
            val avgBill = if (bills.isEmpty()) 0.0 else totalRevenue / bills.size

            b.tvDayRevenue.text = "Rs. %.2f".format(totalRevenue)
            b.tvDayBills.text = "${bills.size}"
            b.tvDayItems.text = "$totalItems"
            b.tvDayAvg.text = "Rs. %.2f".format(avgBill)

            val topProducts = vm.productSales(bills).entries.take(10)
                .map { it.key to it.value }
            topAdapter.submitList(topProducts)
        }

        b.btnPickDate.setOnClickListener { pickDate() }

        b.btnExport.setOnClickListener { exportDayStatement() }
    }

    private fun pickDate() {
        val cal = Calendar.getInstance().apply { timeInMillis = vm.selectedDateMs.value ?: timeInMillis }
        DatePickerDialog(requireContext(), { _, y, m, d ->
            cal.set(y, m, d)
            cal.set(Calendar.HOUR_OF_DAY, 0); cal.set(Calendar.MINUTE, 0)
            cal.set(Calendar.SECOND, 0);       cal.set(Calendar.MILLISECOND, 0)
            vm.setSelectedDate(cal.timeInMillis)
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    private fun setupBarChart(chart: BarChart, values: List<Float>) {
        val days = listOf("6d ago","5d","4d","3d","2d","Yesterday","Today")
        val entries = values.mapIndexed { i, v -> BarEntry(i.toFloat(), v) }
        val dataSet = BarDataSet(entries, "Revenue (Rs.)").apply {
            color = requireContext().getColor(com.google.android.material.R.color.design_default_color_primary)
            valueTextSize = 9f
        }
        chart.data = BarData(dataSet)
        chart.xAxis.valueFormatter = IndexAxisValueFormatter(days)
        chart.xAxis.granularity = 1f
        chart.xAxis.position = com.github.mikephil.charting.components.XAxis.XAxisPosition.BOTTOM
        chart.axisRight.isEnabled = false
        chart.description.isEnabled = false
        chart.legend.isEnabled = false
        chart.animateY(600)
        chart.invalidate()
    }

    private fun exportDayStatement() {
        val bills = vm.dayBills.value ?: return
        if (bills.isEmpty()) return
        val fmt = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
        val date = fmt.format(Date(vm.selectedDateMs.value ?: System.currentTimeMillis()))
        val text = buildString {
            appendLine("Daily Statement — $date")
            appendLine("════════════════════════")
            appendLine("Total Revenue: Rs. %.2f".format(bills.sumOf { it.bill.totalAmount }))
            appendLine("Total Bills: ${bills.size}")
            appendLine()
            appendLine("Bills:")
            bills.forEach { bwi ->
                appendLine("  ${bwi.bill.billNumber}  ${bwi.bill.customerName}  Rs. %.2f"
                    .format(bwi.bill.totalAmount))
            }
            appendLine()
            appendLine("Top Products:")
            vm.productSales(bills).entries.take(10).forEach { (name, qty) ->
                appendLine("  $name — $qty units")
            }
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
            putExtra(Intent.EXTRA_SUBJECT, "INVentery Statement — $date")
        }
        startActivity(Intent.createChooser(intent, "Export statement"))
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}

class TopProductAdapter : RecyclerView.Adapter<TopProductAdapter.VH>() {
    private var items: List<Pair<String, Int>> = emptyList()
    fun submitList(list: List<Pair<String, Int>>) { items = list; notifyDataSetChanged() }

    inner class VH(val b: ItemTopProductBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(
        ItemTopProductBinding.inflate(LayoutInflater.from(p.context), p, false)
    )
    override fun onBindViewHolder(h: VH, pos: Int) {
        h.b.tvProductName.text = items[pos].first
        h.b.tvQtySold.text = "${items[pos].second} units"
    }
    override fun getItemCount() = items.size
}