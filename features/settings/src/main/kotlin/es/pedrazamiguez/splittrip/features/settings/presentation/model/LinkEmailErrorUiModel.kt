package es.pedrazamiguez.splittrip.features.settings.presentation.model

import es.pedrazamiguez.splittrip.core.common.presentation.UiText

data class LinkEmailErrorUiModel(
    val emailError: UiText? = null,
    val generalError: UiText? = null,
    val isAccountCollision: Boolean = false
)
