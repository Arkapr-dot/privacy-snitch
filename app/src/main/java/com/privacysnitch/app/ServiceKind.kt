package com.privacysnitch.app

import androidx.annotation.StringRes

internal enum class ServiceKind(@get:StringRes val title: Int) {
    ADS(R.string.service_ads),
    ANALYTICS(R.string.service_analytics),
    DIAGNOSTICS(R.string.service_diagnostics)
}
