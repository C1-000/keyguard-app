package com.artemchep.keyguard.common.usecase.impl

import com.artemchep.keyguard.common.service.settings.SettingsReadRepository
import com.artemchep.keyguard.common.usecase.GetUseTotpLiveNotification
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged

class GetUseTotpLiveNotificationImpl(
    settingsReadRepository: SettingsReadRepository,
) : GetUseTotpLiveNotification {
    private val sharedFlow = settingsReadRepository.getUseTotpLiveNotification()
        .distinctUntilChanged()

    override fun invoke(): Flow<Boolean> = sharedFlow
}
