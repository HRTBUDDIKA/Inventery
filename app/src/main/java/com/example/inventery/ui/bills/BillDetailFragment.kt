package com.example.inventery.ui.bills

import android.content.Intent
import android.os.Bundle
import android.view.*
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.navArgs
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.inventery.databinding.FragmentBillDetailBinding
import com.example.inventery.databinding.ItemBillDetailLineBinding
import androidx.recyclerview.widget.RecyclerView
import com.example.inventery.data.model.BillItem
import java.text.SimpleDateFormat
import java.util.*

class BillDetailFragment : Fragment() {

    private var _b: FragmentBillDetailBinding? = null
    private val b get() = _b!!
    private val vm: BillsViewModel by viewModels()
    private val args: BillDetailFragmentArgs by navArgs()

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentBillDetailBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        val fmt = SimpleDateFormat("dd MMM yyyy  hh:mm a", Locale.getDefault())

        vm.allBills.observe(viewLifecycleOwner) { bills ->
            val bwi = bills.find { it.bill.id == args.billId } ?: return@observe

            b.tvBillNumber.text = bwi.bill.billNumber
            b.tvCustomer.text = "Customer: ${bwi.bill.customerName}"
            b.tvDate.text = fmt.format(Date(bwi.bill.createdAt))
            b.tvTotal.text = "Rs. %.2f".format(bwi.bill.totalAmount)

            val lineAdapter = BillLineAdapter(bwi.items)
            b.recyclerLines.layoutManager = LinearLayoutManager(requireContext())
            b.recyclerLines.adapter = lineAdapter

            b.btnShare.setOnClickListener {
                val text = buildBillText(bwi.bill.billNumber, bwi.bill.customerName,
                    fmt.format(Date(bwi.bill.createdAt)), bwi.items, bwi.bill.totalAmount)
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, text)
                }
                startActivity(Intent.createChooser(intent, "Share bill"))
            }
        }
    }

    private fun buildBillText(
        billNo: String, customer: String, date: String,
        items: List<BillItem>, total: Double
    ): String = buildString {
        appendLine("═══════════════════════")
        appendLine("      INVentery")
        appendLine("═══════════════════════")
        appendLine("Bill: $billNo")
        appendLine("Customer: $customer")
        appendLine("Date: $date")
        appendLine("───────────────────────")
        items.forEach { item ->
            appendLine("${item.productName}")
            appendLine("  ${item.quantity} x Rs.%.2f = Rs.%.2f".format(item.unitPrice, item.totalPrice))
        }
        appendLine("───────────────────────")
        appendLine("TOTAL:  Rs.%.2f".format(total))
        appendLine("═══════════════════════")
        appendLine("Thank you for shopping!")
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}

class BillLineAdapter(private val items: List<BillItem>) :
    RecyclerView.Adapter<BillLineAdapter.VH>() {

    inner class VH(val b: ItemBillDetailLineBinding) : RecyclerView.ViewHolder(b.root)

    override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(
        ItemBillDetailLineBinding.inflate(LayoutInflater.from(p.context), p, false)
    )

    override fun onBindViewHolder(h: VH, pos: Int) {
        val item = items[pos]
        h.b.tvItemName.text = item.productName
        h.b.tvQty.text = "× ${item.quantity}"
        h.b.tvUnitPrice.text = "Rs. %.2f".format(item.unitPrice)
        h.b.tvLineTotal.text = "Rs. %.2f".format(item.totalPrice)
    }

    override fun getItemCount() = items.size
}