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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * What the app does, before he has a line to watch: the six things he asked for, one row each,
 * all of it reachable with the remote, ending on "ابدأ" which opens Playlists. It is the first
 * screen on a fresh install and it stays reachable from Settings → About.
 */
@Composable
fun FeaturesScreen(
    accent: Color,
    version: String = "",
    onStart: () -> Unit,
    onClose: (() -> Unit)? = null
) {
    val start = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { start.requestFocus() } }

    val features = listOf(
        "لوجوهات القنوات تلقائياً" to "من البلاي ليست أو من حزمة مرفقة جوّا التطبيق، وأسماء القنوات منظفة: NM: beIN SPORTS 1 hevc تصير beIN Sports 1.",
        "دليل البرامج بالمطابقة بالاسم" to "قنواتك بلا tvg-id؟ التطبيق بيطابق الاسم النظيف مع الدليل، وإذا الدليل ما عنده نص بيجي الوصف من ويكيبيديا مع ذكر المصدر.",
        "الأفلام والمسلسلات بصفوف Netflix" to "صفوف أفقية لكل مجموعة، الفوكس بيكبر وبينزاح، وتحت الفوكس السنة والتقييم والمدة والقصة — كلها من البلاي ليست.",
        "قوائم متل TiviMate" to "Left بيفتح كارت صغير (قنوات، أفلام، مسلسلات، إعدادات) وبعده عمودين المجموعات والقنوات. Right بيفتح خيارات المشغل.",
        "فتح سريع بلا انتظار" to "القائمة بتنفتح من الذاكرة على الجهاز، والتحديث بيصير بالخلفية وبيتبدّل لما يوصل — بلا شاشة تحميل واقفة.",
        "تحديث ذاتي" to "لما تنزل نسخة جديدة، التطبيق بيقولك وبيحدّث حاله من صفحة الإصدارات بضغطة."
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Box(Modifier.fillMaxSize().background(Color(0xFF08080A)), contentAlignment = Alignment.Center) {
            Column(
                Modifier.widthIn(max = 820.dp).padding(24.dp).verticalScroll(rememberScrollState())
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(4.dp).height(30.dp).background(accent))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Label("Eco TV", 26.sp, Color.White, FontWeight.Bold)
                        Label(
                            if (version.isBlank()) "مشغل IPTV للتلفزيون" else "مشغل IPTV للتلفزيون  ·  $version",
                            11.sp, Navy.dim
                        )
                    }
                }
                Spacer(Modifier.height(6.dp))
                Label("هاي شو بيعمل التطبيق، باختصار.", 12.sp, Navy.dimmer)
                Spacer(Modifier.height(14.dp))

                features.forEachIndexed { i, (title, body) ->
                    Row(
                        Modifier.fillMaxWidth().padding(vertical = 6.dp)
                            .background(Color(0x0AFFFFFF), RoundedCornerShape(8.dp))
                            .padding(horizontal = 12.dp, vertical = 9.dp)
                    ) {
                        Label("${i + 1}", 13.sp, accent, FontWeight.Bold, modifier = Modifier.width(24.dp))
                        Column {
                            Label(title, 14.sp, Color.White, FontWeight.SemiBold)
                            Spacer(Modifier.height(2.dp))
                            Label(body, 11.sp, Navy.dim, maxLines = 3)
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    StartButton(accent, start, onStart)
                    if (onClose != null) {
                        Box(
                            Modifier.clip(RoundedCornerShape(50))
                                .border(1.dp, Navy.hair, RoundedCornerShape(50))
                                .clickable(onClick = onClose)
                                .padding(horizontal = 18.dp, vertical = 9.dp)
                        ) { Label("رجوع", 12.sp, Navy.dim, FontWeight.SemiBold) }
                    }
                }
                Spacer(Modifier.height(10.dp))
                Label("بتحتاج رابط M3U أو Xtream Codes من مزوّدك. البيانات بتضل على تلفزيونك.", 9.sp, Navy.dimmer, maxLines = 2)
            }
        }
    }
}

@Composable
private fun StartButton(accent: Color, requester: FocusRequester, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        Modifier.focusRequester(requester)
            .clip(RoundedCornerShape(50))
            .background(if (focused) accent else accent.copy(alpha = 0.25f))
            .border(if (focused) 2.dp else 1.dp, accent, RoundedCornerShape(50))
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 26.dp, vertical = 10.dp)
    ) {
        Label("ابدأ", 14.sp, if (focused) Color.Black else Color.White, FontWeight.Bold)
    }
}
