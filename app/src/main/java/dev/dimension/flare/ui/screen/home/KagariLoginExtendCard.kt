package dev.dimension.flare.ui.screen.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import dev.dimension.flare.R
import dev.dimension.flare.ui.component.status.AdaptiveCard
import dev.dimension.flare.ui.presenter.login.BlueskyLoginExtendAccount
import dev.dimension.flare.ui.presenter.login.ReloginTarget
import dev.dimension.flare.ui.theme.screenHorizontalPadding

@Composable
internal fun KagariLoginExtendCard(
    accounts: List<BlueskyLoginExtendAccount>,
    onExtend: (ReloginTarget) -> Unit,
    bottomSpacing: Boolean,
) {
    Column {
        AdaptiveCard {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = screenHorizontalPadding)
                        .padding(top = 16.dp, bottom = 8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                accounts.forEach { account ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text =
                                if (account.daysLeft > 0) {
                                    stringResource(R.string.kagari_login_extend_days_left, account.label, account.daysLeft)
                                } else {
                                    stringResource(R.string.kagari_login_extend_expired, account.label)
                                },
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f),
                        )
                        Button(
                            onClick = {
                                onExtend(ReloginTarget(account.accountKey, account.platformId))
                            },
                        ) {
                            Text(stringResource(R.string.kagari_login_extend_button))
                        }
                    }
                }
            }
        }
        if (bottomSpacing) {
            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}
