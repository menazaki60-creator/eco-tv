package com.navytv.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.navytv.player.data.Channel
import com.navytv.player.data.Programme

/* ---- the design system he sent: #0F172A base, #1E293B cards, #38BDF8 cyan, #6366F1 indigo ---- */
private val BASE = Color(0xFF0F172A)
private val RAIL = Color(0xFF0B1220)
private val CARD = Color(0xFF1E293B)
private val EDGE = Color(0xFF334155)
private val CYAN = Color(0xFF38BDF8)
private val INDIGO = Color(0xFF6366F1)
private val INK = Color(0xFFE2E8F0)
private val DIM = Color(0xFF94A3B8)
private val DIMMER = Color(0xFF64748B)

private data class RailItem(val id: String, val label: String, val glyph: String)

private val RAIL_ITEMS = listOf(
    RailItem("live", "Live TV", "▣"),
    RailItem("guide", "Guide", "▤"),
    RailItem("movies", "Movies", "▥"),
    RailItem("series", "Series", "❐")
)

/**
 * The Guide screen, to his TiviMate 6 layout: icon rail on the left, clock header with the category
 * chips, the live preview card, then the EPG grid with a time ruler, a channel column, programme
 * blocks, the current programme outlined and a now-line.
 */
@Composable
fun GuideScreen(
    ui: MainUi,
    accent: Color,
    day: Map<String, List<Programme>>,
    onSection: (String) -> Unit,
    onPlay: (Channel) -> Unit,
    onSettings: () -> Unit
) {
    val channels = remember(ui.channels) { ui.channels.take(40) }
    var chip by remember { mutableStateOf(0) }
    val chips = listOf("All Channels", "Sports", "Entertainment", "News", "Movies")
    val shown = remember(channels, chip) {
        if (chip == 0) channels else channels.filter { c ->
            val g = c.group.lowercase()
            when (chip) {
                1 -> g.contains("رياض") || g.contains("sport")
                2 -> g.contains("عام") || g.contains("entertain") || g.contains("متنوع")
                3 -> g.contains("أخبار") || g.contains("اخبار") || g.contains("news")
                else -> g.contains("أفلام") || g.contains("افلام") || g.contains("movie")
            }
        }.ifEmpty { channels }
    }
    var focusedChannel by remember(shown) { mutableStateOf(shown.firstOrNull()) }

    // the window: half an hour back, four hours wide
    val nowMs = System.currentTimeMillis()
    val stepMs = 30L * 60_000L
    val fromMs = remember(nowMs) { (nowMs / stepMs) * stepMs - stepMs }
    val toMs = fromMs + 4L * 3600_000L
    val pxPerMin = 4.0f

    val railFocus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { railFocus.requestFocus() } }

    Row(Modifier.fillMaxSize().background(BASE)) {
        /* ---------------- rail ---------------- */
        Column(
            Modifier.width(140.dp).fillMaxHeight().background(RAIL)
                .border(1.dp, EDGE.copy(alpha = 0.6f))
                .padding(vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            RailEntry("", "◯", false, null) {}
            Spacer(Modifier.height(10.dp))
            RailEntry("", "⌕", false, null) {}
            Spacer(Modifier.height(14.dp))
            Box(Modifier.fillMaxWidth(0.7f).height(1.dp).background(EDGE.copy(alpha = 0.5f)))
            Spacer(Modifier.height(14.dp))
            RAIL_ITEMS.forEachIndexed { i, item ->
                RailEntry(
                    item.label, item.glyph, item.id == "guide",
                    if (i == 0) railFocus else null
                ) { onSection(item.id) }
            }
            Spacer(Modifier.weight(1f))
            RailEntry("Settings", "⚙", false, null) { onSettings() }
        }

        /* ---------------- content ---------------- */
        Column(Modifier.fillMaxSize().padding(start = 24.dp, end = 24.dp, top = 20.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.Bottom) {
                        Text(ui.clock.ifBlank { "9:27 PM" }, color = Color.White, fontSize = 54.sp, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.width(16.dp))
                        if (ui.weatherTemp != null) {
                            Text("${ui.weatherTemp}°C", color = INK, fontSize = 26.sp)
                            Spacer(Modifier.width(14.dp))
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(ui.dateLine, color = DIM, fontSize = 18.sp)
                    Spacer(Modifier.height(10.dp))
                    Row {
                        listOf("4K", "Wi-Fi", "Cast", "ECO").forEach { b ->
                            Box(
                                Modifier.padding(end = 8.dp).clip(RoundedCornerShape(8.dp))
                                    .background(CARD).border(1.dp, EDGE, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                            ) { Text(b, color = DIM, fontSize = 12.sp) }
                        }
                    }
                }
                Row {
                    chips.forEachIndexed { i, c ->
                        val active = i == chip
                        Box(
                            Modifier.padding(start = 8.dp)
                                .clip(RoundedCornerShape(26.dp))
                                .background(if (active) CARD else CARD.copy(alpha = 0.75f))
                                .border(
                                    if (active) 2.dp else 1.dp,
                                    if (active) CYAN else EDGE,
                                    RoundedCornerShape(26.dp)
                                )
                                .clickable { chip = i }
                                .padding(horizontal = 18.dp, vertical = 10.dp)
                        ) { Text(c, color = if (active) Color.White else INK, fontSize = 16.sp) }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))
            PreviewCard(ui, focusedChannel, day, accent)
            Spacer(Modifier.height(18.dp))

            /* ---------------- grid ---------------- */
            val timeLabels = remember(fromMs) {
                (0..8).map { k ->
                    val t = fromMs + k * stepMs
                    val cal = java.util.Calendar.getInstance().apply { timeInMillis = t }
                    val h = cal.get(java.util.Calendar.HOUR_OF_DAY)
                    val m = cal.get(java.util.Calendar.MINUTE)
                    val ampm = if (h < 12) "AM" else "PM"
                    val h12 = when { h == 0 -> 12; h > 12 -> h - 12; else -> h }
                    val label = if (m == 0) "$h12:00 $ampm" else "$h12:30 $ampm"
                    label to ((t - fromMs) / 60000f) * pxPerMin
                }
            }
            Box(Modifier.fillMaxWidth().height(30.dp)) {
                timeLabels.forEach { (label, x) ->
                    Box(Modifier.offset(x = 341.dp + x.dp)) {
                        Text(label, color = INK, fontSize = 13.sp)
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(1.dp).background(EDGE.copy(alpha = 0.6f)))
            Spacer(Modifier.height(6.dp))

            Box(Modifier.fillMaxSize()) {
                LazyColumn(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    items(shown, key = { it.key }) { ch ->
                        GuideRow(
                            channel = ch,
                            programmes = day[ch.key].orEmpty(),
                            fromMs = fromMs,
                            toMs = toMs,
                            pxPerMin = pxPerMin,
                            accent = accent,
                            onFocusRow = { focusedChannel = ch },
                            onPlay = { onPlay(ch) }
                        )
                    }
                }
                // the now-line, drawn over the rows
                val nowX = 341 + (((nowMs - fromMs) / 60000f) * pxPerMin)
                if (nowMs in fromMs..toMs) {
                    Box(
                        Modifier.offset(x = nowX.dp).width(2.dp).fillMaxHeight()
                            .background(CYAN.copy(alpha = 0.9f))
                    )
                }
            }
        }
    }
}

@Composable
private fun RailEntry(label: String, glyph: String, active: Boolean, requester: FocusRequester?, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    Box(
        Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (active) CARD else Color.Transparent)
            .border(
                if (focused) 2.dp else if (active) 1.dp else 0.dp,
                if (focused) INDIGO else if (active) EDGE else Color.Transparent,
                RoundedCornerShape(10.dp)
            )
            .then(if (requester != null) Modifier.focusRequester(requester) else Modifier)
            .focusable()
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(glyph, color = if (active || focused) Color.White else DIM, fontSize = 22.sp)
            if (label.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(label, color = if (active || focused) Color.White else DIM, fontSize = 11.sp)
            }
        }
        if (active) {
            Box(
                Modifier.align(Alignment.CenterStart).width(4.dp).height(46.dp)
                    .background(CYAN, RoundedCornerShape(2.dp))
            )
        }
    }
}

@Composable
private fun PreviewCard(
    ui: MainUi,
    channel: Channel?,
    day: Map<String, List<Programme>>,
    accent: Color
) {
    val nowMs = System.currentTimeMillis()
    val now = channel?.let { day[it.key]?.firstOrNull { p -> p.startMs <= nowMs && p.endMs > nowMs } }
    val progress = if (now != null && now.endMs > now.startMs)
        ((nowMs - now.startMs).toFloat() / (now.endMs - now.startMs)).coerceIn(0f, 1f) else 0f
    Row(
        Modifier.fillMaxWidth().height(150.dp).clip(RoundedCornerShape(14.dp))
            .background(CARD.copy(alpha = 0.92f)).border(1.dp, EDGE, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.width(240.dp).fillMaxHeight().clip(RoundedCornerShape(10.dp))
                .background(Brush.linearGradient(listOf(Color(0xFF1E3A5F), Color(0xFF0F172A))))
        ) {
            Box(
                Modifier.align(Alignment.TopStart).padding(8.dp).clip(RoundedCornerShape(6.dp))
                    .background(Color(0xFFDC2626)).padding(horizontal = 8.dp, vertical = 3.dp)
            ) { Text("LIVE", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(channel?.let { channelLabel(it.name) } ?: "—", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(2.dp))
            Text(now?.title ?: "لا يوجد دليل لهذه القناة", color = INK, fontSize = 18.sp)
            Spacer(Modifier.height(8.dp))
            Box(Modifier.fillMaxWidth(0.7f).height(3.dp).background(EDGE, RoundedCornerShape(2.dp))) {
                Box(Modifier.fillMaxWidth(progress).height(3.dp).background(CYAN, RoundedCornerShape(2.dp)))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                if (now != null) "${fmt(now.startMs)} - ${fmt(now.endMs)}" else "",
                color = DIM, fontSize = 13.sp
            )
            if (now?.desc != null) {
                Spacer(Modifier.height(4.dp))
                Text(now.desc!!.take(140), color = DIMMER, fontSize = 13.sp, maxLines = 2)
            }
        }
    }
}

@Composable
private fun GuideRow(
    channel: Channel,
    programmes: List<Programme>,
    fromMs: Long,
    toMs: Long,
    pxPerMin: Float,
    accent: Color,
    onFocusRow: () -> Unit,
    onPlay: () -> Unit
) {
    val nowMs = System.currentTimeMillis()
    Row(Modifier.fillMaxWidth().height(64.dp)) {
        Row(
            Modifier.width(333.dp).fillMaxHeight()
                .clip(RoundedCornerShape(6.dp))
                .background(Color(0xFF1B2130))
                .border(1.dp, EDGE.copy(alpha = 0.5f), RoundedCornerShape(6.dp))
                .onFocusChanged { if (it.isFocused) onFocusRow() }
                .focusable()
                .clickable(onClick = onPlay)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(channel.number.toString().padStart(3, '0'), color = DIMMER, fontSize = 12.sp)
            Spacer(Modifier.width(10.dp))
            ChannelLogo(channel = channel, size = 30.dp, accent = accent)
            Spacer(Modifier.width(10.dp))
            Text(channelLabel(channel.name), color = INK, fontSize = 15.sp, maxLines = 1)
        }
        Spacer(Modifier.width(8.dp))
        Row(Modifier.fillMaxHeight()) {
            val visible = programmes.filter { it.endMs > fromMs && it.startMs < toMs }
            if (visible.isEmpty()) {
                Box(
                    Modifier.width(200.dp).fillMaxHeight().clip(RoundedCornerShape(6.dp))
                        .background(CARD.copy(alpha = 0.5f)).padding(10.dp),
                    contentAlignment = Alignment.CenterStart
                ) { Text("لا يوجد دليل لهذه القناة", color = DIMMER, fontSize = 12.sp) }
            }
            visible.forEach { p ->
                val startX = ((p.startMs.coerceAtLeast(fromMs) - fromMs) / 60000f) * pxPerMin
                val endX = ((p.endMs.coerceAtMost(toMs) - fromMs) / 60000f) * pxPerMin
                val w = (endX - startX).coerceAtLeast(40f)
                val live = p.startMs <= nowMs && p.endMs > nowMs
                Box(
                    Modifier.padding(end = 3.dp).width(w.dp).fillMaxHeight()
                        .clip(RoundedCornerShape(6.dp))
                        .background(if (live) Color(0xFF26364E) else CARD.copy(alpha = 0.82f))
                        .border(if (live) 2.dp else 1.dp, if (live) CYAN else EDGE.copy(alpha = 0.7f), RoundedCornerShape(6.dp))
                        .clickable(onClick = onPlay)
                        .padding(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Column {
                        Text(p.title, color = Color.White, fontSize = 14.sp, maxLines = 1)
                        Spacer(Modifier.height(2.dp))
                        Text("${fmt(p.startMs)} - ${fmt(p.endMs)}", color = DIM, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
