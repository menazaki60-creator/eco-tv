package com.navytv.player.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import androidx.compose.ui.draw.paint
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.navytv.player.data.Channel
import com.navytv.player.data.Programme

private sealed class RowItem {
    data class Header(val title: String) : RowItem()
    data class Entry(val channel: Channel) : RowItem()
}

@Composable
fun MainScreen(
    ui: MainUi,
    accent: Color,
    player: ExoPlayer?,
    forcedFocusKey: String? = null,
    onChannel: (Channel) -> Unit,
    onSettings: () -> Unit,
    onLinkGuide: () -> Unit
) {
    var mode by remember { mutableStateOf(ListMode.All) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 10.dp)) {
        TopBar(ui, accent)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.weight(1f)) {
            ChannelPane(
                modifier = Modifier.weight(if (ui.epgOn) 1.28f else 1.85f).fillMaxHeight(),
                ui = ui,
                mode = mode,
                accent = accent,
                forcedFocusKey = forcedFocusKey,
                onChannel = onChannel
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(if (ui.epgOn) 1f else 0.8f).fillMaxHeight()) {
                PreviewBox(
                    channel = ui.current,
                    player = player,
                    accent = accent,
                    modifier = Modifier.fillMaxWidth().height(150.dp)
                )
                Spacer(Modifier.height(6.dp))
                DetailCard(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    ui = ui,
                    accent = accent,
                    onLinkGuide = onLinkGuide
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        BottomBar(mode, accent, onMode = { mode = it }, onSettings = onSettings)
    }
}

@Composable
private fun TopBar(ui: MainUi, accent: Color) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(Color(0xB30A0E1F))
                .border(1.dp, Navy.hair, RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(Modifier.size(6.dp).clip(CircleShape).background(if (ui.current != null) accent else Navy.dimmer))
            Spacer(Modifier.width(6.dp))
            Label(
                ui.current?.name ?: Brand.name,
                10.sp,
                Navy.text,
                FontWeight.SemiBold,
                maxLines = 1,
                modifier = Modifier.widthIn(max = 200.dp)
            )
        }
        Spacer(Modifier.weight(1f))
        if (ui.loading) {
            Label("Loading playlist…", 9.sp, accent, FontWeight.Medium)
            Spacer(Modifier.width(10.dp))
        }
        Row(
            Modifier
                .clip(RoundedCornerShape(50))
                .background(Color(0xB30A0E1F))
                .border(1.dp, Navy.hair, RoundedCornerShape(50))
                .padding(horizontal = 10.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Label(Brand.name, 10.sp, Navy.text, FontWeight.Bold)
            Spacer(Modifier.width(8.dp))
            Label("${ui.current?.number ?: 0} / ${ui.channels.size}", 10.sp, Navy.dim)
        }
    }
}

@Composable
private fun ChannelPane(
    modifier: Modifier,
    ui: MainUi,
    mode: ListMode,
    accent: Color,
    forcedFocusKey: String?,
    onChannel: (Channel) -> Unit
) {
    val items = remember(ui.channels, ui.favourites, mode) {
        val out = ArrayList<RowItem>()
        if (mode == ListMode.Favourites) {
            ui.channels.filter { ui.favourites.contains(it.key) }.forEach { out.add(RowItem.Entry(it)) }
        } else {
            var lastGroup: String? = null
            for (channel in ui.channels) {
                if (channel.group != lastGroup) {
                    out.add(RowItem.Header(channel.group))
                    lastGroup = channel.group
                }
                out.add(RowItem.Entry(channel))
            }
        }
        out
    }
    val firstRow = remember { FocusRequester() }
    val startIndex = remember(items, ui.current?.key) {
        val idx = items.indexOfFirst { it is RowItem.Entry && it.channel.key == ui.current?.key }
        if (idx > 2) idx - 2 else 0
    }
    val listState = androidx.compose.foundation.lazy.rememberLazyListState(initialFirstVisibleItemIndex = startIndex)
    LaunchedEffect(items.size, mode) {
        runCatching { firstRow.requestFocus() }
    }
    if (items.isEmpty()) {
        Box(modifier, contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Label(if (ui.channels.isEmpty()) "لا توجد قنوات بعد" else "لا قنوات في المفضلة", 13.sp, Navy.dim)
                Spacer(Modifier.height(4.dp))
                Label("Settings ← playlist URL", 10.sp, Navy.dimmer)
            }
        }
        return
    }
    LazyColumn(state = listState, modifier = modifier, verticalArrangement = Arrangement.spacedBy(3.dp)) {
        itemsIndexed(items) { index, item ->
            when (item) {
                is RowItem.Header -> GroupHeader(item.title, accent)
                is RowItem.Entry -> ChannelRow(
                    channel = item.channel,
                    now = ui.nowByChannel[item.channel.key],
                    accent = accent,
                    playing = ui.current?.key == item.channel.key,
                    favourite = ui.favourites.contains(item.channel.key),
                    forcedFocus = forcedFocusKey == item.channel.key,
                    requester = if (index == 0) firstRow else null,
                    onClick = { onChannel(item.channel) }
                )
            }
        }
    }
}

