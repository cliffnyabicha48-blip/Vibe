package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PublicProfile
import com.example.data.Reel
import com.example.ui.components.AvatarBadge
import com.example.ui.theme.AmberTertiary
import com.example.ui.theme.CoralPrimary
import com.example.ui.theme.CyanSecondary
import com.example.ui.theme.EmeraldOnline
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShareAndDownloadSheet(
    reel: Reel,
    profiles: List<PublicProfile>,
    currentUserId: String,
    onDismiss: () -> Unit,
    onSendToPeer: (PublicProfile?) -> Unit,
    onDownload: () -> Unit,
    onRemix: () -> Unit,
    onCopied: () -> Unit
) {
    val context = LocalContext.current
    val peers = profiles.filter { it.userId != currentUserId }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = SurfaceCard,
        contentColor = Color.White
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = "Send to",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            // Horizontal Instagram/TikTok Friends Row
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(vertical = 4.dp)
            ) {
                item(key = "self_notes") {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .width(68.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSendToPeer(null) }
                            .testTag("share_to_notes_button")
                    ) {
                        AvatarBadge(name = "Notes", photoUrl = null, size = 56.dp, online = true)
                        Text(
                            text = "My Notes",
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                items(peers, key = { it.userId }) { peer ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .width(68.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSendToPeer(peer) }
                    ) {
                        AvatarBadge(
                            name = peer.displayName,
                            photoUrl = peer.photoUrl,
                            size = 56.dp,
                            online = peer.online
                        )
                        Text(
                            text = peer.displayName.substringBefore(" "),
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            HorizontalDivider(color = SurfaceElevated)

            // Quick Actions: Download Video, Share App, Copy Link, Remix
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ShareActionTile(
                    icon = Icons.Rounded.Download,
                    label = "Download",
                    tint = EmeraldOnline,
                    onClick = {
                        onDismiss()
                        onDownload()
                    },
                    modifier = Modifier.testTag("sheet_download_button")
                )
                ShareActionTile(
                    icon = Icons.Rounded.Share,
                    label = "Share App",
                    tint = CoralPrimary,
                    onClick = {
                        onDismiss()
                        val shareText = buildString {
                            append("${reel.title} by ${reel.authorName} on Vibe")
                            if (reel.caption.isNotBlank()) append("\n${reel.caption}")
                            if (!reel.videoUrl.isNullOrBlank() && reel.videoUrl.startsWith("https://")) {
                                append("\n${reel.videoUrl}")
                            }
                        }
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(Intent.createChooser(intent, "Share Reel"))
                    },
                    modifier = Modifier.testTag("sheet_external_share_button")
                )
                ShareActionTile(
                    icon = Icons.Rounded.ContentCopy,
                    label = "Copy",
                    tint = CyanSecondary,
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clipText = reel.videoUrl?.takeIf { it.startsWith("https://") }
                            ?: "${reel.title} — ${reel.authorHandle}"
                        clipboard.setPrimaryClip(ClipData.newPlainText("Vibe Reel", clipText))
                        onDismiss()
                        onCopied()
                    }
                )
                ShareActionTile(
                    icon = Icons.Rounded.Repeat,
                    label = "Remix",
                    tint = AmberTertiary,
                    onClick = {
                        onDismiss()
                        onRemix()
                    }
                )
            }
        }
    }
}

@Composable
private fun ShareActionTile(
    icon: ImageVector,
    label: String,
    tint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = modifier
            .width(74.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp)
    ) {
        Surface(
            color = SurfaceElevated,
            shape = CircleShape,
            border = BorderStroke(1.dp, tint.copy(alpha = 0.35f)),
            modifier = Modifier.size(52.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(imageVector = icon, contentDescription = label, tint = tint, modifier = Modifier.size(24.dp))
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            maxLines = 1
        )
    }
}
