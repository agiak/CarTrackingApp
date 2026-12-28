package com.agcoding.cartrackingapp.presentation.insights.components

import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import com.agcoding.cartrackingapp.domain.model.AnomalyType
import com.agcoding.cartrackingapp.presentation.theme.CarTrackingAppTheme

@Composable
internal fun getAnomalyIcon(type: AnomalyType): ImageVector {
    return when (type) {
        AnomalyType.FUEL_PRICE_SPIKE -> AppIcons.TrendUp
        AnomalyType.CONSUMPTION_SPIKE -> AppIcons.Gauge
        AnomalyType.MAINTENANCE_OUTLIER -> AppIcons.Wrench
        AnomalyType.MONTHLY_SPENDING_INCREASE -> AppIcons.Wallet
        AnomalyType.COST_PER_KM_DEVIATION -> AppIcons.Money
        AnomalyType.MISSING_TRIP_REFILL -> AppIcons.Flag
    }
}

@Preview(showBackground = true)
@Composable
private fun getAnomalyIconPreview() {
    CarTrackingAppTheme {
        Icon(
            imageVector = getAnomalyIcon(AnomalyType.entries.first()),
            contentDescription = null
        )
    }
}
