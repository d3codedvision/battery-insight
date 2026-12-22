package app.batteryinsight.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import app.batteryinsight.R
import app.batteryinsight.telemetry.BatteryReading
import app.batteryinsight.ui.charge.HeroStatus
import app.batteryinsight.ui.charge.heroStatus
import app.batteryinsight.ui.theme.LocalStatusColors

// Cards shared by the Charge and Use screens.

@Composable
fun DesignCard(large: Boolean = false, content: @Composable ColumnScope.() -> Unit) {
    OutlinedCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(if (large) 20.dp else 16.dp)) {
        Column(
            modifier = Modifier.padding(if (large) 24.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(if (large) 16.dp else 8.dp),
            content = content,
        )
    }
}

@Composable
fun BatteryHeroCard(reading: BatteryReading?, plugged: Boolean, footer: @Composable ColumnScope.() -> Unit = {}) {
    val percentText = reading?.levelPercent?.let { stringResource(R.string.common_percent, it) }
        ?: stringResource(R.string.common_percent_unknown)
    val status = heroStatus(reading?.status, plugged)
    val colors = LocalStatusColors.current
    val scheme = MaterialTheme.colorScheme
    val accent = when (status) {
        HeroStatus.CHARGING, HeroStatus.FULL -> colors.charge
        HeroStatus.DISCHARGING -> colors.discharge
        HeroStatus.PAUSED, HeroStatus.UNKNOWN -> scheme.onSurfaceVariant
    }
    val levelDescription = stringResource(R.string.cd_battery_level, percentText)

    DesignCard(large = true) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(percentText, style = MaterialTheme.typography.displaySmall)
                StatusPill(status, accent)
            }
            Box(
                modifier = Modifier.size(96.dp).semantics { contentDescription = levelDescription },
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(
                    progress = { (reading?.levelPercent ?: 0) / 100f },
                    modifier = Modifier.size(96.dp).clearAndSetSemantics { },
                    color = accent,
                    trackColor = scheme.outlineVariant,
                    strokeWidth = 8.dp,
                    gapSize = 0.dp,
                )
                Icon(
                    painterResource(
                        when (status) {
                            HeroStatus.CHARGING -> R.drawable.ic_battery_charging_80
                            HeroStatus.FULL -> R.drawable.ic_battery_full
                            else -> R.drawable.ic_battery_5_bar
                        },
                    ),
                    contentDescription = null,
                    modifier = Modifier.size(28.dp),
                    tint = accent,
                )
            }
        }
        footer()
    }
}

@Composable
private fun StatusPill(status: HeroStatus, accent: Color) {
    val colors = LocalStatusColors.current
    val (icon, label) = when (status) {
        HeroStatus.CHARGING -> R.drawable.ic_bolt to R.string.charge_status_charging
        HeroStatus.FULL -> R.drawable.ic_check_circle to R.string.charge_status_full
        HeroStatus.PAUSED -> R.drawable.ic_pause_circle to R.string.charge_status_paused
        HeroStatus.DISCHARGING -> R.drawable.ic_south to R.string.charge_status_discharging
        HeroStatus.UNKNOWN -> R.drawable.ic_battery_5_bar to R.string.charge_status_unknown
    }
    Surface(
        shape = CircleShape,
        color = when (status) {
            HeroStatus.CHARGING, HeroStatus.FULL -> colors.chargeContainer
            HeroStatus.DISCHARGING -> colors.dischargePill
            HeroStatus.PAUSED, HeroStatus.UNKNOWN -> MaterialTheme.colorScheme.surfaceVariant
        },
        contentColor = accent,
        border = if (status == HeroStatus.DISCHARGING) BorderStroke(1.dp, colors.dischargePillBorder) else null,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(painterResource(icon), contentDescription = null, modifier = Modifier.size(18.dp))
            Text(stringResource(label), style = MaterialTheme.typography.labelLarge)
        }
    }
}

/** Shows a dash for a missing value, and tells screen readers why. */
@Composable
fun ValueOrDash(value: String?, style: TextStyle) {
    val unavailable = stringResource(R.string.unavailable_on_device)
    Text(
        value ?: stringResource(R.string.common_dash),
        style = style,
        modifier = if (value == null) Modifier.semantics { contentDescription = unavailable } else Modifier,
    )
}
