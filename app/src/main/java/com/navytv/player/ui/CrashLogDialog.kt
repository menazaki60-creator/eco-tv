package com.navytv.player.ui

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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

/**
 * Settings → سجل الأعطال: the crash and hang lines this device wrote, with a copy button so he
 * can send them. Nothing from his playlist or his login is in here.
 */
@Composable
fun CrashLogDialog(
    text: String,
    accent: Color,
    onClear: () -> Unit,
    onDismiss: () -> Unit
) {
    val clipboard = LocalClipboardManager.current
    var copied by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier
                .widthIn(max = 760.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Navy.card)
                .border(1.dp, Navy.hair, RoundedCornerShape(14.dp))
                .padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Label("سجل الأعطال", 15.sp, Navy.text, FontWeight.Bold)
                Spacer(Modifier.weight(1f))
                Label(if (copied) "انسخ من جديد" else "انسخ الكل", 10.sp, accent)
            }
            Spacer(Modifier.height(8.dp))
            Box(
                Modifier.fillMaxWidth().heightIn(max = 330.dp).verticalScroll(rememberScrollState())
            ) {
                Label(
                    text.ifBlank { "ما في أعطال مسجلة." },
                    10.sp,
                    if (text.isBlank()) Navy.dim else Navy.text,
                    maxLines = 2000,
                    align = null,
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                ActionButton("نسخ", accent) {
                    clipboard.setText(AnnotatedString(text))
                    copied = true
                }
                ActionButton("مسح", Accents.red) { onClear() }
                ActionButton("رجوع", Accents.silver) { onDismiss() }
            }
        }
    }
}

@Composable
private fun ActionButton(text: String, color: Color, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(if (focused) color.copy(alpha = 0.25f) else Color(0x1AFFFFFF))
            .border(if (focused) 2.dp else 1.dp, if (focused) color else Navy.hair, RoundedCornerShape(50))
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 7.dp)
    ) {
        Label(text, 11.sp, Navy.text, FontWeight.SemiBold)
    }
}