@Composable
private fun GroupHeader(title: String, accent: Color) {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 1.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Label("‹", 11.sp, accent, FontWeight.Bold)
        Spacer(Modifier.width(5.dp))
        Label(title.uppercase(), 9.sp, accent, FontWeight.SemiBold)
        Spacer(Modifier.width(5.dp))
        Label("›", 11.sp, accent, FontWeight.Bold)
    }
}

@Composable
private fun ChannelRow(
    channel: Channel,
    now: Programme?,
    accent: Color,
    playing: Boolean,
    favourite: Boolean,
    forcedFocus: Boolean,
    requester: FocusRequester?,
    onClick: () -> Unit
) {
    var focused by remember { mutableStateOf(false) }
    val isFocused = focused || forcedFocus
    val nowMs = System.currentTimeMillis()
    val minutesLeft = now?.let { ((it.endMs - nowMs) / 60000L).toInt().coerceAtLeast(0) } ?: -1
    val progress = now?.let {
        val span = (it.endMs - it.startMs).toFloat().coerceAtLeast(1f)
        ((nowMs - it.startMs).toFloat() / span).coerceIn(0f, 1f)
    } ?: 0f

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .height(40.dp)
            .clip(RoundedCornerShape(50))
            .then(
                if (isFocused) Modifier.paint(painterResource(Skin.ROW_SEL), contentScale = ContentScale.FillBounds)
                else Modifier.background(Navy.row)
            )
            .border(
                if (isFocused) 1.dp else 1.dp,
                if (isFocused) Color(0xFFFF9AA2) else Color(0x1AFFFFFF),
                RoundedCornerShape(50)
            )
            .then(if (requester != null) Modifier.focusRequester(requester) else Modifier)
            .onFocusChanged { focused = it.isFocused }
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
    ) {
        Label(
            channel.number.toString(),
            if (isFocused) 14.sp else 11.sp,
            if (isFocused) Navy.text else Navy.dim,
            FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.width(if (isFocused) 32.dp else 26.dp)
        )
        ChannelDisc(
            number = channel.number,
            logo = channel.logo,
            accent = accent,
            size = if (isFocused) 38.dp else 26.dp,
            ring = playing || isFocused
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Label(
                channel.name,
                if (isFocused) 10.sp else 9.sp,
                if (isFocused) Navy.dim else Navy.dimmer,
                FontWeight.Medium
            )
            Label(
                now?.title ?: if (playing) "LIVE" else "",
                if (isFocused) 15.sp else 11.sp,
                if (isFocused) Navy.text else Navy.dim,
                if (isFocused) FontWeight.Bold else FontWeight.Normal
            )
        }
        if (favourite) {
            Label("★", 10.sp, Accents.gold)
            Spacer(Modifier.width(4.dp))
        }
        if (playing) {
            Box(Modifier.size(5.dp).clip(CircleShape).background(accent))
            Spacer(Modifier.width(5.dp))
        }
        if (minutesLeft >= 0) {
            Column(horizontalAlignment = Alignment.End) {
                Label("$minutesLeft min left", 8.sp, Navy.dimmer, maxLines = 1)
                Spacer(Modifier.height(2.dp))
                TimeBar(progress, accent, width = if (isFocused) 120.dp else 84.dp)
            }
        }
    }
}

