package com.atharva.launcher.ui

import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import com.atharva.launcher.data.InstalledApp

@Composable
fun rememberAppBitmap(app: InstalledApp, repo: com.atharva.launcher.data.AppRepository): Bitmap? {
    return remember(app.key) {
        try {
            val d: Drawable? = repo.iconFor(app)
            d?.toBitmap(width = 192, height = 192)
        } catch (e: Exception) {
            null
        }
    }
}

@Composable
fun AppIconView(
    app: InstalledApp,
    repo: com.atharva.launcher.data.AppRepository,
    size: Dp,
    modifier: Modifier = Modifier,
    shapeName: String = "rounded"
) {
    val corner = when (shapeName) {
        "circle" -> 999.dp
        "squircle" -> 30.dp
        "square" -> 8.dp
        else -> 22.dp
    }
    val bitmap = rememberAppBitmap(app, repo)
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = app.label,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(corner))
                    .background(Color.Transparent)
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(corner))
                    .background(Color(0xFF27272A)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = app.label.take(1).uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
