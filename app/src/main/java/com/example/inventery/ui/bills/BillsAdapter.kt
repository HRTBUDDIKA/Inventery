package com.example.inventery.ui.bills

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.inventery.data.model.BillWithItems
import com.example.inventery.databinding.ItemBillBinding
import java.text.SimpleDateFormat
import java.util.*

class BillsAdapter(
    private val onClick: (Int) -> Unit
) : ListAdapter<BillWithItems, BillsAdapter.VH>(DIFF) {

    private val fmt = SimpleDateFormat("dd MMM yyyy  hh:mm a", Locale.getDefault())

    inner class VH(val b: ItemBillBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(bwi: BillWithItems) {
            b.tvBillNumber.text = bwi.bill.billNumber
            b.tvCustomer.text = bwi.bill.customerName
            b.tvDate.text = fmt.format(Date(bwi.bill.createdAt))
            b.tvItemCount.text = "${bwi.items.size} items"
            b.tvTotal.text = "Rs. %.2f".format(bwi.bill.totalAmount)
            b.root.setOnClickListener { onClick(bwi.bill.id) }
        }
    }

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemBillBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: VH, pos: Int) = h.bind(getItem(pos))

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<BillWithItems>() {
            override fun areItemsTheSame(a: BillWithItems, b: BillWithItems) =
                a.bill.id == b.bill.id
            override fun areContentsTheSame(a: BillWithItems, b: BillWithItems) =
                a.bill == b.bill && a.items == b.items
        }
    }
}