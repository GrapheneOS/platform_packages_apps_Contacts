package com.android.contacts.ui.vcard.export.screen

import android.Manifest
import android.app.Activity
import androidx.activity.result.ActivityResultLauncher
import com.android.contacts.R
import com.android.contacts.tests.targetContext
import com.android.contacts.ui.vcard.export.screen.model.ExportVCardEffect as Effect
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
internal class ExportVCardEffectHandlerImplTest {

    private val activity = mockk<Activity>(relaxed = true)
    private val permissionsLauncher = mockk<ActivityResultLauncher<Array<String>>>(relaxed = true)
    private val selectFileLauncher = mockk<ActivityResultLauncher<String>>(relaxed = true)

    private val effectHandler = ExportVCardEffectHandlerImpl(
        activity = activity,
        permissionsLauncher = permissionsLauncher,
        selectFileLauncher = selectFileLauncher,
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
            Effect.RequestPermissions(persistentSetOf(Manifest.permission.READ_CONTACTS)),
        )

        val permissions = slot<Array<String>>()
        verify { permissionsLauncher.launch(capture(permissions)) }
        assertArrayEquals(arrayOf(Manifest.permission.READ_CONTACTS), permissions.captured)
    }

    @Test
    fun selectFile_launchesTheFilePickerWithTheExportFileName() {
        effectHandler.handle(Effect.SelectFile)

        val fileName = targetContext.getString(R.string.exporting_vcard_filename)
        verify { selectFileLauncher.launch(fileName) }
    }

    @Test
    fun showError_showsTheExportFailedToast() {
        effectHandler.handle(Effect.ShowError)

        assertEquals(
            targetContext.getString(R.string.exporting_contact_failed_title),
            ShadowToast.getTextOfLatestToast(),
        )
    }

    @Test
    fun close_finishesTheActivity() {
        effectHandler.handle(Effect.Close)

        verify { activity.finish() }
    }
}
