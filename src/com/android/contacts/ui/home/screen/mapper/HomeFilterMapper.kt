package com.android.contacts.ui.home.screen.mapper

import com.android.contacts.domain.contacts.model.ContactDataRequirement
import com.android.contacts.ui.home.screen.model.HomeContactsFilter
import javax.inject.Inject

internal fun interface HomeFilterMapper {
    fun map(filter: HomeContactsFilter): ContactDataRequirement
}

internal class HomeFilterMapperImpl @Inject constructor() : HomeFilterMapper {

    override fun map(filter: HomeContactsFilter): ContactDataRequirement {
        return when (filter) {
            HomeContactsFilter.PHONE_CONTACTS -> ContactDataRequirement.PHONE_NUMBER
            HomeContactsFilter.EMAIL_CONTACTS -> ContactDataRequirement.EMAIL
        }
    }
}
