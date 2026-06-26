package com.example.inventery.ui.products

import android.os.Bundle
import android.view.*
import androidx.appcompat.widget.SearchView
import androidx.core.view.MenuHost
import androidx.core.view.MenuProvider
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Lifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.*
import com.example.inventery.R
import com.example.inventery.databinding.FragmentProductsBinding
import com.example.inventery.databinding.ItemProductBinding
import com.example.inventery.data.model.Product
import com.google.android.material.dialog.MaterialAlertDialogBuilder

class ProductsFragment : Fragment() {

    private var _binding: FragmentProductsBinding? = null
    private val binding get() = _binding!!
    private val vm: ProductViewModel by viewModels()

    override fun onCreateView(i: LayoutInflater, c: ViewGroup?, s: Bundle?): View {
        _binding = FragmentProductsBinding.inflate(i, c, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        val adapter = ProductAdapter(
            onEdit = { product ->
                findNavController().navigate(
                    ProductsFragmentDirections.actionProductsToAddEdit(product.id)
                )
            },
            onDelete = { product ->
                MaterialAlertDialogBuilder(requireContext())
                    .setTitle("Delete ${product.name}?")
                    .setMessage("This cannot be undone.")
                    .setPositiveButton("Delete") { _, _ -> vm.deleteProduct(product) }
                    .setNegativeButton("Cancel", null)
                    .show()
            },
            onBarcode = { product ->
                findNavController().navigate(
                    ProductsFragmentDirections.actionProductsToBarcode(product.id)
                )
            }
        )

        binding.recyclerProducts.layoutManager = LinearLayoutManager(requireContext())
        binding.recyclerProducts.adapter = adapter

        vm.searchResults.observe(viewLifecycleOwner) { products ->
            adapter.submitList(products)
            binding.emptyState.visibility = if (products.isEmpty()) View.VISIBLE else View.GONE
        }

        binding.fabAddProduct.setOnClickListener {
            findNavController().navigate(
                ProductsFragmentDirections.actionProductsToAddEdit(-1)
            )
        }

        // Search menu
        val menuHost: MenuHost = requireActivity()
        menuHost.addMenuProvider(object : MenuProvider {
            override fun onCreateMenu(menu: Menu, inflater: MenuInflater) {
                inflater.inflate(R.menu.menu_products, menu)
                val search = menu.findItem(R.id.action_search).actionView as SearchView
                search.setOnQueryTextListener(object : SearchView.OnQueryTextListener {
                    override fun onQueryTextSubmit(q: String?) = false
                    override fun onQueryTextChange(q: String?): Boolean {
                        vm.setSearchQuery(q.orEmpty()); return true
                    }
                })
            }
            override fun onMenuItemSelected(item: MenuItem) = false
        }, viewLifecycleOwner, Lifecycle.State.RESUMED)
    }

    override fun onDestroyView() { super.onDestroyView(); _binding = null }
}