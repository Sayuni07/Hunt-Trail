package ca.gbc.comp3074.shaikh.hunttrail.ui

import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.core.os.bundleOf
import androidx.core.widget.doAfterTextChanged
import androidx.fragment.app.Fragment
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import ca.gbc.comp3074.shaikh.hunttrail.R
import ca.gbc.comp3074.shaikh.hunttrail.data.HuntRepository
import ca.gbc.comp3074.shaikh.hunttrail.data.tagNames
import ca.gbc.comp3074.shaikh.hunttrail.data.PointWithTags
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.textfield.TextInputEditText
import kotlinx.coroutines.launch

class HuntListFragment : Fragment(R.layout.fragment_hunt_list) {

    private val repo by lazy { HuntRepository.get(requireContext()) }

    private lateinit var adapter: PointAdapter
    private lateinit var tvEmpty: TextView
    private lateinit var tvCount: TextView

    private var allPoints: List<PointWithTags> = emptyList()
    private var searchText = ""
    private var selectedTag: String? = null
    private var sortByRating = false

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)


        adapter = PointAdapter { item ->
            findNavController().navigate(
                R.id.action_huntList_to_details,
                bundleOf("pointId" to item.point.id)
            )
        }

        val recycler = view.findViewById<RecyclerView>(R.id.rvPoints)
        recycler.layoutManager = LinearLayoutManager(requireContext())
        recycler.adapter = adapter
        tvEmpty = view.findViewById(R.id.tvEmpty)
        tvCount = view.findViewById(R.id.tvCount)


        val btnSort = view.findViewById<MaterialButton>(R.id.btnSort)
        btnSort.text = if (sortByRating) "Sort: Rating" else "Sort: A-Z"
        btnSort.setOnClickListener {
            sortByRating = !sortByRating
            btnSort.text = if (sortByRating) "Sort: Rating" else "Sort: A-Z"
            applyFilter()
        }


        view.findViewById<TextInputEditText>(R.id.etSearch).doAfterTextChanged {
            searchText = it?.toString().orEmpty()
            applyFilter()
        }


        val chipGroup = view.findViewById<ChipGroup>(R.id.chipGroupTags)
        chipGroup.setOnCheckedStateChangeListener { group, checkedIds ->
            val id = checkedIds.firstOrNull()
            selectedTag = if (id == null || id == R.id.chipAll) {
                null
            } else {
                group.findViewById<Chip>(id)?.text?.toString()
            }
            applyFilter()
        }


        view.findViewById<FloatingActionButton>(R.id.fabAdd).setOnClickListener {
            findNavController().navigate(R.id.action_huntList_to_addEdit)
        }


        viewLifecycleOwner.lifecycleScope.launch {
            viewLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                launch {
                    repo.points.collect { points ->
                        allPoints = points
                        applyFilter()
                    }
                }
                launch {
                    repo.tags.collect { tags ->
                        buildTagChips(chipGroup, tags.map { it.name })
                    }
                }
            }
        }
    }


    private fun buildTagChips(group: ChipGroup, names: List<String>) {
        val keep = selectedTag
        while (group.childCount > 1) group.removeViewAt(1)   // index 0 is "All"

        var restored = false
        names.forEach { name ->
            val chip = layoutInflater.inflate(R.layout.chip_filter, group, false) as Chip
            chip.id = View.generateViewId()
            chip.text = name
            group.addView(chip)
            if (name == keep) {
                chip.isChecked = true
                restored = true
            }
        }
        if (!restored) group.check(R.id.chipAll)
    }


    private fun applyFilter() {
        val query = searchText.trim().lowercase()
        val result = allPoints.filter { item ->
            val tags = item.tagNames
            val matchesText = query.isEmpty() ||
                    item.point.name.lowercase().contains(query) ||
                    tags.any { it.contains(query) }
            val matchesTag = selectedTag == null || selectedTag in tags
            matchesText && matchesTag
        }

        val sorted = if (sortByRating) {
            result.sortedWith(compareByDescending<PointWithTags> { it.point.rating }
                .thenBy { it.point.name.lowercase() })
        } else {
            result.sortedBy { it.point.name.lowercase() }
        }

        adapter.submit(sorted)
        tvCount.text = if (sorted.size == 1) "1 point" else "${sorted.size} points"
        tvEmpty.visibility = if (result.isEmpty()) View.VISIBLE else View.GONE
    }
}