package com.android.contacts.ui.home.screen.mapper

import com.android.contacts.domain.contacts.model.ContactDataRequirement
import com.android.contacts.ui.home.screen.model.HomeContactsFilter
import org.junit.Assert.assertEquals
import org.junit.Test

internal class HomeFilterMapperTest {

    private val subject = HomeFilterMapperImpl()

    @Test
    fun map_withPhoneContacts_requiresPhoneNumber() {
        assertEquals(
            ContactDataRequirement.PHONE_NUMBER,
            subject.map(HomeContactsFilter.PHONE_CONTACTS),
        )
    }

    @Test
    fun map_withEmailContacts_requiresEmail() {
        assertEquals(
            ContactDataRequirement.EMAIL,
            subject.map(HomeContactsFilter.EMAIL_CONTACTS),
        )
    }
}
