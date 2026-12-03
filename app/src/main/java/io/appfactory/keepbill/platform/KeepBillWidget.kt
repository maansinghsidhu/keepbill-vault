package io.appfactory.keepbill.platform

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalContext
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.color.ColorProvider
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import io.appfactory.keepbill.MainActivity
import io.appfactory.keepbill.R
import io.appfactory.keepbill.data.local.KeepBillDatabase
import io.appfactory.keepbill.data.preferences.UserPreferencesRepository
import io.appfactory.keepbill.data.repository.VaultMapper
import io.appfactory.keepbill.domain.math.MoneyFormatter
import io.appfactory.keepbill.domain.math.WarrantyDeadlineCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class KeepBillWidgetState(
    val protectedTotalFormatted: String,
    val totalItemsCount: Int,
    val openReturnsCount: Int,
    val urgentOrExpiringCount: Int,
    val nextDeadlineLabel: String,
)

/**
 * Resizable Jetpack Glance Home Screen Widget ("Return & Warranty Radar")
 * supporting Light (Archival Stone) & Dark (Vault Obsidian) day/night palettes.
 */
class KeepBillWidget : GlanceAppWidget() {
    override suspend fun provideGlance(
        context: Context,
        id: GlanceId,
    ) {
        val state =
            withContext(Dispatchers.IO) {
                runCatching { loadWidgetState(context) }.getOrElse {
                    KeepBillWidgetState(
                        protectedTotalFormatted = MoneyFormatter.formatMinor(0L, "USD"),
                        totalItemsCount = 0,
                        openReturnsCount = 0,
                        urgentOrExpiringCount = 0,
                        nextDeadlineLabel = context.getString(R.string.widget_tap_to_open),
                    )
                }
            }
        val snapIntent = buildIntent(context, MainActivity.MODE_SNAP_RECEIPT)
        val radarIntent = buildIntent(context, MainActivity.MODE_EXPIRY_RADAR)

        provideContent {
            GlanceTheme {
                RadarWidgetCard(state = state, snapIntent = snapIntent, radarIntent = radarIntent)
            }
        }
    }

    private fun buildIntent(
        context: Context,
        mode: String,
    ): Intent = Intent(context, MainActivity::class.java).apply {
        action = "io.appfactory.keepbill.ACTION_${mode.uppercase()}"
        data = Uri.parse("keepbill://widget/$mode")
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        putExtra(MainActivity.EXTRA_LAUNCH_MODE, mode)
    }

    private suspend fun loadWidgetState(context: Context): KeepBillWidgetState {
        val dao = KeepBillDatabase.getInstance(context).keepBillDao()
        val settings = UserPreferencesRepository(context).getSettingsSync()
        val items = dao.getAllWithLinesSync().map { VaultMapper.toDomain(it) }
        val radar = WarrantyDeadlineCalculator.summarizeRadar(items, settings.defaultCurrency)
        val alerts =
            WarrantyDeadlineCalculator.findPendingAlerts(
                items = items,
                enable30d = settings.alerts30dEnabled,
                enable7d = settings.alerts7dEnabled,
            )
        val nextLabel =
            alerts.firstOrNull()?.let { context.getString(R.string.widget_next_deadline, it.title, it.daysRemaining) }
                ?: if (items.isEmpty()) {
                    context.getString(R.string.widget_empty)
                } else {
                    context.getString(R.string.widget_all_healthy)
                }

        return KeepBillWidgetState(
            protectedTotalFormatted = MoneyFormatter.formatMinor(radar.protectedTotalMinor, radar.currencyCode),
            totalItemsCount = radar.totalItems,
            openReturnsCount = radar.openReturnsCount,
            urgentOrExpiringCount = radar.urgent7dCount + radar.expiring30dCount,
            nextDeadlineLabel = nextLabel,
        )
    }
}

