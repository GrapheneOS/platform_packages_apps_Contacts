package com.android.contacts.ui.vcard.importing.screen

import android.Manifest
import android.app.Activity
import androidx.activity.result.ActivityResultLauncher
import com.android.contacts.R
import com.android.contacts.domain.accounts.model.AccountFilter
import com.android.contacts.domain.vcard.model.ImportVCardError
import com.android.contacts.tests.targetContext
import com.android.contacts.ui.interactions.account.select.SelectAccountActivity
import com.android.contacts.ui.vcard.importing.screen.model.ImportVCardEffect as Effect
import com.android.contacts.vcard.VCardService
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import kotlinx.collections.immutable.persistentSetOf
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowToast

@RunWith(RobolectricTestRunner::class)
internal class ImportVCardEffectHandlerImplTest {

    private val activity = mockk<Activity>(relaxed = true)
    private val permissionsLauncher = mockk<ActivityResultLauncher<Array<String>>>(relaxed = true)
    private val selectAccountLauncher =
        mockk<ActivityResultLauncher<SelectAccountActivity.Contract.Request>>(relaxed = true)
    private val selectFilesLauncher = mockk<ActivityResultLauncher<Array<String>>>(relaxed = true)

    private val effectHandler = ImportVCardEffectHandlerImpl(
        activity = activity,
        permissionsLauncher = permissionsLauncher,
        selectAccountLauncher = selectAccountLauncher,
        selectFilesLauncher = selectFilesLauncher,
    )

    @Before
    fun setUp() {
        every { activity.resources } returns targetContext.resources
        every { activity.applicationContext } returns targetContext
        every { activity.getString(any()) } answers {
            targetContext.getString(firstArg())
        }
    }

    @Test
    fun requestPermissions_launchesThePermissionRequest() {
        effectHandler.handle(
            Effect.RequestPermissions(persistentSetOf(Manifest.permission.READ_EXTERNAL_STORAGE)),
        )

        val permissions = slot<Array<String>>()
        verify { permissionsLauncher.launch(capture(permissions)) }
        assertArrayEquals(arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE), permissions.captured)
    }

    @Test
    fun selectAccount_launchesTheAccountPickerForInsertableAccounts() {
        effectHandler.handle(Effect.SelectAccount)

        verify {
            selectAccountLauncher.launch(
                SelectAccountActivity.Contract.Request(
                    titleResId = R.string.dialog_new_contact_account,
                    accountFilter = AccountFilter.CONTACTS_INSERTABLE,
                ),
            )
        }
    }

    @Test
    fun selectFiles_launchesTheFilePickerForVCards() {
        effectHandler.handle(Effect.SelectFiles)

        val mimeTypes = slot<Array<String>>()
        verify { selectFilesLauncher.launch(capture(mimeTypes)) }
        assertArrayEquals(arrayOf(VCardService.X_VCARD_MIME_TYPE), mimeTypes.captured)
    }

    @Test
    fun showImportError_whenOutOfMemory_showsTheLowMemoryToast() {
        assertErrorToast(
            error = ImportVCardError.OutOfMemory,
            messageResId = R.string.fail_reason_low_memory_during_import,
        )
    }

    @Test
    fun showImportError_whenIo_showsTheIoErrorToast() {
        assertErrorToast(ImportVCardError.Io, R.string.fail_reason_io_error)
    }

    @Test
    fun showImportError_whenNotSupported_showsTheNotSupportedToast() {
        assertErrorToast(ImportVCardError.NotSupported, R.string.fail_reason_not_supported)
    }

    @Test
    fun showImportError_whenUnknown_showsTheUnknownErrorToast() {
        assertErrorToast(ImportVCardError.Unknown, R.string.fail_reason_unknown)
    }

    @Test
    fun close_finishesTheActivity() {
        effectHandler.handle(Effect.Close)

        verify { activity.finish() }
    }

    private fun assertErrorToast(
        error: ImportVCardError,
        messageResId: Int,
    ) {
        effectHandler.handle(Effect.ShowImportError(error))

        assertEquals(targetContext.getString(messageResId), ShadowToast.getTextOfLatestToast())
    }
}
