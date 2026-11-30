package com.example.myapplication

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.theme.MyApplicationTheme
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

// Colours from your Figma notes
private val PageBackground = Color.White
private val TitleColor = Color(0xFF070705)      // title and black button
private val SubtitleColor = Color(0xFF74979D)   // check this one
private val MapColor = Color(0xFFE9EEE6)        // my estimate
private val HazardsFill = Color(0xFFFAE4FC)
private val HazardsText = Color(0xFF965E9A)
private val BusFill = Color(0xFFE9E5FA)
private val BusText = Color(0xFF7050BB)
private val NavGrey = Color(0xFF8A8A8A)

@Composable
fun MapScreen(
    hazards: List<Hazard> = emptyList(),
    onReportClick: () -> Unit = {},
    votedIds: Set<String> = emptySet(),                         // reports this person already answered
    onVote: (String, Boolean) -> Unit = { _, _ -> },             // (report id, still happening?)
    loadPhoto: suspend (String) -> ByteArray? = { null }         // downloads a report's photo
) {
    var selected by remember { mutableStateOf("All") }
    // Which pins the chips allow
    val showHazards = selected != "Bus stops"
    val showBusStops = selected != "Hazards"
    // Only active reports from the last 24 hours appear on the map
    val now = System.currentTimeMillis()
    val visibleHazards = hazards.filter {
        it.status == HazardStatus.ACTIVE && now - it.createdAt < 24 * 60 * 60 * 1000L
    }
    // The pin the user tapped (null = none)
    var selectedId by remember { mutableStateOf<String?>(null) }
    // Increases each time the recenter button is tapped
    var recenterTrigger by remember { mutableIntStateOf(0) }
    val selectedHazard = if (showHazards) visibleHazards.find { it.id == selectedId } else null

    Column(
        Modifier
            .fillMaxSize()
            .background(PageBackground)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        // Top header row: Location Pin + Universiti Malaya + DEMO badge
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                // TODO: Replace location pin placeholder with R.drawable.location_pin when exported from Figma

                Image(
                    painter = painterResource(id = R.drawable.location_pin),
                    contentDescription = "Location Pin",
                    modifier = Modifier
                        .align(Alignment.Top)
                        .offset(x = (0).dp, y = 2.dp)
                        .size(20.dp)
                )
                Text(
                    text = "Universiti Malaya",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    color = TitleColor
                )
            }
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Color(0xFFEEEEEE))
                    .padding(horizontal = 8.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "DEMO",
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.Gray
                )
            }
        }

        // Title and subtitle
        Column {
            Text("Campus map", fontSize = 39.sp, fontWeight = FontWeight.Bold, color = TitleColor)
            Text("Live community reports · Not verified", fontSize = 12.sp, color = SubtitleColor)
        }

        // Filter chips
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // TODO: Pass R.drawable.hazard_chip_icon and R.drawable.bus_chip_icon when exported from Figma
            MapChip("All", selected == "All", Color(0xFFF0F0F0), TitleColor) { selected = "All" }
            MapChip("Hazards", selected == "Hazards", HazardsFill, HazardsText) { selected = "Hazards" }
            MapChip("Bus stops", selected == "Bus stops", BusFill, BusText) { selected = "Bus stops" }
        }

        // Map area (takes all the leftover space)
        Box(
            Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(24.dp))
                .background(MapColor)
        ) {
            if (LocalInspectionMode.current) {
                // The Android Studio preview cannot download map tiles
                Text(
                    "OpenStreetMap shows here when the app runs",
                    Modifier.align(Alignment.Center), fontSize = 13.sp, color = SubtitleColor
                )
            } else {
                CampusOsmMap(
                    hazards = if (showHazards) visibleHazards else emptyList(),
                    onPinClick = { id -> selectedId = id },
                    recenterTrigger = recenterTrigger,
                    modifier = Modifier.matchParentSize()
                )
            }

            if (showHazards && visibleHazards.isEmpty()) {
                MapLabel("No active reports right now", Modifier.align(Alignment.Center))
            }
            if (selected == "Bus stops") {
                MapLabel("Bus stop data not added yet", Modifier.align(Alignment.Center))
            }

            // Live count of reports
            MapLabel(
                "${visibleHazards.size} active reports",
                Modifier.align(Alignment.TopStart).padding(12.dp)
            )

            // Required credit for the map (MapTiler free plan + OpenStreetMap data)
            Text(
                "© MapTiler © OpenStreetMap contributors",
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(8.dp)
                    .background(Color.White.copy(alpha = 0.8f))
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                fontSize = 9.sp, color = SubtitleColor
            )

            // Location button (Recenter map)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .clickable { recenterTrigger++ },
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = R.drawable.recenter_map),
                    contentDescription = "Recenter map",
                    modifier = Modifier.size(45.dp)
                )
            }
        }

        // Tapped pin: show its details. Otherwise: show the legend.
        if (selectedHazard != null) {
            HazardCard(
                hazard = selectedHazard,
                alreadyVoted = selectedHazard.id in votedIds,
                onVote = { stillHappening -> onVote(selectedHazard.id, stillHappening) },
                loadPhoto = loadPhoto,
                onClose = { selectedId = null }
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.fillMaxWidth()) {
                    LegendItem("Flooded road", Color(0xFF6B8CC7), Modifier.weight(1f))
                    LegendItem("Blocked drain", Color(0xFFC48B4A), Modifier.weight(1f))
                }
                Row(Modifier.fillMaxWidth()) {
                    LegendItem("Fallen tree", Color(0xFF6B9B6E), Modifier.weight(1f))
                    LegendItem("Bus stops", Color(0xFF9B7FD6), Modifier.weight(1f))
                }
            }
        }

        // Report hazard button
        Button(
            onClick = onReportClick,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(containerColor = TitleColor, contentColor = Color.White)
        ) {
            Text("+  Report hazard", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

// Small white rounded label drawn on top of the map
@Composable
private fun MapLabel(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(text, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = SubtitleColor)
    }
}

// The card shown under the map when a pin is tapped (from the "Selected campus hazard" Figma frame)
@Composable
private fun HazardCard(
    hazard: Hazard,
    alreadyVoted: Boolean,
    onVote: (Boolean) -> Unit,
    loadPhoto: suspend (String) -> ByteArray?,
    onClose: () -> Unit
) {
    val time = SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(hazard.createdAt))

    // Download the photo only when this card opens (keyed on the report id)
    var photo by remember(hazard.id) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(hazard.id) {
        if (hazard.hasPhoto) {
            val bytes = loadPhoto(hazard.id)
            photo = bytes?.let { BitmapFactory.decodeByteArray(it, 0, it.size)?.asImageBitmap() }
        }
    }

    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(BusFill)
    ) {
        // Photo strip at the top of the card (only for reports with a photo)
        if (hazard.hasPhoto) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .background(Color(0xFFDDD8F0)),
                contentAlignment = Alignment.Center
            ) {
                val loaded = photo
                if (loaded != null) {
                    Image(
                        bitmap = loaded,
                        contentDescription = "Photo of ${hazard.category.label}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Text("Loading photo…", fontSize = 12.sp, color = SubtitleColor)
                }
            }
        }

        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(hazard.category.label, fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TitleColor)
                Box(
                    Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable { onClose() },
                    contentAlignment = Alignment.Center
                ) {
                    Text("✕", fontSize = 14.sp, color = TitleColor)
                }
            }
            Text(hazard.locationLabel, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = BusText)
            val verified = if (hazard.confirmCount > 0)
                "Confirmed by ${hazard.confirmCount} ${if (hazard.confirmCount == 1) "person" else "people"}"
            else "Unverified"
            Text("Reported $time · $verified", fontSize = 11.sp, color = SubtitleColor)
            if (hazard.description.isNotBlank()) {
                Text(
                    hazard.description, fontSize = 13.sp, color = TitleColor,
                    maxLines = 2, overflow = TextOverflow.Ellipsis
                )
            }

            // "Still happening?" Yes / No (one answer per person per report)
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Still happening?", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TitleColor)
                if (alreadyVoted) {
                    VoteButton("Thanks!", filled = true, onClick = {})
                } else {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VoteButton("Yes", filled = true) { onVote(true) }
                        VoteButton("No", filled = false) { onVote(false) }
                    }
                }
            }
        }
    }
}

