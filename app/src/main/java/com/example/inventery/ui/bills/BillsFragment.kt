package com.example.inventery.ui.bills

import android.app.DatePickerDialog
import android.os.Bundle
import android.view.*
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.inventery.databinding.FragmentBillsBinding
import java.text.SimpleDateFormat
import java.util.*

class BillsFragment : Fragment() {

    private var _b: FragmentBillsBinding? = null
    private val b get() = _b!!
    private val vm: BillsViewModel by viewModels()

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentBillsBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val adapter = BillsAdapter { billId ->
            findNavController().navigate(
                BillsFragmentDirections.actionBillsToBillDetail(billId)
            )
        }
        b.recyclerBills.layoutManager = LinearLayoutManager(requireContext())
        b.recyclerBills.adapter = adapter

        vm.filteredBills.observe(viewLifecycleOwner) { bills ->
            adapter.submitList(bills)
            b.tvEmpty.visibility = if (bills.isEmpty()) View.VISIBLE else View.GONE
            b.tvBillCount.text = "${bills.size} bills"
            b.tvTotalRevenue.text = "Rs. %.2f".format(bills.sumOf { it.bill.totalAmount })
        }

        b.btnFilterDate.setOnClickListener { pickDate() }
        b.btnClearFilter.setOnClickListener {
            vm.setDateFilter(null)
            b.tvFilterLabel.text = "All bills"
        }
    }

    private fun pickDate() {
        val cal = Calendar.getInstance()
        DatePickerDialog(requireContext(), { _, y, m, d ->
            cal.set(y, m, d)
            vm.setDateFilter(cal.timeInMillis)
            b.tvFilterLabel.text = SimpleDateFormat("dd MMM yyyy", Locale.getDefault())
                .format(cal.time)
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}