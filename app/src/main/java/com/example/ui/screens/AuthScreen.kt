package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.repository.GoogleSignInButton
import com.example.ui.components.MemphisBadge
import com.example.ui.components.MemphisCard
import com.example.ui.components.MemphisErrorCard
import com.example.ui.components.MemphisHeroEmblem
import com.example.ui.components.MemphisIconBox
import com.example.ui.theme.LocalStudioTokens

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            MemphisBadge(
                text = "UNIVERSAL FILE STUDIO",
                containerColor = tokens.yellow,
                monospace = true
            )
            Spacer(Modifier.height(16.dp))
            MemphisHeroEmblem(
                modifier = Modifier.size(168.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Every file, honestly understood.",
                style = MaterialTheme.typography.displayMedium,
                color = tokens.ink
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Inspect magic bytes, hashes, hex, archives, media, PDFs, and code locally. Sync workspaces and use Gemini AI with Google Sign-In.",
                style = MaterialTheme.typography.bodyLarge,
                color = tokens.mutedText
            )
            Spacer(Modifier.height(22.dp))

            MemphisCard(
                containerColor = tokens.cardSurface,
                showShadow = true
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MemphisIconBox(Icons.Outlined.Security, tokens.teal, size = 38.dp, iconSize = 20.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Local-first inspection", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                            Text("Magic bytes, SHA-256, EXIF, ZIP & PDF stay on-device.", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MemphisIconBox(Icons.Outlined.VerifiedUser, tokens.yellow, size = 38.dp, iconSize = 20.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Cloud-synced workspaces", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                            Text("Favorites, tags, presets & AI history tied to your account.", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MemphisIconBox(Icons.Outlined.AutoAwesome, tokens.coralSoft, size = 38.dp, iconSize = 20.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Opt-in AI File Studio", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                            Text("Never sends local files without your explicit consent.", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                        }
                    }
                }
            }

            if (errorMessage != null) {
                Spacer(Modifier.height(16.dp))
                MemphisErrorCard(message = errorMessage!!)
            }

            Spacer(Modifier.height(24.dp))
            GoogleSignInButton(
                onAuthSuccess = {
                    errorMessage = null
                    onAuthSuccess()
                },
                onAuthError = { msg ->
                    errorMessage = msg
                },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Uses Android Storage Access Framework — zero broad storage permissions.",
                style = MaterialTheme.typography.bodySmall,
                color = tokens.mutedText
            )
        }
    }
}
