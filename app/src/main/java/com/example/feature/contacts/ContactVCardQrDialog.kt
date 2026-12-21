package com.example.feature.contacts

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.example.R
import com.example.core.domain.ContactModel
import com.example.core.domain.VCardQrEncoder
import java.io.File

@Composable
fun ContactVCardQrDialog(
    contact: ContactModel,
    onShareVCard: () -> Unit,
    onDismiss: () -> Unit
) {
    val payload = remember(contact.displayName, contact.phoneNumber, contact.label) {
        VCardQrEncoder.buildVCardPayload(contact.displayName, contact.phoneNumber, contact.label)
    }
    val matrix = remember(payload) { VCardQrEncoder.encode(payload) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.contacts_qr_title)) },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = contact.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                Box(
                    modifier = Modifier
                        .size(220.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color.White)
                        .padding(14.dp)
                        .testTag("contact_qr_canvas_box"),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(192.dp)) {
                        val quiet = 4
                        val total = matrix.size + quiet * 2
                        val cell = size.width / total.toFloat()
                        for (y in 0 until matrix.size) {
                            for (x in 0 until matrix.size) {
                                if (matrix.isDark(x, y)) {
                                    drawRect(
                                        color = Color.Black,
                                        topLeft = Offset((x + quiet) * cell, (y + quiet) * cell),
                                        size = Size(cell + 0.5f, cell + 0.5f)
                                    )
                                }
                            }
                        }
                    }
                }
                Text(
                    text = stringResource(R.string.contacts_qr_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = onShareVCard,
                modifier = Modifier.testTag("contact_qr_share_vcard_button")
            ) {
                Text(stringResource(R.string.contacts_vcard_share))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_close))
            }
        }
    )
}

fun shareContactAsVCard(context: Context, contact: ContactModel) {
    runCatching {
        val dir = File(context.cacheDir, "vcards").apply { mkdirs() }
        val safeName = contact.displayName.filter { it.isLetterOrDigit() || it == '_' || it == '-' }
            .ifBlank { "contact" }
            .take(32)
        val vcfFile = File(dir, "$safeName.vcf")
        val payload = VCardQrEncoder.buildVCardPayload(contact.displayName, contact.phoneNumber, contact.label)
        vcfFile.writeText(payload, Charsets.UTF_8)

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            vcfFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/x-vcard"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, contact.displayName)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, contact.displayName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        )
    }
}
