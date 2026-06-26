package com.example.inventery.ui.billing

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Size
import android.view.*
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.*
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.inventery.databinding.FragmentBillingBinding
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

class BillingFragment : Fragment() {

    private var _b: FragmentBillingBinding? = null
    private val b get() = _b!!
    private val vm: BillingViewModel by viewModels()

    private lateinit var cameraExecutor: ExecutorService
    private var lastScannedBarcode = ""     // debounce same code
    private var isScanningPaused = false

    // ── Camera permission ─────────────────────────────────────────────────────
    private val requestPermission = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) startCamera() else
            Toast.makeText(requireContext(), "Camera permission needed for scanning", Toast.LENGTH_LONG).show()
    }

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _b = FragmentBillingBinding.inflate(i, c, false); return b.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        cameraExecutor = Executors.newSingleThreadExecutor()

        // Camera
        if (ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.CAMERA)
            == PackageManager.PERMISSION_GRANTED
        ) startCamera()
        else requestPermission.launch(Manifest.permission.CAMERA)

        // Cart recycler
        val cartAdapter = CartAdapter(
            onIncrement = { vm.incrementQty(it) },
            onDecrement = { vm.decrementQty(it) },
            onRemove    = { vm.removeFromCart(it) }
        )
        b.recyclerCart.layoutManager = LinearLayoutManager(requireContext())
        b.recyclerCart.adapter = cartAdapter

        // Manual barcode entry
        b.btnManualAdd.setOnClickListener {
            val code = b.etManualBarcode.text.toString().trim()
            if (code.isNotEmpty()) {
                vm.lookupBarcode(code)
                b.etManualBarcode.text?.clear()
            }
        }

        // Observe cart
        vm.cartItems.observe(viewLifecycleOwner) { items ->
            cartAdapter.submitList(items.toList())
            b.tvEmptyCart.visibility = if (items.isEmpty()) View.VISIBLE else View.GONE
        }

        vm.cartTotal.observe(viewLifecycleOwner) { total ->
            b.tvTotal.text = "Total: Rs. %.2f".format(total)
        }

        vm.cartItemCount.observe(viewLifecycleOwner) { count ->
            b.tvItemCount.text = "$count items"
        }

        // Scan results
        vm.scanResult.observe(viewLifecycleOwner) { result ->
            when (result) {
                is BillingViewModel.ScanResult.Found ->
                    Toast.makeText(requireContext(), "Added: ${result.product.name}", Toast.LENGTH_SHORT).show()
                is BillingViewModel.ScanResult.NotFound ->
                    Toast.makeText(requireContext(), "Product not found: ${result.barcode}", Toast.LENGTH_SHORT).show()
                is BillingViewModel.ScanResult.Duplicate ->
                    Toast.makeText(requireContext(), "Quantity updated", Toast.LENGTH_SHORT).show()
            }
        }

        // Finalize
        b.btnFinalizeBill.setOnClickListener { showFinalizeDialog() }
        b.btnClearCart.setOnClickListener {
            MaterialAlertDialogBuilder(requireContext())
                .setTitle("Clear cart?")
                .setPositiveButton("Clear") { _, _ -> vm.clearCart() }
                .setNegativeButton("Cancel", null).show()
        }

        vm.billFinalized.observe(viewLifecycleOwner) { billNumber ->
            if (billNumber != null)
                Toast.makeText(requireContext(), "$billNumber saved!", Toast.LENGTH_LONG).show()
        }
    }

    private fun showFinalizeDialog() {
        val items = vm.cartItems.value
        if (items.isNullOrEmpty()) {
            Toast.makeText(requireContext(), "Cart is empty", Toast.LENGTH_SHORT).show(); return
        }
        val input = android.widget.EditText(requireContext()).apply {
            hint = "Customer name (optional)"
            setPadding(48, 24, 48, 8)
        }
        MaterialAlertDialogBuilder(requireContext())
            .setTitle("Finalize bill")
            .setMessage("Total: Rs. %.2f".format(vm.cartTotal.value ?: 0.0))
            .setView(input)
            .setPositiveButton("Save bill") { _, _ ->
                vm.finalizeBill(input.text.toString())
            }
            .setNegativeButton("Cancel", null)
            .show()
    }

    // ── CameraX ───────────────────────────────────────────────────────────────

    private fun startCamera() {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(requireContext())
        cameraProviderFuture.addListener({
            val cameraProvider = cameraProviderFuture.get()

            val preview = Preview.Builder().build()
                .also { it.setSurfaceProvider(b.cameraPreview.surfaceProvider) }

            val imageAnalysis = ImageAnalysis.Builder()
                .setTargetResolution(Size(1280, 720))
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()

            imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->
                if (!isScanningPaused) analyzeImage(imageProxy)
                else imageProxy.close()
            }

            try {
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    viewLifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    imageAnalysis
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }, ContextCompat.getMainExecutor(requireContext()))
    }

    @androidx.annotation.OptIn(ExperimentalGetImage::class)
    private fun analyzeImage(imageProxy: ImageProxy) {
        val mediaImage = imageProxy.image ?: run { imageProxy.close(); return }
        val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
        val scanner = BarcodeScanning.getClient()

        scanner.process(image)
            .addOnSuccessListener { barcodes ->
                for (barcode in barcodes) {
                    if (barcode.format == Barcode.FORMAT_CODE_128 ||
                        barcode.format == Barcode.FORMAT_EAN_13 ||
                        barcode.format == Barcode.FORMAT_EAN_8 ||
                        barcode.format == Barcode.FORMAT_QR_CODE
                    ) {
                        val value = barcode.rawValue ?: continue
                        if (value != lastScannedBarcode) {
                            lastScannedBarcode = value
                            isScanningPaused = true
                            requireActivity().runOnUiThread {
                                vm.lookupBarcode(value)
                                // Resume scanning after 2 seconds
                                b.root.postDelayed({
                                    lastScannedBarcode = ""
                                    isScanningPaused = false
                                }, 2000)
                            }
                        }
                        break
                    }
                }
            }
            .addOnCompleteListener { imageProxy.close() }
    }

    override fun onDestroyView() {
        super.onDestroyView()
        cameraExecutor.shutdown()
        _b = null
    }
}