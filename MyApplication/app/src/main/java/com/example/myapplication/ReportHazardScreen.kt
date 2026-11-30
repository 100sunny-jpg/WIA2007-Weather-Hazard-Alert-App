package com.example.myapplication

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.theme.MyApplicationTheme

// Colours: the first ones come from your notes, the fills are my estimates from the screenshot
private val PageBg = Color.White
private val Ink = Color(0xFF070705)
private val Grey = Color(0xFF74979D)
private val Purple = Color(0xFF7050BB)
private val LavenderFill = Color(0xFFE9E5FA)
private val PinkFill = Color(0xFFFAE4FC)
private val PeachFill = Color(0xFFF5E6DF)
private val GreenFill = Color(0xFFE3F0E1)

@Composable
fun ReportHazardScreen(
    onBack: () -> Unit = {},
    onSubmit: (HazardCategory, String, String, Bitmap?) -> Unit = { _, _, _, _ -> }
) {
    var category by remember { mutableStateOf("Flooded road") }
    var location by remember { mutableStateOf(CampusPlaces.first()) }
    var showLocationPicker by remember { mutableStateOf(false) }

    // Optional photo of the hazard
    val context = LocalContext.current
    var photo by remember { mutableStateOf<Bitmap?>(null) }
    // Camera: returns a small photo directly, no storage permission needed
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { bitmap ->
        if (bitmap != null) photo = bitmap
    }
    // Gallery: Android's photo picker, no storage permission needed
    val choosePhoto = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) photo = loadBitmapFromUri(context, uri)
    }

    // Pop-up list of campus places, opened by the Edit link
    if (showLocationPicker) {
        AlertDialog(
            onDismissRequest = { showLocationPicker = false },
            title = { Text("Where is the hazard?") },
            text = {
                // Scrolls, since the list now has 20 places
                Column(Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                    CampusPlaces.forEach { place ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    location = place
                                    showLocationPicker = false
                                }
                                .padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = place == location,
                                onClick = {
                                    location = place
                                    showLocationPicker = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(place, fontSize = 14.sp, color = Ink)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showLocationPicker = false }) { Text("Cancel") }
            }
        )
    }
    // Starts empty: the Submit button stays disabled until something is typed
    var description by remember { mutableStateOf("") }

    Column(
        Modifier
            .fillMaxSize()
            .background(PageBg)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {

        // Scrollable middle part
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column {
                Text("Report hazard", fontSize = 39.sp, fontWeight = FontWeight.Bold, color = Ink)
                Text("A small report. A safer campus.", fontSize = 12.sp, color = Grey)
            }

            SectionLabel("Category")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CategoryCard("Flooded road", LavenderFill, category, Modifier.weight(1f)) { category = it }
                CategoryCard("Blocked drain", PeachFill, category, Modifier.weight(1f)) { category = it }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CategoryCard("Fallen tree", GreenFill, category, Modifier.weight(1f)) { category = it }
                CategoryCard("Other", PinkFill, category, Modifier.weight(1f)) { category = it }
            }

            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                SectionLabel("Photo")
                Text("Optional", fontSize = 12.sp, color = Grey)
            }
            val currentPhoto = photo
            if (currentPhoto == null) {
                // Empty state: two ways to add a photo
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(LavenderFill)
                        .border(1.5.dp, Purple.copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Take or upload a photo", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PhotoButton("Take photo") { takePhoto.launch(null) }
                        PhotoButton("Choose photo") {
                            choosePhoto.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                    }
                    Text("A photo helps others confirm the hazard", fontSize = 11.sp, color = Grey)
                }
            } else {
                // Preview of the chosen photo, with a way to remove it
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(180.dp)
                        .clip(RoundedCornerShape(20.dp))
                ) {
                    Image(
                        bitmap = currentPhoto.asImageBitmap(),
                        contentDescription = "Photo of the hazard",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Text(
                        "Remove",
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White)
                            .clickable { photo = null }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Purple
                    )
                }
            }

            SectionLabel("Location")
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(20.dp))
                    .background(GreenFill)
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.size(10.dp).background(Purple, CircleShape)) // icon placeholder
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(location, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Ink)
                    Text("Chosen from campus places · Tap Edit to change", fontSize = 11.sp, color = Grey)
                }
                Text(
                    "Edit",
                    Modifier
                        .clickable { showLocationPicker = true }
                        .padding(8.dp),   // bigger tap area
                    fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Purple
                )
            }

            SectionLabel("Short description")
            OutlinedTextField(
                value = description,
                onValueChange = { if (it.length <= 240) description = it },
                modifier = Modifier.fillMaxWidth().height(140.dp),
                shape = RoundedCornerShape(20.dp),
                placeholder = { Text("Describe what you see, e.g. water pooling beside the library kerb", color = Grey) },
                supportingText = {
                    Text(
                        "${description.length} / 240",
                        Modifier.fillMaxWidth(),
                        textAlign = TextAlign.End, fontSize = 11.sp, color = Grey
                    )
                }
            )

            Row(verticalAlignment = Alignment.Top) {
                Box(Modifier.padding(top = 3.dp).size(10.dp).border(1.dp, Grey, CircleShape)) // icon placeholder
                Spacer(Modifier.width(8.dp))
                Text(
                    "Reports are shared with other students and are not verified. In immediate danger, contact campus security.",
                    fontSize = 11.sp, color = Grey
                )
            }
        }

        // Submit button
        Button(
            onClick = { onSubmit(HazardCategory.fromLabel(category), description, location, photo) },
            enabled = description.isNotBlank(),
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(50),
            colors = ButtonDefaults.buttonColors(
                containerColor = Ink,
                contentColor = Color.White,
                disabledContainerColor = Ink.copy(alpha = 0.3f),
                disabledContentColor = Color.White
            )
        ) {
            Text("Submit report", fontSize = 16.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

// Small white pill button used in the photo box
@Composable
private fun PhotoButton(text: String, onClick: () -> Unit) {
    Text(
        text,
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.White)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Purple
    )
}

@Composable
private fun SectionLabel(text: String) {
    Text(text, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Ink)
}

@Composable
private fun CategoryCard(
    label: String,
    fill: Color,
    selected: String,
    modifier: Modifier = Modifier,
    onPick: (String) -> Unit
) {
    val isSelected = selected == label
    Box(
        modifier
            .clip(RoundedCornerShape(20.dp))
            .background(fill)
            .then(if (isSelected) Modifier.border(2.dp, Purple, RoundedCornerShape(20.dp)) else Modifier)
            .clickable { onPick(label) }
            .padding(16.dp)
    ) {
        Text(
            if (isSelected) "$label ✓" else label,
            fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Ink
        )
    }
}

@Preview(showBackground = true, widthDp = 390, heightDp = 844)
@Composable
fun ReportHazardScreenPreview() {
    MyApplicationTheme(darkTheme = false) { ReportHazardScreen() }
}