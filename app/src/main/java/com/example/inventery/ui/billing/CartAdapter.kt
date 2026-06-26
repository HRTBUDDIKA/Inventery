package com.example.inventery.ui.billing

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.inventery.data.model.CartItem
import com.example.inventery.databinding.ItemCartBinding

class CartAdapter(
    private val onIncrement: (String) -> Unit,
    private val onDecrement: (String) -> Unit,
    private val onRemove: (String) -> Unit
) : ListAdapter<CartItem, CartAdapter.VH>(DIFF) {

    inner class VH(val b: ItemCartBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(item: CartItem) {
            b.tvName.text = item.product.name
            b.tvUnitPrice.text = "Rs. %.2f each".format(item.product.price)
            b.tvQty.text = item.quantity.toString()
            b.tvLineTotal.text = "Rs. %.2f".format(item.lineTotal)

            b.btnPlus.setOnClickListener { onIncrement(item.product.barcode) }
            b.btnMinus.setOnClickListener { onDecrement(item.product.barcode) }
            b.btnRemove.setOnClickListener { onRemove(item.product.barcode) }
        }
    }

    override fun onCreateViewHolder(p: ViewGroup, t: Int) =
        VH(ItemCartBinding.inflate(LayoutInflater.from(p.context), p, false))

    override fun onBindViewHolder(h: VH, pos: Int) = h.bind(getItem(pos))

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<CartItem>() {
            override fun areItemsTheSame(a: CartItem, b: CartItem) =
                a.product.barcode == b.product.barcode
            override fun areContentsTheSame(a: CartItem, b: CartItem) =
                a.quantity == b.quantity && a.lineTotal == b.lineTotal
        }
    }
}