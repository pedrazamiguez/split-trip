package es.pedrazamiguez.splittrip.core.designsystem.presentation.component.wizard

/**
 * Shared handler for `ImeAction.Done` on wizard step inputs.
 *
 * Always clears focus, invokes [onImeNext] only when [isCurrentStepValid] is `true`,
 * and otherwise invokes [onInvalidAttempt] so the ViewModel can reveal inline
 * validation feedback while keeping the user on the current step.
 */
fun handleWizardImeDone(
    isCurrentStepValid: Boolean,
    clearFocus: () -> Unit,
    onImeNext: () -> Unit,
    onInvalidAttempt: () -> Unit
) {
    clearFocus()
    if (isCurrentStepValid) {
        onImeNext()
    } else {
        onInvalidAttempt()
    }
}
