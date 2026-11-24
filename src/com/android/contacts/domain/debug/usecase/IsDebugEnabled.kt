package com.android.contacts.domain.debug.usecase

import com.android.contacts.BuildConfig
import javax.inject.Inject

internal fun interface IsDebugEnabled {
    operator fun invoke(): Boolean
}

internal class IsDebugEnabledImpl @Inject constructor() : IsDebugEnabled {
    override fun invoke(): Boolean {
        return BuildConfig.DEBUG
    }
}
