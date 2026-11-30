package com.artemchep.keyguard.feature.passkeyhybrid

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.KeyguardWebsite
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.artemchep.keyguard.common.io.launchIn
import com.artemchep.keyguard.common.usecase.GetPasskeyRelayServer
import com.artemchep.keyguard.common.usecase.PutPasskeyRelayServer
import com.artemchep.keyguard.common.usecase.WindowCoroutineScope
import com.artemchep.keyguard.feature.favicon.FaviconUrl
import com.artemchep.keyguard.feature.home.vault.component.FlatDropdownSimpleExpressive
import com.artemchep.keyguard.feature.home.vault.component.FlatItemLayoutExpressive
import com.artemchep.keyguard.feature.home.vault.component.Section
import com.artemchep.keyguard.feature.home.vault.model.VaultItemIcon
import com.artemchep.keyguard.feature.localization.TextHolder
import com.artemchep.keyguard.feature.passkeyhybrid.presentation.HybridOperation
import com.artemchep.keyguard.feature.passkeyhybrid.presentation.HybridSessionState
import com.artemchep.keyguard.res.Res
import com.artemchep.keyguard.res.passkey_create_header
import com.artemchep.keyguard.res.passkey_hybrid_relay_apple
import com.artemchep.keyguard.res.passkey_hybrid_relay_apple_text
import com.artemchep.keyguard.res.passkey_hybrid_relay_google
import com.artemchep.keyguard.res.passkey_hybrid_relay_google_text
import com.artemchep.keyguard.res.passkey_hybrid_relay_section
import com.artemchep.keyguard.res.passkey_hybrid_request_sign_in
import com.artemchep.keyguard.ui.AvatarBuilder
import com.artemchep.keyguard.ui.FlatItemAction
import com.artemchep.keyguard.ui.FlatItemTextContent
import com.artemchep.keyguard.ui.MediumEmphasisAlpha
import com.artemchep.keyguard.ui.icons.KeyguardPasskey
import com.artemchep.keyguard.ui.icons.icon
import com.artemchep.keyguard.ui.theme.Dimens
import com.artemchep.keyguard.ui.theme.combineAlpha
import com.artemchep.keyguard.util.fidohybrid.HybridRelay
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.currentKoinScope

/**
 * The state of the flow at a glance: an expressive icon,
 * a title that is announced when it changes, and a detail.
 */
@Composable
internal fun HybridStatusCard(
    icon: @Composable () -> Unit,
    title: String,
    text: String,
    content: (@Composable ColumnScope.() -> Unit)? = null,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = Dimens.contentPadding)
            .background(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = MaterialTheme.shapes.extraLarge,
            )
            .padding(
                horizontal = Dimens.horizontalPadding,
                vertical = 20.dp,
            ),
    ) {
        icon()
        Spacer(
            modifier = Modifier
                .height(Dimens.verticalPadding),
        )
        Text(
            modifier = Modifier
                .semantics {
                    heading()
                    liveRegion = LiveRegionMode.Polite
                },
            text = title,
            style = MaterialTheme.typography.titleLarge,
        )
        Spacer(
            modifier = Modifier
                .height(4.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = LocalContentColor.current
                .combineAlpha(MediumEmphasisAlpha),
        )
        if (content != null) {
            Spacer(
                modifier = Modifier
                    .height(16.dp),
            )
            content()
        }
    }
}

/** The website the nearby browser asked about, once its request is known. */
@Composable
internal fun HybridRequestHeader(state: HybridSessionState) {
    val rpId = state.rpId
        ?: return
    val label =
        when (state.operation) {
            HybridOperation.SIGN_IN -> Res.string.passkey_hybrid_request_sign_in
            HybridOperation.CREATE -> Res.string.passkey_create_header
            null -> null
        }
    val icon =
        remember(rpId) {
            VaultItemIcon.WebsiteIcon(
                data = FaviconUrl(url = "https://$rpId"),
                fallback = VaultItemIcon.VectorIcon(Icons.Outlined.KeyguardPasskey),
            )
        }
    FlatItemLayoutExpressive(
        // Context for the page, not a card of its own.
        backgroundColor = Color.Transparent,
        leading = {
            AvatarBuilder(
                icon = icon,
                active = true,
                badge = {
                    // Do nothing.
                },
            )
        },
        content = {
            FlatItemTextContent(
                title = {
                    Text(rpId)
                },
                text = if (label != null) {
                    // composable
                    {
                        Text(stringResource(label))
                    }
                } else {
                    null
                },
            )
        },
        // A static row, not a disabled one.
        enabled = true,
    )
}

@Composable
internal fun HybridFootnote(text: String) {
    val color = LocalContentColor.current.combineAlpha(MediumEmphasisAlpha)
    Column(
        modifier = Modifier
            .padding(horizontal = Dimens.textHorizontalPadding),
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = null,
            tint = color,
        )
        Spacer(
            modifier = Modifier
                .height(8.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = color,
        )
    }
}

/**
 * Where the sign-in's encrypted tunnel goes through: one of the public FIDO
 * relays. The selection lives here, read straight from the settings, so a
 * change only re-composes this row and the footnote — feeding it into the
 * screen state instead would give the wizard a new step instance, which
 * cross-fades the whole page and resets its scroll to the top.
 */
@Composable
internal fun HybridRelayPicker() {
    val koin = currentKoinScope()
    val putRelayServer = koin.get<PutPasskeyRelayServer>()
    val windowCoroutineScope = koin.get<WindowCoroutineScope>()
    val stored by koin.get<GetPasskeyRelayServer>()().collectAsState(initial = null)
    val relay = stored.toHybridRelay()
    Section(
        text = stringResource(Res.string.passkey_hybrid_relay_section),
    )
    FlatDropdownSimpleExpressive(
        leading = icon<RowScope>(Icons.Outlined.KeyguardWebsite),
        content = {
            FlatItemTextContent(
                title = {
                    Text(stringResource(relay.titleRes()))
                },
            )
        },
        dropdown = listOf(HybridRelay.GOOGLE, HybridRelay.APPLE).map { option ->
            FlatItemAction(
                id = "passkey_hybrid.relay.${option.name.lowercase()}",
                title = TextHolder.Value(stringResource(option.titleRes())),
                selected = option == relay,
                onClick = {
                    putRelayServer(option.toPasskeyRelayServer())
                        .launchIn(windowCoroutineScope)
                },
            )
        },
    )
    HybridFootnote(
        text = stringResource(relay.footnoteRes()),
    )
}

private fun HybridRelay.titleRes(): StringResource =
    when (this) {
        HybridRelay.GOOGLE -> Res.string.passkey_hybrid_relay_google
        HybridRelay.APPLE -> Res.string.passkey_hybrid_relay_apple
    }

private fun HybridRelay.footnoteRes(): StringResource =
    when (this) {
        HybridRelay.GOOGLE -> Res.string.passkey_hybrid_relay_google_text
        HybridRelay.APPLE -> Res.string.passkey_hybrid_relay_apple_text
    }
