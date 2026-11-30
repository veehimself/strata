package io.owlforge.strata.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.owlforge.strata.BuildConfig
import io.owlforge.strata.ui.components.HRule
import io.owlforge.strata.ui.components.IconAction
import io.owlforge.strata.ui.components.StrataText
import io.owlforge.strata.ui.theme.Strata

@Composable
fun SettingsScreen(onBack: () -> Unit) {
    val c = Strata.colors
    Column(
        Modifier
            .fillMaxSize()
            .background(c.bg)
            .statusBarsPadding()
            .navigationBarsPadding(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconAction(Icons.AutoMirrored.Filled.ArrowBack, "Back", onBack)
            StrataText(
                text = "SETTINGS",
                style = Strata.type.headerLabel.copy(fontWeight = FontWeight.Bold),
                modifier = Modifier.padding(start = 8.dp),
            )
        }
        HRule(thick = true)

        SettingRow("THEME", "DARK")
        SettingRow("EDITOR FONT", "JETBRAINS MONO")
        SettingRow("CODE FONT", "MAPLE MONO NF")
        SettingRow("CODE LIGATURES", "ON")
        SettingRow("LIVE PREVIEW", "STYLING")
        SettingRow("VERSION", BuildConfig.VERSION_NAME)
    }
}

@Composable
private fun SettingRow(label: String, value: String) {
    val c = Strata.colors
    Column {
        Row(
            modifier = Modifier.fillMaxWidth().height(56.dp).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StrataText(
                text = label,
                style = Strata.type.title.copy(fontSize = 16.sp),
                maxLines = 1,
            )
            Spacer(Modifier.weight(1f))
            StrataText(
                text = value,
                style = Strata.type.label.copy(color = c.textDim),
                maxLines = 1,
            )
        }
        HRule()
    }
}
