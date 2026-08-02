package com.ecorecover.app.presentation.screens.orders

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ecorecover.app.data.model.AppointmentData
import com.ecorecover.app.presentation.common.LoadingScreen
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.*

// Easily customizable simulation coordinates
val pickupLatLng = LatLng(21.1458, 79.0882) // Nagpur Seller Location
val recyclerLatLng = LatLng(21.1200, 79.0500) // Nagpur Recycler Hub / Start Location

// Nagpur route path coordinates for realistic simulation
val routePath = listOf(
    recyclerLatLng,
    LatLng(21.1235, 79.0580),
    LatLng(21.1320, 79.0650),
    LatLng(21.1385, 79.0760),
    LatLng(21.1430, 79.0820),
    pickupLatLng
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackingScreen(
    orderId: String,
    onNavigateBack: () -> Unit,
    onNavigateToPayment: (String, Double) -> Unit,
    ordersViewModel: OrdersViewModel = viewModel()
) {
    val detailUiState by ordersViewModel.detailUiState.collectAsState()
    
    // Fetch order details
    LaunchedEffect(orderId) {
        ordersViewModel.loadOrderDetail(orderId)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Live Pickup Tracking", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(paddingValues)
        ) {
            when (val state = detailUiState) {
                is OrderDetailUiState.Loading -> {
                    val mockOrder = AppointmentData(
                        id = if (orderId.isNotEmpty() && orderId != "{id}") orderId else "mock-order-id-12345",
                        userId = "mock-user-id",
                        productName = "E-Waste Items",
                        estimatedPrice = 1250.0,
                        serviceType = "Recycler Pickup",
                        appointmentDate = "2026-07-17",
                        appointmentTime = "16:00:00",
                        address = "Nagpur Green Park Hub",
                        city = "Nagpur",
                        notes = "Live tracking simulation",
                        status = "ASSIGNED",
                        createdAt = "2026-07-17T12:00:00"
                    )
                    TrackingContent(
                        order = mockOrder,
                        onNavigateToPayment = onNavigateToPayment
                    )
                }
                is OrderDetailUiState.Error -> {
                    val mockOrder = AppointmentData(
                        id = if (orderId.isNotEmpty() && orderId != "{id}") orderId else "mock-order-id-12345",
                        userId = "mock-user-id",
                        productName = "E-Waste Items",
                        estimatedPrice = 1250.0,
                        serviceType = "Recycler Pickup",
                        appointmentDate = "2026-07-17",
                        appointmentTime = "16:00:00",
                        address = "Nagpur Green Park Hub",
                        city = "Nagpur",
                        notes = "Live tracking simulation",
                        status = "ASSIGNED",
                        createdAt = "2026-07-17T12:00:00"
                    )
                    TrackingContent(
                        order = mockOrder,
                        onNavigateToPayment = onNavigateToPayment
                    )
                }
                is OrderDetailUiState.Success -> {
                    TrackingContent(
                        order = state.order,
                        onNavigateToPayment = onNavigateToPayment
                    )
                }
            }
        }
    }
}

