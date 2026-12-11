package com.project.speakmate.utils.extension

import com.project.speakmate.domain.model.PracticeSaveFailure
import com.project.speakmate.domain.rules.PracticeSaveRetryRules

fun PracticeSaveFailure?.canRetrySave(): Boolean = this?.let(PracticeSaveRetryRules::canRetry) != false