// Rounded Yes / No button from the Figma card: black (filled) or white
@Composable
private fun VoteButton(text: String, filled: Boolean, onClick: () -> Unit) {
    Text(
        text,
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (filled) TitleColor else Color.White)
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 8.dp),
        fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
        color = if (filled) Color.White else TitleColor
    )
}

@Composable
fun MapChip(
    label: String,
    isSelected: Boolean,
    fill: Color,
    textColor: Color,
    onClick: () -> Unit
) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (isSelected) TitleColor else fill)
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // TODO: Add Image painterResource(id = chipIconRes) when hazard_chip_icon / bus_chip_icon are available
            Text(
                label, fontSize = 14.sp, fontWeight = FontWeight.SemiBold,
                color = if (isSelected) Color.White else textColor
            )
        }
    }
}

@Composable
fun LegendItem(label: String, color: Color, modifier: Modifier = Modifier) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(10.dp).background(color, CircleShape))
        Spacer(Modifier.width(8.dp))
        Text(label, fontSize = 14.sp, color = TitleColor)
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun MapScreenPreview() {
    val now = System.currentTimeMillis()
    val samples = listOf(
        Hazard("1", HazardCategory.FLOOD, "Water pooling by the kerb", "Near UM Library", now),
        Hazard("2", HazardCategory.TREE, "Branch across the path", "Kompleks Perdanasiswa", now),
        Hazard("3", HazardCategory.DRAIN, "Drain overflowing", "Faculty of Computer Science & IT", now)
    )
    MyApplicationTheme(darkTheme = false) { MapScreen(hazards = samples) }
}