@Composable
private fun DetailCard(
    modifier: Modifier,
    ui: MainUi,
    accent: Color,
    onLinkGuide: () -> Unit
) {
    Column(
        modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Navy.card)
            .border(1.dp, Navy.hair, RoundedCornerShape(16.dp))
            .padding(12.dp)
    ) {
        Row(Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) {
                Label(
                    ui.now?.title ?: ui.current?.name ?: "No channel yet",
                    16.sp,
                    Navy.text,
                    FontWeight.Bold,
                    maxLines = 2
                )
                if (!ui.epgOn || ui.now == null) {
                    Label(if (!ui.epgOn) "الدليل متوقف" else "لا يوجد دليل لهذه القناة", 9.sp, Navy.dimmer)
                }
                val meta = listOfNotNull(
                    ui.now?.year,
                    ui.now?.category,
                    ui.now?.let { "${fmt(it.startMs)} - ${fmt(it.endMs)}" }
                ).joinToString("  ·  ")
                if (ui.epgOn && meta.isNotEmpty()) Label(meta, 9.sp, Navy.dim)
                if (ui.epgOn && ui.now != null) {
                    Spacer(Modifier.height(4.dp))
                    Label(ui.infoExtract ?: ui.now?.desc ?: "لا يوجد وصف لهذا البرنامج", 9.sp, Navy.dim, maxLines = 4)
                }
            }
            val art = ui.infoImage ?: ui.now?.icon
            if (ui.epgOn && ui.now != null && !art.isNullOrBlank()) {
                Spacer(Modifier.width(8.dp))
                PosterBox(art, 78.dp, 108.dp)
            }
        }

        Spacer(Modifier.height(6.dp))
        if (ui.epgOn && ui.next.isNotEmpty()) {
            Label("Coming up", 8.sp, Navy.dimmer, FontWeight.SemiBold)
            ui.next.take(2).forEach { programme ->
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 1.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Label(fmt(programme.startMs), 9.sp, accent, FontWeight.SemiBold, modifier = Modifier.width(40.dp))
                    Label(programme.title, 9.sp, Navy.dim, maxLines = 1)
                }
            }
        }

        Spacer(Modifier.height(5.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Chip(ui.stats.resolution, accent, filled = true)
            if (ui.stats.fps != "—") Chip(ui.stats.fps, accent)
            if (ui.stats.video != "—") Chip(ui.stats.video, accent)
            if (ui.stats.audio != "—") Chip(ui.stats.audio, accent)
        }

        Spacer(Modifier.height(5.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Label("Playing channel", 8.sp, Navy.dimmer, FontWeight.SemiBold)
            Spacer(Modifier.weight(1f))
            if (ui.canLinkGuide) {
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, accent, RoundedCornerShape(50))
                        .clickable(onClick = onLinkGuide)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) { Label("ربط دليل القناة", 8.sp, accent, FontWeight.SemiBold) }
            }
        }
        StatLine("Resolution", ui.stats.resolution, accent)
        StatLine("Video", ui.stats.video, accent)
        StatLine("Audio", ui.stats.audio, accent)
        StatLine("Bitrate", if (ui.stats.bitrateKbps > 0) "%.2f Mb/s".format(ui.stats.bitrateKbps / 1024f) else "—", accent)
        StatLine("Stream", ui.stats.state, accent)

        Spacer(Modifier.weight(1f))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TechIcon(IconKind.CLOCK, Navy.dimmer, 10.dp)
                    Spacer(Modifier.width(4.dp))
                    Label(ui.clock, 20.sp, Navy.text, FontWeight.Bold)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Label(ui.dateLine, 8.sp, Navy.dim, maxLines = 1)
                    if (ui.weatherTemp != null) {
                        Spacer(Modifier.width(6.dp))
                        TechIcon(weatherIcon(ui.weatherCode), Navy.dim, 9.dp)
                        Spacer(Modifier.width(3.dp))
                        Label("${ui.weatherTemp}°C", 8.sp, Navy.dim, maxLines = 1)
                    }
                }
            }
            Spacer(Modifier.weight(1f))
            if (ui.remaining.isNotEmpty()) {
                Column(horizontalAlignment = Alignment.End) {
                    Label("باقي", 8.sp, Navy.dimmer)
                    Label(ui.remaining, 11.sp, accent, FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
fun PreviewBox(channel: Channel?, player: ExoPlayer?, accent: Color, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(10.dp)).background(Color(0xFF05070F))) {
        if (player != null) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                        setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
                        this.player = player
                    }
                },
                update = { it.player = player },
                onRelease = { it.player = null },
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Box(
                Modifier.fillMaxSize().background(
                    Brush.verticalGradient(listOf(Color(0xFF1A2145), Color(0xFF05070F)))
                ),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (!channel?.logo.isNullOrBlank()) {
                        AsyncImage(
                            model = channel?.logo,
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    Label(channel?.name ?: "No stream", 12.sp, Navy.dimmer, FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
private fun BottomBar(mode: ListMode, accent: Color, onMode: (ListMode) -> Unit, onSettings: () -> Unit) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendItem("All", IconKind.LIST, accent, mode == ListMode.All, accent) { onMode(ListMode.All) }
        LegendItem("Favourites", IconKind.STAR, Accents.red, mode == ListMode.Favourites, accent) { onMode(ListMode.Favourites) }
        Spacer(Modifier.weight(1f))
        LegendItem("Settings", IconKind.GEAR, Navy.dim, false, accent, onSettings)
    }
}

fun fmt(ms: Long): String =
    java.text.SimpleDateFormat("HH:mm", java.util.Locale.US).format(java.util.Date(ms))