@Composable
private fun TrackingContent(
    order: AppointmentData,
    onNavigateToPayment: (String, Double) -> Unit
) {
    val context = LocalContext.current
    var refreshTrigger by remember { mutableStateOf(0) }

    // 60FPS Controller Animator
    val animator = remember(routePath) {
        RouteAnimator(path = routePath, durationMs = 22000)
    }
    val trackingState by animator.trackingState.collectAsState()

    // Launch simulation (Guarantees cancellation of older coroutine upon refresh)
    LaunchedEffect(animator, refreshTrigger) {
        animator.startSimulation()
    }

    // Camera state configured to track both markers dynamically with throttled updates
    val cameraPositionState = rememberCameraPositionState()
    val cameraStep = remember(trackingState.progress) {
        (trackingState.progress * 8).toInt() // 8 steps of camera bounds animation
    }
    
    LaunchedEffect(cameraStep) {
        val recyclerPos = trackingState.recyclerPosition
        val distance = RouteUtils.calculateDistance(recyclerPos, pickupLatLng)
        
        if (distance > 0.05) {
            val bounds = LatLngBounds.Builder()
                .include(pickupLatLng)
                .include(recyclerPos)
                .build()
            cameraPositionState.animate(
                update = CameraUpdateFactory.newLatLngBounds(bounds, 180),
                durationMs = 1200
            )
        } else {
            cameraPositionState.animate(
                update = CameraUpdateFactory.newLatLngZoom(pickupLatLng, 17f),
                durationMs = 1000
            )
        }
    }

    // Remembers marker states to prevent map recreation
    val sellerMarkerState = remember { MarkerState(position = pickupLatLng) }
    val recyclerMarkerState = remember { MarkerState(position = recyclerLatLng) }
    
    LaunchedEffect(trackingState.recyclerPosition) {
        recyclerMarkerState.position = trackingState.recyclerPosition
    }

    // Calculate remaining points to render polyline along the road bends
    val remainingPoints = remember(trackingState.progress, trackingState.recyclerPosition) {
        val points = mutableListOf<LatLng>()
        points.add(trackingState.recyclerPosition)
        val segmentIndex = (trackingState.progress * (routePath.size - 1)).toInt()
        for (i in (segmentIndex + 1) until routePath.size) {
            points.add(routePath[i])
        }
        points
    }

    Column(
        modifier = Modifier.fillMaxSize()
    ) {
        // 1. Google Maps View
        Box(
            modifier = Modifier
                .weight(1.2f)
                .fillMaxWidth()
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    myLocationButtonEnabled = false,
                    compassEnabled = true
                )
            ) {
                // Seller/Pickup Location Marker
                Marker(
                    state = sellerMarkerState,
                    title = "Pickup Location (You)",
                    snippet = "Nagpur Green Park Hub",
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)
                )

                // Recycler Agent Marker
                Marker(
                    state = recyclerMarkerState,
                    title = "Recycler Agent",
                    snippet = "Status: ${trackingState.status.displayName}",
                    rotation = trackingState.rotation,
                    flat = true,
                    icon = BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)
                )

                // Polyline connecting recruiter and seller (Remaining path matching actual streets)
                Polyline(
                    points = remainingPoints,
                    color = MaterialTheme.colorScheme.primary,
                    width = 12f
                )

                // Polyline for full route representation (Background route path matching actual streets)
                Polyline(
                    points = routePath,
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                    width = 6f
                )
            }

            // Floating banner for ETA and Distance (Blinkit style)
            Card(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(16.dp),
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                elevation = CardDefaults.cardElevation(defaultElevation = 6.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.DirectionsBike,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = if (trackingState.distanceRemainingKm > 0.01) {
                            "${trackingState.etaMinutes} mins (${String.format("%.2f", trackingState.distanceRemainingKm)} km away)"
                        } else {
                            "Agent arrived at your location"
                        },
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            // Quick Map Controls (Refresh / Share)
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FloatingActionButton(
                    onClick = {
                        refreshTrigger++
                        Toast.makeText(context, "Location updated. Tracking restarted.", Toast.LENGTH_SHORT).show()
                    },
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = "Restart GPS Simulation")
                }

                FloatingActionButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Track my EcoRecover Pickup")
                            putExtra(Intent.EXTRA_TEXT, "EcoRecover Live Tracking: My e-waste pickup (ID: #${order.id.take(8).uppercase()}) status is: ${trackingState.status.displayName} (${String.format("%.2f", trackingState.distanceRemainingKm)} km away)!")
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Live Tracking"))
                    },
                    containerColor = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(Icons.Default.Share, contentDescription = "Share Location")
                }
            }
        }

        // 2. Tracking Dashboard & Status Progress Info (Uber / Blinkit design)
        Card(
            modifier = Modifier
                .weight(1.3f)
                .fillMaxWidth(),
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(defaultElevation = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header section with status info
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Nagpur E-Waste Recycler",
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Booking ID: #${order.id.take(8).uppercase()}",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(
                                if (trackingState.status == TrackingStatus.COMPLETE) 
                                    Color(0xFFDCFCE7) 
                                else 
                                    MaterialTheme.colorScheme.primaryContainer
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Text(
                            text = trackingState.status.displayName,
                            color = if (trackingState.status == TrackingStatus.COMPLETE) 
                                Color(0xFF15803D) 
                            else 
                                MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }

                // Dynamic Payment Badge Card (Uber style)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(
                        1.dp, 
                        if (trackingState.isPaymentReleased) Color(0xFFBBF7D0) else Color(0xFFFED7AA)
                    ),
                    colors = CardDefaults.cardColors(
                        containerColor = if (trackingState.isPaymentReleased) 
                            Color(0xFFF0FDF4) 
                        else 
                            Color(0xFFFFF7ED)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (trackingState.isPaymentReleased) Icons.Default.CheckCircle else Icons.Default.Lock,
                            contentDescription = null,
                            tint = if (trackingState.isPaymentReleased) Color(0xFF16A34A) else Color(0xFFEA580C),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (trackingState.isPaymentReleased) "Payment Released" else "Payment Held",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = if (trackingState.isPaymentReleased) Color(0xFF16A34A) else Color(0xFFEA580C)
                            )
                            Text(
                                text = if (trackingState.isPaymentReleased) 
                                    "Your payout of ₹${String.format("%.2f", order.estimatedPrice)} was released successfully." 
                                    else "Payout of ₹${String.format("%.2f", order.estimatedPrice)} is secured safely.",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

                // Government Authorized Verification Badging
                RecyclerVerificationCard()

                // Messaging and Action buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = {
                            val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                                data = Uri.parse("tel:+919876543210")
                            }
                            context.startActivity(dialIntent)
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Call,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Call Agent", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    Button(
                        onClick = {
                            Toast.makeText(context, "Opening secure chat room with Recycler Agent...", Toast.LENGTH_SHORT).show()
                        },
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Message,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Chat Agent", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Payout Release Trigger Panel when transit reaches completion
                if (trackingState.isPaymentReleased) {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.2f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "E-waste Collected Successfully!",
                                fontWeight = FontWeight.Bold,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "The recycling agent has verified the items. You can now release the estimated payout of ₹${String.format("%.2f", order.estimatedPrice)} securely.",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Button(
                                onClick = { onNavigateToPayment(order.id, order.estimatedPrice) },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Default.Payment, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Release Payout via Razorpay", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else {
                    // Linear progress indicator representing route completion
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(text = "Transit Progress", style = MaterialTheme.typography.labelSmall)
                            Text(text = "${(trackingState.progress * 100).toInt()}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
                        }
                        LinearProgressIndicator(
                            progress = { trackingState.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape),
                        )
                    }
                }
            }
        }
    }
}
