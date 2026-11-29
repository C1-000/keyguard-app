package com.artemchep.keyguard.feature.home.settings.component

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.artemchep.keyguard.common.io.launchIn
import com.artemchep.keyguard.common.usecase.GetUseTotpLiveNotification
import com.artemchep.keyguard.common.usecase.PutUseTotpLiveNotification
import com.artemchep.keyguard.common.usecase.WindowCoroutineScope
import com.artemchep.keyguard.feature.home.settings.KgSwitch
import com.artemchep.keyguard.feature.home.settings.LocalSettingPaneComponents
import com.artemchep.keyguard.res.Res
import com.artemchep.keyguard.res.pref_item_totp_live_notification_text
import com.artemchep.keyguard.res.pref_item_totp_live_notification_title
import com.artemchep.keyguard.ui.icons.KeyguardTwoFa
import androidx.compose.material.icons.Icons
import kotlinx.coroutines.flow.map
import org.jetbrains.compose.resources.stringResource
import org.koin.core.scope.Scope

fun settingTotpLiveNotificationProvider(
    koinScope: Scope,
) = settingTotpLiveNotificationProvider(
    getUseTotpLiveNotification = koinScope.get(),
    putUseTotpLiveNotification = koinScope.get(),
    windowCoroutineScope = koinScope.get(),
)

fun settingTotpLiveNotificationProvider(
    getUseTotpLiveNotification: GetUseTotpLiveNotification,
    putUseTotpLiveNotification: PutUseTotpLiveNotification,
    windowCoroutineScope: WindowCoroutineScope,
): SettingComponent = getUseTotpLiveNotification().map { useLiveNotification ->
    val onCheckedChange = { enabled: Boolean ->
        putUseTotpLiveNotification(enabled)
            .launchIn(windowCoroutineScope)
        Unit
    }

    SettingIi(
        search = SettingIi.Search(
            group = "notifications",
            tokens = listOf(
                "totp",
                "otp",
                "notification",
                "live",
                "code",
            ),
        ),
    ) {
        SettingTotpLiveNotification(
            checked = useLiveNotification,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
private fun SettingTotpLiveNotification(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
) {
    LocalSettingPaneComponents.current.KgSwitch(
        icon = Icons.Outlined.KeyguardTwoFa,
        title = {
            Text(stringResource(Res.string.pref_item_totp_live_notification_title))
        },
        text = {
            Text(stringResource(Res.string.pref_item_totp_live_notification_text))
        },
        checked = checked,
        onCheckedChange = onCheckedChange,
    )
}
