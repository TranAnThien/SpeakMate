package com.project.speakmate.ui.training

import androidx.annotation.StringRes
import com.project.speakmate.R
import com.project.speakmate.ui.training.state.PreparationErrorReason

data class PreparationStatusCopy(
    @param:StringRes val errorTitleRes: Int,
    @param:StringRes val errorDescriptionRes: Int,
    @param:StringRes val ctaLabelRes: Int,
    val returnsToPath: Boolean
)

fun resolvePreparationStatusCopy(
    errorReason: PreparationErrorReason?,
    isLocked: Boolean
): PreparationStatusCopy =
    when (errorReason) {
        PreparationErrorReason.UNIT_LOCKED ->
            PreparationStatusCopy(
                errorTitleRes = R.string.preparation_unit_locked_title,
                errorDescriptionRes = R.string.preparation_unit_locked,
                ctaLabelRes = R.string.preparation_back_to_path,
                returnsToPath = true
            )
        PreparationErrorReason.UNIT_UNAVAILABLE ->
            PreparationStatusCopy(
                errorTitleRes = R.string.preparation_unit_unavailable_title,
                errorDescriptionRes = R.string.preparation_unit_unavailable_description,
                ctaLabelRes = R.string.preparation_back_to_path,
                returnsToPath = true
            )
        PreparationErrorReason.INCOMPLETE_CONFIGURATION ->
            PreparationStatusCopy(
                errorTitleRes = R.string.preparation_incomplete_config_title,
                errorDescriptionRes = R.string.preparation_incomplete_config_description,
                ctaLabelRes = R.string.preparation_back_to_path,
                returnsToPath = true
            )
        else ->
            PreparationStatusCopy(
                errorTitleRes = R.string.preparation_error_title,
                errorDescriptionRes = R.string.preparation_error_description,
                ctaLabelRes = if (isLocked) R.string.preparation_back_to_path else R.string.content_retry,
                returnsToPath = isLocked
            )
    }
