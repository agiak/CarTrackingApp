package com.agcoding.cartrackingapp.presentation.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.agcoding.cartrackingapp.R
import com.agcoding.cartrackingapp.domain.model.Car
import com.agcoding.cartrackingapp.domain.model.toLocalDate
import com.agcoding.cartrackingapp.presentation.components.IconTile
import com.agcoding.cartrackingapp.presentation.components.LicensePlateBadge
import com.agcoding.cartrackingapp.presentation.components.color
import com.agcoding.cartrackingapp.presentation.papers.asDay
import com.agcoding.cartrackingapp.presentation.papers.name
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppColorScheme
import com.agcoding.cartrackingapp.shared.ui.theme.LocalAppDimens
import com.agcoding.cartrackingapp.shared.ui.tokens.AppIcons
import com.agcoding.cartrackingapp.util.formatNumber

/** The car on the screen: whose plate, how far it has gone, what was last done to it. */
@Composable
fun HomeCarCard(car: Car, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val scheme = LocalAppColorScheme.current
    val tyres = listOfNotNull(car.tireBrand, car.tireDimensions).filter { it.isNotBlank() }.joinToString(", ")
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(LocalAppDimens.current.radius.card))
            .background(scheme.backgroundCard)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconTile(AppIcons.CarProfile)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    car.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = scheme.contentPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(2.dp))
                if (car.licensePlate.isBlank()) {
                    Text(
                        stringResource(R.string.car_no_plate),
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.contentSecondary,
                    )
                } else {
                    LicensePlateBadge(car.licensePlate)
                }
            }
            Icon(AppIcons.CaretRight, null, tint = scheme.contentSecondary, modifier = Modifier.size(20.dp))
        }
        HorizontalDivider(Modifier.padding(vertical = 12.dp), color = scheme.borderDefault)
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Line(
                stringResource(R.string.car_odometer),
                stringResource(R.string.kilometers_format, car.currentOdometer.formatNumber(0)),
            )
            // Only what has been filled in: the page behind the card asks for the rest.
            car.lastServiceDate?.let { Line(stringResource(R.string.car_last_service), it.toLocalDate().asDay()) }
            if (tyres.isNotEmpty()) Line(stringResource(R.string.car_tyres), tyres)
        }
    }
}

@Composable
private fun Line(label: String, value: String) {
    val scheme = LocalAppColorScheme.current
    Row {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = scheme.contentSecondary)
        Spacer(Modifier.width(16.dp))
        Text(
            value,
            style = MaterialTheme.typography.titleSmall,
            color = scheme.contentPrimary,
            textAlign = TextAlign.End,
            modifier = Modifier.weight(1f),
        )
    }
}
