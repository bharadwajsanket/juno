package bharadwaj.juno.music.ui.component

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.palette.graphics.Palette
import coil3.ImageLoader
import coil3.compose.rememberAsyncImagePainter
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.toBitmap
import bharadwaj.juno.music.R
import bharadwaj.juno.music.models.MediaMetadata
import bharadwaj.juno.music.utils.ComposeToImage
import bharadwaj.juno.music.utils.HapticManager
import bharadwaj.juno.music.utils.HapticType
import bharadwaj.juno.music.utils.ShareTemplate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun ShareStoryDialog(
    mediaMetadata: MediaMetadata,
    lyricText: String? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val clipboardManager = LocalClipboardManager.current
    val hapticManager = remember { HapticManager.getInstance(context) }

    val hasLyrics = !lyricText.isNullOrBlank()

    var selectedTemplate by remember {
        mutableStateOf(if (hasLyrics) ShareTemplate.LYRICS_FOCUS else ShareTemplate.MINIMAL)
    }
    var isGeneratingImage by remember { mutableStateOf(false) }

    // Palette extraction for Gradient / Glass / Ambient Glow
    var paletteColors by remember { mutableStateOf<Pair<Color, Color>?>(null) }
    LaunchedEffect(mediaMetadata.thumbnailUrl) {
        if (mediaMetadata.thumbnailUrl != null) {
            withContext(Dispatchers.IO) {
                try {
                    val loader = ImageLoader(context)
                    val req = ImageRequest.Builder(context)
                        .data(mediaMetadata.thumbnailUrl)
                        .allowHardware(false)
                        .build()
                    val result = loader.execute(req)
                    val bmp = result.image?.toBitmap()
                    if (bmp != null) {
                        val palette = Palette.from(bmp).generate()
                        val vibrant = palette.getVibrantColor(0xFF6750A4.toInt())
                        val darkVibrant = palette.getDarkVibrantColor(0xFF1D1B20.toInt())
                        paletteColors = Pair(Color(vibrant), Color(darkVibrant))
                    }
                } catch (_: Exception) {}
            }
        }
    }

    val isInstagramInstalled = remember {
        try {
            context.packageManager.getPackageInfo("com.instagram.android", 0)
            true
        } catch (_: Exception) {
            false
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF0B0B0E))
                .padding(WindowInsets.systemBars.asPaddingValues())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header row with Title & Close button
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = if (hasLyrics) stringResource(R.string.share_lyrics) else stringResource(R.string.share),
                            color = Color.White,
                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
                        )
                        Text(
                            text = "9:16 high-resolution story",
                            color = Color.White.copy(alpha = 0.55f),
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                    IconButton(
                        onClick = {
                            hapticManager.performHaptic(HapticType.LIGHT)
                            onDismiss()
                        },
                        modifier = Modifier
                            .size(38.dp)
                            .background(Color(0xFF222228), CircleShape)
                            .border(1.dp, Color(0xFF32323C), CircleShape)
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.close),
                            contentDescription = stringResource(R.string.close),
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // 9:16 Aspect Ratio Preview Card Container with Ambient Glow
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    val cardHeight = maxHeight
                    val cardWidth = cardHeight * (9f / 16f)
                    val finalWidth = if (cardWidth > maxWidth) maxWidth else cardWidth
                    val finalHeight = finalWidth * (16f / 9f)

                    val ambientColor = paletteColors?.first ?: MaterialTheme.colorScheme.primary

                    // Ambient glow behind the card
                    Box(
                        modifier = Modifier
                            .size(finalWidth * 0.92f, finalHeight * 0.92f)
                            .blur(36.dp)
                            .background(ambientColor.copy(alpha = 0.35f), RoundedCornerShape(28.dp))
                    )

                    // Elevated 9:16 Card
                    Surface(
                        modifier = Modifier
                            .size(finalWidth, finalHeight)
                            .shadow(20.dp, RoundedCornerShape(24.dp))
                            .clip(RoundedCornerShape(24.dp)),
                        shape = RoundedCornerShape(24.dp),
                        color = Color(0xFF101114),
                        border = BorderStroke(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.22f), Color.White.copy(alpha = 0.05f))
                            )
                        )
                    ) {
                        StoryCardPreview(
                            mediaMetadata = mediaMetadata,
                            lyricText = lyricText,
                            template = selectedTemplate,
                            paletteColors = paletteColors
                        )
                    }
                }

                // Template Chips Selector
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ShareTemplate.entries.forEach { template ->
                        val isSelected = selectedTemplate == template
                        val label = when (template) {
                            ShareTemplate.MINIMAL -> "Minimal"
                            ShareTemplate.DARK -> "Studio"
                            ShareTemplate.GRADIENT -> "Gradient"
                            ShareTemplate.GLASS -> "Glass"
                            ShareTemplate.LYRICS_FOCUS -> "Lyrics Focus"
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else Color(0xFF1E1F24)
                                )
                                .border(
                                    1.dp,
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else Color(0xFF2E3038),
                                    RoundedCornerShape(20.dp)
                                )
                                .clickable {
                                    hapticManager.performHaptic(HapticType.LIGHT)
                                    selectedTemplate = template
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else Color.White
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Action Buttons
                if (isGeneratingImage) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(36.dp)
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // Hero Instagram Stories Button
                        val igGradient = Brush.horizontalGradient(
                            listOf(Color(0xFF833AB4), Color(0xFFFD1D1D), Color(0xFFFCB045))
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(if (isInstagramInstalled) igGradient else Brush.horizontalGradient(listOf(MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.secondary)))
                                .clickable {
                                    hapticManager.performHaptic(HapticType.MEDIUM)
                                    isGeneratingImage = true
                                    coroutineScope.launch {
                                        try {
                                            val bitmap = ComposeToImage.createStoryImage(
                                                context,
                                                mediaMetadata.thumbnailUrl,
                                                mediaMetadata.title,
                                                mediaMetadata.artists.joinToString { it.name },
                                                mediaMetadata.album?.title,
                                                lyricText,
                                                selectedTemplate
                                            )
                                            val filename = "juno_story_${System.currentTimeMillis()}"
                                            val uri = ComposeToImage.saveBitmapAsFile(context, bitmap, filename)

                                            if (isInstagramInstalled) {
                                                val intent = Intent("com.instagram.share.ADD_TO_STORY").apply {
                                                    setDataAndType(uri, "image/png")
                                                    setPackage("com.instagram.android")
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(intent)
                                            } else {
                                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                    type = "image/png"
                                                    putExtra(Intent.EXTRA_STREAM, uri)
                                                    putExtra(Intent.EXTRA_TEXT, "https://www.youtube.com/watch?v=${mediaMetadata.id}")
                                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                                }
                                                context.startActivity(Intent.createChooser(shareIntent, "Share Story"))
                                            }
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                                        } finally {
                                            isGeneratingImage = false
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.share),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (isInstagramInstalled) "Share to Instagram Stories" else "Share Story",
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp
                                )
                            }
                        }

                        // Secondary Actions Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // System Share
                            ShareActionButton(
                                iconRes = R.drawable.share,
                                label = "Share",
                                onClick = {
                                    hapticManager.performHaptic(HapticType.LIGHT)
                                    isGeneratingImage = true
                                    coroutineScope.launch {
                                        try {
                                            val bitmap = ComposeToImage.createStoryImage(
                                                context,
                                                mediaMetadata.thumbnailUrl,
                                                mediaMetadata.title,
                                                mediaMetadata.artists.joinToString { it.name },
                                                mediaMetadata.album?.title,
                                                lyricText,
                                                selectedTemplate
                                            )
                                            val filename = "juno_share_${System.currentTimeMillis()}"
                                            val uri = ComposeToImage.saveBitmapAsFile(context, bitmap, filename)

                                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                                type = "image/png"
                                                putExtra(Intent.EXTRA_STREAM, uri)
                                                putExtra(Intent.EXTRA_TEXT, "${mediaMetadata.title} - ${mediaMetadata.artists.joinToString { it.name }}\nhttps://www.youtube.com/watch?v=${mediaMetadata.id}")
                                                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                            }
                                            context.startActivity(Intent.createChooser(shareIntent, "Share Story"))
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                                        } finally {
                                            isGeneratingImage = false
                                        }
                                    }
                                }
                            )

                            // Save to Gallery
                            ShareActionButton(
                                iconRes = R.drawable.download,
                                label = "Save",
                                onClick = {
                                    hapticManager.performHaptic(HapticType.LIGHT)
                                    isGeneratingImage = true
                                    coroutineScope.launch {
                                        try {
                                            val bitmap = ComposeToImage.createStoryImage(
                                                context,
                                                mediaMetadata.thumbnailUrl,
                                                mediaMetadata.title,
                                                mediaMetadata.artists.joinToString { it.name },
                                                mediaMetadata.album?.title,
                                                lyricText,
                                                selectedTemplate
                                            )
                                            val filename = "Juno_${mediaMetadata.title.replace(" ", "_")}_${System.currentTimeMillis()}"
                                            val uri = ComposeToImage.saveToGallery(context, bitmap, filename)
                                            if (uri != null) {
                                                Toast.makeText(context, "Saved to Gallery!", Toast.LENGTH_SHORT).show()
                                            } else {
                                                Toast.makeText(context, "Failed to save image", Toast.LENGTH_SHORT).show()
                                            }
                                        } catch (e: Exception) {
                                            Toast.makeText(context, "Error: ${e.message}", Toast.LENGTH_SHORT).show()
                                        } finally {
                                            isGeneratingImage = false
                                        }
                                    }
                                }
                            )

                            // Copy Link
                            ShareActionButton(
                                iconRes = R.drawable.link,
                                label = "Copy Link",
                                onClick = {
                                    hapticManager.performHaptic(HapticType.LIGHT)
                                    val link = "https://www.youtube.com/watch?v=${mediaMetadata.id}"
                                    clipboardManager.setText(AnnotatedString(link))
                                    Toast.makeText(context, "Song link copied!", Toast.LENGTH_SHORT).show()
                                }
                            )

                            // Copy Lyrics (if lyrics exist)
                            if (hasLyrics && lyricText != null) {
                                ShareActionButton(
                                    iconRes = R.drawable.content_copy,
                                    label = "Copy Lyrics",
                                    onClick = {
                                        hapticManager.performHaptic(HapticType.LIGHT)
                                        clipboardManager.setText(AnnotatedString(lyricText))
                                        Toast.makeText(context, "Lyrics copied!", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ShareActionButton(
    iconRes: Int,
    label: String,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(Color(0xFF1E1F24), CircleShape)
                .border(1.dp, Color(0xFF2E3038), CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = label,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.80f),
            style = MaterialTheme.typography.labelSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun StoryCardPreview(
    mediaMetadata: MediaMetadata,
    lyricText: String?,
    template: ShareTemplate,
    paletteColors: Pair<Color, Color>?
) {
    val context = LocalContext.current
    val hasLyrics = !lyricText.isNullOrBlank()

    val painter = rememberAsyncImagePainter(
        ImageRequest.Builder(context)
            .data(mediaMetadata.thumbnailUrl)
            .crossfade(true)
            .build()
    )

    when (template) {
        ShareTemplate.MINIMAL -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF101114))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = if (hasLyrics) 12.dp else 40.dp)
                    ) {
                        Image(
                            painter = painter,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(if (hasLyrics) 115.dp else 180.dp)
                                .shadow(12.dp, RoundedCornerShape(16.dp))
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = mediaMetadata.title,
                            color = Color.White,
                            fontSize = if (hasLyrics) 16.sp else 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = mediaMetadata.artists.joinToString { it.name },
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = if (hasLyrics) 13.sp else 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        if (!mediaMetadata.album?.title.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = mediaMetadata.album.title,
                                color = Color.White.copy(alpha = 0.40f),
                                fontSize = if (hasLyrics) 11.sp else 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    if (hasLyrics && lyricText != null) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lyricText,
                                color = Color(0xFFEEEEEE),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis,
                                maxLines = 6,
                                lineHeight = 24.sp
                            )
                        }
                    }

                    BrandingBlock(textColor = Color.White.copy(alpha = 0.65f))
                }
            }
        }
        ShareTemplate.DARK -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF070709))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = if (hasLyrics) 12.dp else 40.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(if (hasLyrics) 125.dp else 190.dp)
                                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(12.dp))
                                .padding(2.dp)
                        ) {
                            Image(
                                painter = painter,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = mediaMetadata.title,
                            color = Color.White,
                            fontSize = if (hasLyrics) 16.sp else 21.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = mediaMetadata.artists.joinToString { it.name },
                            color = Color(0xFF9E9EA4),
                            fontSize = if (hasLyrics) 13.sp else 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (hasLyrics && lyricText != null) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lyricText,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis,
                                maxLines = 6,
                                lineHeight = 24.sp
                            )
                        }
                    }

                    BrandingBlock(textColor = Color(0xFF9E9EA4))
                }
            }
        }
        ShareTemplate.GRADIENT -> {
            val startColor = paletteColors?.first ?: Color(0xFF4A148C)
            val endColor = paletteColors?.second ?: Color(0xFF0F1224)

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(listOf(startColor, endColor, Color(0xFF0A0B10))))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(top = if (hasLyrics) 12.dp else 40.dp)
                    ) {
                        Image(
                            painter = painter,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(if (hasLyrics) 115.dp else 180.dp)
                                .shadow(16.dp, RoundedCornerShape(16.dp))
                                .clip(RoundedCornerShape(16.dp))
                        )
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = mediaMetadata.title,
                            color = Color.White,
                            fontSize = if (hasLyrics) 16.sp else 20.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = mediaMetadata.artists.joinToString { it.name },
                            color = Color.White.copy(alpha = 0.80f),
                            fontSize = if (hasLyrics) 13.sp else 15.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }

                    if (hasLyrics && lyricText != null) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = lyricText,
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis,
                                maxLines = 6,
                                lineHeight = 24.sp
                            )
                        }
                    }

                    BrandingBlock(textColor = Color.White)
                }
            }
        }
        ShareTemplate.GLASS -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painter,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .blur(36.dp)
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.52f))
                )

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = if (hasLyrics) 24.dp else 48.dp)
                        .background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(22.dp))
                        .border(
                            1.dp,
                            Brush.verticalGradient(
                                listOf(Color.White.copy(alpha = 0.35f), Color.White.copy(alpha = 0.08f))
                            ),
                            RoundedCornerShape(22.dp)
                        )
                        .padding(16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(top = 10.dp)
                        ) {
                            Image(
                                painter = painter,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(if (hasLyrics) 95.dp else 150.dp)
                                    .shadow(8.dp, RoundedCornerShape(12.dp))
                                    .clip(RoundedCornerShape(12.dp))
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = mediaMetadata.title,
                                color = Color.White,
                                fontSize = if (hasLyrics) 15.sp else 19.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = mediaMetadata.artists.joinToString { it.name },
                                color = Color.White.copy(alpha = 0.75f),
                                fontSize = if (hasLyrics) 12.sp else 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }

                        if (hasLyrics && lyricText != null) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = lyricText,
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    textAlign = TextAlign.Center,
                                    overflow = TextOverflow.Ellipsis,
                                    maxLines = 6,
                                    lineHeight = 22.sp
                                )
                            }
                        }

                        BrandingBlock(textColor = Color.White.copy(alpha = 0.85f))
                    }
                }
            }
        }
        ShareTemplate.LYRICS_FOCUS -> {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF111216))
                    .padding(20.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    if (hasLyrics && lyricText != null) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .padding(top = 16.dp, bottom = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text(
                                text = "“",
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
                                fontSize = 48.sp,
                                fontWeight = FontWeight.Black,
                                lineHeight = 32.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = lyricText,
                                color = Color.White,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                overflow = TextOverflow.Ellipsis,
                                maxLines = 8,
                                lineHeight = 28.sp
                            )
                        }

                        // Floating Song Card at bottom
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 16.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = Color(0xFF1B1C22),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Image(
                                    painter = painter,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = mediaMetadata.title,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = mediaMetadata.artists.joinToString { it.name },
                                        color = Color.White.copy(alpha = 0.65f),
                                        fontSize = 12.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(top = 40.dp)
                        ) {
                            Image(
                                painter = painter,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(180.dp)
                                    .shadow(12.dp, RoundedCornerShape(16.dp))
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = mediaMetadata.title,
                                color = Color.White,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = mediaMetadata.artists.joinToString { it.name },
                                color = Color.White.copy(alpha = 0.65f),
                                fontSize = 15.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                textAlign = TextAlign.Center
                            )
                        }
                        Spacer(modifier = Modifier.height(1.dp))
                    }

                    BrandingBlock(textColor = Color.White.copy(alpha = 0.65f))
                }
            }
        }
    }
}

@Composable
fun BrandingBlock(
    textColor: Color
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp)
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = "JUNO MUSIC",
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 2.sp
        )
    }
}
