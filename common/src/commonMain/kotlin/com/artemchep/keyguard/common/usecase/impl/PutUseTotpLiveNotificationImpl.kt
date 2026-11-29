package com.artemchep.keyguard.common.usecase.impl

import com.artemchep.keyguard.common.io.IO
import com.artemchep.keyguard.common.service.settings.SettingsReadWriteRepository
import com.artemchep.keyguard.common.usecase.PutUseTotpLiveNotification

class PutUseTotpLiveNotificationImpl(
    private val settingsReadWriteRepository: SettingsReadWriteRepository,
) : PutUseTotpLiveNotification {
    override fun invoke(enabled: Boolean): IO<Unit> = settingsReadWriteRepository
        .setUseTotpLiveNotification(enabled)
}
