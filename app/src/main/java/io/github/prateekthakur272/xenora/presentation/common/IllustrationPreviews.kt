package io.github.prateekthakur272.xenora.presentation.common

import android.content.res.Configuration
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.prateekthakur272.xenora.presentation.theme.XenoraTheme

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun Gallery() = XenoraTheme {
    Surface {
        FlowRow(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Illustration.entries.forEach {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    IllustrationImage(it, size = 120.dp)
                    Text(it.name)
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 520, heightDp = 560) @Composable fun IllustrationGalleryLight() = Gallery()
@Preview(showBackground = true, widthDp = 520, heightDp = 560, uiMode = Configuration.UI_MODE_NIGHT_YES) @Composable fun IllustrationGalleryDark() = Gallery()