@Composable
private fun RadarWidgetCard(
    state: KeepBillWidgetState,
    snapIntent: Intent,
    radarIntent: Intent,
) {
    val context = LocalContext.current
    val bg = ColorProvider(day = Color(0xFFF6F4EE), night = Color(0xFF111316))
    val tray = ColorProvider(day = Color(0xFFEFECE3), night = Color(0xFF1C2026))
    val ink = ColorProvider(day = Color(0xFF15181C), night = Color(0xFFF2F0EA))
    val muted = ColorProvider(day = Color(0xFF4E555E), night = Color(0xFFB0B6BF))
    val teal = ColorProvider(day = Color(0xFF0F4C5C), night = Color(0xFF5CC3D8))
    val alertText = ColorProvider(day = Color(0xFF92400E), night = Color(0xFFFBBF24))

    Column(
        modifier = GlanceModifier.fillMaxSize().background(bg).cornerRadius(16.dp).padding(12.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                context.getString(R.string.widget_title),
                style = TextStyle(color = teal, fontSize = 13.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
            Spacer(modifier = GlanceModifier.defaultWeight())
            Text(
                context.getString(R.string.widget_items_count, state.totalItemsCount),
                style = TextStyle(color = muted, fontSize = 11.sp, fontWeight = FontWeight.Medium),
                maxLines = 1,
            )
        }
        Spacer(modifier = GlanceModifier.height(4.dp))
        Text(
            state.protectedTotalFormatted,
            style = TextStyle(color = ink, fontSize = 20.sp, fontWeight = FontWeight.Bold),
            maxLines = 1,
        )
        Spacer(modifier = GlanceModifier.height(4.dp))
        Box(
            modifier =
            GlanceModifier
                .fillMaxWidth()
                .background(tray)
                .cornerRadius(8.dp)
                .padding(horizontal = 8.dp, vertical = 5.dp),
        ) {
            val statusColor = if (state.urgentOrExpiringCount > 0) alertText else muted
            val radarSummary =
                context.getString(
                    R.string.widget_summary,
                    state.openReturnsCount,
                    state.urgentOrExpiringCount,
                    state.nextDeadlineLabel,
                )
            Text(
                text = radarSummary,
                style = TextStyle(color = statusColor, fontSize = 11.sp),
                maxLines = 1,
            )
        }
        Spacer(modifier = GlanceModifier.height(8.dp))
        WidgetButtonsRow(snapIntent = snapIntent, radarIntent = radarIntent)
    }
}

@Composable
private fun WidgetButtonsRow(
    snapIntent: Intent,
    radarIntent: Intent,
) {
    val context = LocalContext.current
    val tealBtn = ColorProvider(day = Color(0xFF0F4C5C), night = Color(0xFF5CC3D8))
    val onTealBtn = ColorProvider(day = Color.White, night = Color(0xFF042C36))
    val tray = ColorProvider(day = Color(0xFFEFECE3), night = Color(0xFF1C2026))
    val ink = ColorProvider(day = Color(0xFF15181C), night = Color(0xFFF2F0EA))
    Row(modifier = GlanceModifier.fillMaxWidth()) {
        Box(
            modifier =
            GlanceModifier
                .defaultWeight()
                .height(48.dp)
                .background(tealBtn)
                .cornerRadius(10.dp)
                .padding(horizontal = 8.dp)
                .clickable(actionStartActivity(snapIntent)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                context.getString(R.string.widget_btn_quick_snap),
                style = TextStyle(color = onTealBtn, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
        Spacer(modifier = GlanceModifier.width(8.dp))
        Box(
            modifier =
            GlanceModifier
                .height(48.dp)
                .background(tray)
                .cornerRadius(10.dp)
                .padding(horizontal = 12.dp)
                .clickable(actionStartActivity(radarIntent)),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                context.getString(R.string.widget_btn_open_radar),
                style = TextStyle(color = ink, fontSize = 12.sp, fontWeight = FontWeight.Bold),
                maxLines = 1,
            )
        }
    }
}

class KeepBillWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = KeepBillWidget()
}

object KeepBillWidgetUpdater {
    suspend fun refreshAll(context: Context) {
        try {
            KeepBillWidget().updateAll(context.applicationContext)
        } catch (_: IllegalStateException) {
            // Safe no-op in Robolectric / headless unit tests
        } catch (_: IllegalArgumentException) {
            // Host app widget provider may be unavailable
        } catch (_: SecurityException) {
            // Launcher widget permission may be restricted
        }
    }
}
