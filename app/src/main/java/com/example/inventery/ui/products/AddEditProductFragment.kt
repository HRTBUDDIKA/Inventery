package com.example.inventery.ui.products

import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.findNavController
import androidx.navigation.fragment.navArgs
import com.example.inventery.data.model.Product
import com.example.inventery.databinding.FragmentAddEditProductBinding
import com.example.inventery.util.BarcodeGenerator

class AddEditProductFragment : Fragment() {

    private var _b: FragmentAddEditProductBinding? = null
    private val b get() = _b!!
    private val vm: ProductViewModel by viewModels()
    private val args: AddEditProductFragmentArgs by navArgs()
    private var existingProduct: Product? = null

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentAddEditProductBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        if (args.productId != -1) {
            // Edit mode – observe the product list and find the one we need
            vm.allProducts.observe(viewLifecycleOwner) { list ->
                list.find { it.id == args.productId }?.let { p ->
                    existingProduct = p
                    b.etName.setText(p.name)
                    b.etCategory.setText(p.category)
                    b.etPrice.setText(p.price.toString())
                    b.etStock.setText(p.stock.toString())
                    b.etUnit.setText(p.unit)
                    b.etBarcode.setText(p.barcode)
                }
            }
        } else {
            // New product – pre-fill a barcode
            b.etBarcode.setText(vm.generateBarcode())
        }

        b.btnGenerateBarcode.setOnClickListener {
            b.etBarcode.setText(vm.generateBarcode())
        }

        b.btnSave.setOnClickListener { save() }
    }

    private fun save() {
        val name = b.etName.text.toString().trim()
        val priceStr = b.etPrice.text.toString().trim()
        val stockStr = b.etStock.text.toString().trim()
        val barcode = b.etBarcode.text.toString().trim()

        if (name.isEmpty() || priceStr.isEmpty() || stockStr.isEmpty() || barcode.isEmpty()) {
            Toast.makeText(requireContext(), "Please fill all required fields", Toast.LENGTH_SHORT).show()
            return
        }

        val product = Product(
            id = existingProduct?.id ?: 0,
            name = name,
            category = b.etCategory.text.toString().trim().ifBlank { "General" },
            price = priceStr.toDoubleOrNull() ?: 0.0,
            stock = stockStr.toIntOrNull() ?: 0,
            unit = b.etUnit.text.toString().trim().ifBlank { "pcs" },
            barcode = barcode
        )

        if (existingProduct != null) vm.updateProduct(product)
        else vm.addProduct(product)

        Toast.makeText(requireContext(),
            if (existingProduct != null) "Product updated" else "Product added",
            Toast.LENGTH_SHORT).show()
        findNavController().navigateUp()
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}