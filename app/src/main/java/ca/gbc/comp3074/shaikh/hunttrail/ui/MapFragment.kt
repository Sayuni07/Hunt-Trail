package ca.gbc.comp3074.shaikh.hunttrail.ui

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import ca.gbc.comp3074.shaikh.hunttrail.R
import ca.gbc.comp3074.shaikh.hunttrail.data.HuntRepository
import ca.gbc.comp3074.shaikh.hunttrail.data.PointOfInterest
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.GoogleMap
import com.google.android.gms.maps.OnMapReadyCallback
import com.google.android.gms.maps.SupportMapFragment
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.android.gms.maps.model.MarkerOptions
import com.google.android.material.button.MaterialButton
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale

// Full-screen Google Map (FR7).
// Opened from Details -> zooms to that point.
// Opened from the bottom bar -> shows every point as a marker.
class MapFragment : Fragment(R.layout.fragment_map), OnMapReadyCallback {

    private val repo by lazy { HuntRepository.get(requireContext()) }

    private var map: GoogleMap? = null
    private var pointId = -1
    private var selected: PointOfInterest? = null     // point shown in the card
    private var myLocation: Location? = null          // from the Fused Location Provider

    private lateinit var tvName: TextView
    private lateinit var tvAddress: TextView
    private lateinit var tvDistance: TextView
    private lateinit var btnDirections: MaterialButton

    // Asks the user for location permission (runtime permission, Android 6+)
    private val locationPermission =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { result ->
            if (!isAdded) return@registerForActivityResult
            if (result.values.any { it }) {
                enableMyLocation()
            } else {
                Toast.makeText(
                    requireContext(),
                    "Location permission denied - your position won't be shown",
                    Toast.LENGTH_LONG
                ).show()
            }
        }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        pointId = arguments?.getInt("pointId", -1) ?: -1
        tvName = view.findViewById(R.id.tvMapName)
        tvAddress = view.findViewById(R.id.tvMapAddress)
        tvDistance = view.findViewById(R.id.tvDistance)
        btnDirections = view.findViewById(R.id.btnMapDirections)

        tvName.text = "Loading map..."

        // The map loads in the background and calls onMapReady when it's ready
        val mapFragment = childFragmentManager.findFragmentById(R.id.mapView) as SupportMapFragment
        mapFragment.getMapAsync(this)
    }

    override fun onMapReady(googleMap: GoogleMap) {
        map = googleMap
        googleMap.uiSettings.isZoomControlsEnabled = true

        // Keep the Google logo and buttons above our info card
        val root = view ?: return
        val card = root.findViewById<View>(R.id.cardInfo)
        card.post {
            if (!isAdded) return@post
            val bottom = card.height + (32 * resources.displayMetrics.density).toInt()
            googleMap.setPadding(0, 0, 0, bottom)
        }

        // Tapping a marker shows that point in the card
        googleMap.setOnMarkerClickListener { marker ->
            (marker.tag as? PointOfInterest)?.let { showPoint(it) }
            false   // false = also do the default (center + show title)
        }

        // Load the points from Room and add a marker for each one with coordinates
        viewLifecycleOwner.lifecycleScope.launch {
            val points = repo.points.first().map { it.point }
            val onMap = points.filter { it.latitude != null && it.longitude != null }

            onMap.forEach { p ->
                val marker = googleMap.addMarker(
                    MarkerOptions()
                        .position(LatLng(p.latitude!!, p.longitude!!))
                        .title(p.name)
                        .snippet(p.address)
                )
                marker?.tag = p   // remember which point this marker is
            }

            val focus = points.find { it.id == pointId }
            when {
                // Came from Details: zoom to that point
                focus != null && focus.latitude != null && focus.longitude != null -> {
                    googleMap.moveCamera(
                        CameraUpdateFactory.newLatLngZoom(LatLng(focus.latitude, focus.longitude), 15f)
                    )
                    showPoint(focus)
                }
                // Point has no coordinates (address not found when saved)
                focus != null -> {
                    googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(TORONTO, 11f))
                    showPoint(focus)
                    Toast.makeText(requireContext(), "This point has no map location yet", Toast.LENGTH_SHORT).show()
                }
                // Opened from the bottom bar: fit all markers on screen
                else -> {
                    showAll(points.size, onMap.size)
                    googleMap.setOnMapLoadedCallback { fitAll(googleMap, onMap) }
                }
            }
        }

        askForLocation()
    }

    private fun fitAll(googleMap: GoogleMap, points: List<PointOfInterest>) {
        if (!isAdded) return
        when (points.size) {
            0 -> googleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(TORONTO, 11f))
            1 -> googleMap.moveCamera(
                CameraUpdateFactory.newLatLngZoom(LatLng(points[0].latitude!!, points[0].longitude!!), 14f)
            )
            else -> {
                val bounds = LatLngBounds.builder()
                points.forEach { bounds.include(LatLng(it.latitude!!, it.longitude!!)) }
                val padding = (48 * resources.displayMetrics.density).toInt()
                googleMap.moveCamera(CameraUpdateFactory.newLatLngBounds(bounds.build(), padding))
            }
        }
    }

    // Card shows one point + distance + directions
    private fun showPoint(p: PointOfInterest) {
        selected = p
        tvName.text = p.name
        tvAddress.text = p.address
        btnDirections.text = "Get Directions"
        btnDirections.setOnClickListener { MapsIntents.openDirections(requireContext(), p.address) }
        updateDistance()
    }

    // Card when no point is selected
    private fun showAll(total: Int, onMap: Int) {
        selected = null
        tvName.text = "All hunt points"
        tvAddress.text = "$onMap of $total points on the map - tap a marker"
        tvDistance.visibility = View.GONE
        btnDirections.text = "Open in Google Maps"
        btnDirections.setOnClickListener { MapsIntents.openLocation(requireContext(), "Toronto, ON") }
    }

    // "2.3 km from you" using the device location
    private fun updateDistance() {
        val lat = selected?.latitude
        val lng = selected?.longitude
        val me = myLocation
        if (lat == null || lng == null || me == null) {
            tvDistance.visibility = View.GONE
            return
        }
        val result = FloatArray(1)
        Location.distanceBetween(me.latitude, me.longitude, lat, lng, result)
        tvDistance.text = String.format(Locale.US, "%.1f km from you", result[0] / 1000f)
        tvDistance.visibility = View.VISIBLE
    }

    private fun hasLocationPermission(): Boolean {
        val ctx = requireContext()
        return ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_FINE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(ctx, Manifest.permission.ACCESS_COARSE_LOCATION) ==
                PackageManager.PERMISSION_GRANTED
    }

    private fun askForLocation() {
        if (hasLocationPermission()) {
            enableMyLocation()
        } else {
            locationPermission.launch(
                arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION)
            )
        }
    }

    // Blue dot + "my location" button on the map, and the current position for distances
    @SuppressLint("MissingPermission")   // we check the permission on the first line
    private fun enableMyLocation() {
        if (!hasLocationPermission()) return
        map?.isMyLocationEnabled = true

        LocationServices.getFusedLocationProviderClient(requireActivity())
            .getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, null)
            .addOnSuccessListener { location ->
                if (location != null && view != null) {
                    myLocation = location
                    updateDistance()
                }
            }
    }

    companion object {
        private val TORONTO = LatLng(43.6532, -79.3832)
    }
}