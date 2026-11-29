package com.artemchep.keyguard.common.model

/**
 * The public FIDO hybrid (caBLE) tunnel relay that the cross-device passkey
 * sign-in connects through. Browsers know these servers by their number, so
 * the choice must stay within the well-known set.
 */
enum class PasskeyRelayServer(
    val key: String,
) {
    GOOGLE("google"),
    APPLE("apple"),
}
