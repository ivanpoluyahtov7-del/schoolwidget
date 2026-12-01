package ru.schoolwidget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import java.time.LocalDateTime

private val White = ColorProvider(Color.White)
private val WhiteSoft = ColorProvider(Color(0xCCFFFFFF))
private val Sand = ColorProvider(Color(0xFFFFD98A)) // цвет подписи «Завтра»

class SchoolWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val now = LocalDateTime.now()
        val state = ScheduleEngine.compute(now)
        // Каждый раз, когда виджет перерисовывается, ставим следующий будильник.
        RefreshScheduler.schedule(context, now)

        provideContent {
            Content(state)
        }
    }
}

@Composable
private fun Content(state: WidgetState?) {
    Box(
        modifier = GlanceModifier
            .fillMaxSize()
            .appWidgetBackground()
            .background(ImageProvider(R.drawable.widget_bg))
            .cornerRadius(28.dp)
            .padding(14.dp),
    ) {
        if (state == null) {
            Box(GlanceModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    "Уроков нет — отдыхай 🎉",
                    style = TextStyle(color = White, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                )
            }
        } else {
            Lesson(state)
        }
    }
}

@Composable
private fun Lesson(state: WidgetState) {
    // На низких виджетах влезает только 2 урока в панель «Дальше».
    val maxLater = if (LocalSize.current.height >= 140.dp) 3 else 2

    Row(
        modifier = GlanceModifier.fillMaxSize(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // ---------- Левая часть ----------
        Column(modifier = GlanceModifier.defaultWeight().fillMaxHeight()) {
            Text(
                "СЛЕДУЮЩИЙ УРОК",
                style = TextStyle(color = WhiteSoft, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            Spacer(GlanceModifier.height(6.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = GlanceModifier
                        .size(44.dp)
                        .background(ImageProvider(R.drawable.icon_bg)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(state.next.lesson.emoji, style = TextStyle(fontSize = 24.sp))
                }
                Spacer(GlanceModifier.width(10.dp))
                Column {
                    val hasRoom = state.next.lesson.rooms.isNotBlank()
                    Text(
                        state.next.lesson.subject,
                        style = TextStyle(
                            color = White,
                            fontSize = if (hasRoom) 15.sp else 13.sp,
                            fontWeight = FontWeight.Bold,
                        ),
                        maxLines = if (hasRoom) 1 else 3,
                    )
                    if (hasRoom) {
                        Spacer(GlanceModifier.height(3.dp))
                        Box(
                            modifier = GlanceModifier
                                .background(ImageProvider(R.drawable.chip_bg))
                                .padding(horizontal = 8.dp, vertical = 2.dp),
                        ) {
                            Text(
                                "каб. ${state.next.lesson.rooms}",
                                style = TextStyle(color = White, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }

            Spacer(GlanceModifier.defaultWeight())

            Text(
                ScheduleEngine.range(state.next.bell),
                style = TextStyle(color = White, fontSize = 24.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            Text(
                state.dayLabel,
                style = TextStyle(color = Sand, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            Spacer(GlanceModifier.height(8.dp))

            // Точки: сколько уроков в дне и какой из них сейчас показан.
            Row(verticalAlignment = Alignment.CenterVertically) {
                for (i in 0 until state.totalInDay.coerceAtMost(10)) {
                    Image(
                        provider = ImageProvider(
                            if (i == state.indexInDay) R.drawable.dot_on else R.drawable.dot_off,
                        ),
                        contentDescription = null,
                        modifier = GlanceModifier.size(6.dp),
                    )
                    Spacer(GlanceModifier.width(5.dp))
                }
            }
        }

        Spacer(GlanceModifier.width(8.dp))

        // ---------- Правая панель «Дальше» ----------
        Column(
            modifier = GlanceModifier
                .width(136.dp)
                .fillMaxHeight()
                .background(ImageProvider(R.drawable.panel_bg))
                .padding(10.dp),
        ) {
            Text(
                "ДАЛЬШЕ",
                style = TextStyle(color = WhiteSoft, fontSize = 10.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            Spacer(GlanceModifier.height(4.dp))

            val shown = state.later.take(maxLater)
            if (shown.isEmpty()) {
                Text(
                    "Это последний урок",
                    style = TextStyle(color = White, fontSize = 12.sp, fontWeight = FontWeight.Medium),
                )
            } else {
                shown.forEach { slot ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(slot.lesson.emoji, style = TextStyle(fontSize = 13.sp))
                        Spacer(GlanceModifier.width(4.dp))
                        Text(
                            slot.lesson.short,
                            style = TextStyle(color = White, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                        )
                    }
                    Text(
                        if (slot.lesson.rooms.isBlank()) {
                            ScheduleEngine.time(slot.bell.start)
                        } else {
                            "${ScheduleEngine.time(slot.bell.start)} · каб. ${slot.lesson.rooms}"
                        },
                        style = TextStyle(color = WhiteSoft, fontSize = 9.sp, fontWeight = FontWeight.Medium),
                        maxLines = 1,
                    )
                    Spacer(GlanceModifier.height(4.dp))
                }
            }
        }
    }
}
