package com.example.inventery.ui.products

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.ListAdapter
import androidx.recyclerview.widget.RecyclerView
import com.example.inventery.data.model.Product
import com.example.inventery.databinding.ItemProductBinding

class ProductAdapter(
    private val onEdit: (Product) -> Unit,
    private val onDelete: (Product) -> Unit,
    private val onBarcode: (Product) -> Unit
) : ListAdapter<Product, ProductAdapter.VH>(DIFF) {

    inner class VH(val b: ItemProductBinding) : RecyclerView.ViewHolder(b.root) {
        fun bind(p: Product) {
            b.tvProductName.text = p.name
            b.tvBarcode.text = p.barcode
            b.tvPrice.text = "Rs. %.2f".format(p.price)
            b.tvStock.text = "${p.stock} ${p.unit}"
            b.tvCategory.text = p.category

            val ctx = b.root.context
            if (p.stock <= 5) {
                b.chipStock.setChipBackgroundColorResource(
                    com.google.android.material.R.color.design_error)
                b.tvStock.setTextColor(ctx.getColor(android.R.color.holo_red_dark))
            } else {
                b.chipStock.setChipBackgroundColorResource(
                    com.google.android.material.R.color.design_default_color_background)
            }

            b.btnEdit.setOnClickListener { onEdit(p) }
            b.btnDelete.setOnClickListener { onDelete(p) }
            b.btnBarcode.setOnClickListener { onBarcode(p) }
        }
    }

    override fun onCreateViewHolder(p: ViewGroup, t: Int) = VH(
        ItemProductBinding.inflate(LayoutInflater.from(p.context), p, false)
    )
    override fun onBindViewHolder(h: VH, pos: Int) = h.bind(getItem(pos))

    companion object {
        val DIFF = object : DiffUtil.ItemCallback<Product>() {
            override fun areItemsTheSame(a: Product, b: Product) = a.id == b.id
            override fun areContentsTheSame(a: Product, b: Product) = a == b
        }
    }
}