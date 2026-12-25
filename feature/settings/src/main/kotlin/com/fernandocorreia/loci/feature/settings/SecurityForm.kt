package com.fernandocorreia.loci.feature.settings

import androidx.annotation.StringRes

/** A form behind a row of the Security page. */
public enum class SecurityForm(@get:StringRes internal val title: Int) {
    Password(R.string.change_password),
    Email(R.string.change_email),
}
