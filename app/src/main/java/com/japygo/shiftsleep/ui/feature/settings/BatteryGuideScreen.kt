package com.japygo.shiftsleep.ui.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.japygo.shiftsleep.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BatteryGuideScreen(
    onNavigateBack: () -> Unit
) {
    val uriHandler = LocalUriHandler.current

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.battery_guide_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Samsung
            BatteryGuideItem(
                title = stringResource(R.string.battery_guide_samsung_title),
                description = stringResource(R.string.battery_guide_samsung_desc)
            )

            // Xiaomi
            BatteryGuideItem(
                title = stringResource(R.string.battery_guide_xiaomi_title),
                description = stringResource(R.string.battery_guide_xiaomi_desc)
            )

            // Pixel
            BatteryGuideItem(
                title = stringResource(R.string.battery_guide_pixel_title),
                description = stringResource(R.string.battery_guide_pixel_desc)
            )

            Divider()

            // DontKillMyApp link
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(R.string.battery_guide_general_desc),
                    style = MaterialTheme.typography.bodyMedium
                )
                Button(
                    onClick = { uriHandler.openUri("https://dontkillmyapp.com") },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(stringResource(R.string.battery_optimize_dontkillmyapp))
                }
            }
        }
    }
}

@Composable
fun BatteryGuideItem(
    title: String,
    description: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
        Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = description,
                modifier = Modifier.padding(16.dp),
                style = MaterialTheme.typography.bodyMedium,
                lineHeight = MaterialTheme.typography.bodyMedium.lineHeight * 1.5
            )
        }
    }
}
