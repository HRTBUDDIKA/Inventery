// ─── ui/barcode/BarcodeFragment.kt ────────────────────────────────────────────
package com.example.inventery.ui.barcode

import android.content.Intent
import android.os.Bundle
import android.view.*
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.navigation.fragment.navArgs
import com.example.inventery.databinding.FragmentBarcodeBinding
import com.example.inventery.ui.products.ProductViewModel
import com.example.inventery.util.BarcodeExporter
import com.example.inventery.util.BarcodeGenerator

class BarcodeFragment : Fragment() {

    private var _b: FragmentBarcodeBinding? = null
    private val b get() = _b!!
    private val vm: ProductViewModel by viewModels()
    private val args: BarcodeFragmentArgs by navArgs()

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentBarcodeBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        vm.allProducts.observe(viewLifecycleOwner) { list ->
            val product = list.find { it.id == args.productId } ?: return@observe

            val label = "${product.name}  •  Rs. %.2f".format(product.price)
            val bitmap = BarcodeGenerator.generateBitmap(
                content = product.barcode,
                label = label,
                width = 900,
                height = 300
            )

            b.ivBarcode.setImageBitmap(bitmap)
            b.tvProductName.text = product.name
            b.tvBarcodeNumber.text = product.barcode
            b.tvPrice.text = "Rs. %.2f".format(product.price)

            // ── Download ─────────────────────────────────────────────────────
            b.btnDownload.setOnClickListener {
                val uri = BarcodeExporter.saveBarcodeImage(
                    requireContext(), bitmap, "barcode_${product.barcode}"
                )
                if (uri != null)
                    Toast.makeText(requireContext(), "Saved to Pictures/INVentery", Toast.LENGTH_LONG).show()
                else
                    Toast.makeText(requireContext(), "Failed to save", Toast.LENGTH_SHORT).show()
            }

            // ── Share / Print ─────────────────────────────────────────────────
            b.btnShare.setOnClickListener {
                val uri = BarcodeExporter.getBarcodeShareUri(
                    requireContext(), bitmap, "barcode_${product.barcode}"
                )
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_TEXT, "Barcode for ${product.name}: ${product.barcode}")
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(intent, "Share or print barcode"))
            }

            // ── Print ─────────────────────────────────────────────────────────
            b.btnPrint.setOnClickListener {
                // Opens share sheet; user can choose a print app / Google Cloud Print
                val uri = BarcodeExporter.getBarcodeShareUri(
                    requireContext(), bitmap, "barcode_${product.barcode}"
                )
                val printIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "image/png"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                startActivity(Intent.createChooser(printIntent, "Print barcode"))
            }
        }
    }

    override fun onDestroyView() { super.onDestroyView(); _b = null }
}