package com.example.myapplication

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.myapplication.ui.theme.MyApplicationTheme

private val SelectedPurple = Color(0xFF7050BB)
private val UnselectedGrey = Color(0xFF8A8A8A)

// The app's tabs, in the order they appear in the bar (from the Figma design)
enum class AppTab(val label: String, val iconRes: Int) {
    HOME("Home", R.drawable.home_icon),
    AI_ASSISTANT("AI Assistant", R.drawable.ai_assistant_icon),
    MAP("Map", R.drawable.map),
    PROFILE("Profile", R.drawable.profile)
}

/** The one bottom navigation bar for the whole app (Figma design). */
@Composable
fun AppBottomBar(selected: AppTab, onSelect: (AppTab) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .background(Color.White)
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(32.dp))
            .border(1.dp, Color(0xFFE3E3E3), RoundedCornerShape(32.dp))
            .padding(vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceAround
    ) {
        AppTab.entries.forEach { tab ->
            NavItem(tab = tab, isSelected = tab == selected, onClick = { onSelect(tab) })
        }
    }
}

@Composable
private fun NavItem(tab: AppTab, isSelected: Boolean, onClick: () -> Unit) {
    val tint = if (isSelected) SelectedPurple else UnselectedGrey
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Image(
            painter = painterResource(id = tab.iconRes),
            contentDescription = tab.label,
            modifier = Modifier.size(24.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            tab.label, fontSize = 11.sp, color = tint,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Preview(showBackground = true, widthDp = 390)
@Composable
fun AppBottomBarPreview() {
    MyApplicationTheme(darkTheme = false) { AppBottomBar(selected = AppTab.MAP, onSelect = {}) }
}
