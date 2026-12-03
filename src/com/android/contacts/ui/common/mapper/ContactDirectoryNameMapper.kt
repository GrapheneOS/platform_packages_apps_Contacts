package com.android.contacts.ui.common.mapper

import android.content.pm.PackageManager
import android.content.res.Resources
import android.provider.ContactsContract.Directory
import android.util.Log
import com.android.contacts.R
import com.android.contacts.domain.contacts.model.ContactDirectory
import javax.inject.Inject

internal fun interface ContactDirectoryNameMapper {
    fun map(directory: ContactDirectory): String
}

internal class ContactDirectoryNameMapperImpl @Inject constructor(
    private val resources: Resources,
    private val packageManager: PackageManager,
) : ContactDirectoryNameMapper {

    override fun map(directory: ContactDirectory): String {
        return directory.displayName
            ?: directoryTypeLabel(directory)
            ?: resources.getString(fallbackLabel(directory))
    }

    private fun fallbackLabel(directory: ContactDirectory): Int {
        return when {
            directory.id == Directory.ENTERPRISE_DEFAULT -> R.string.list_filter_phones_work
            directory.isEnterprise -> R.string.directory_search_label_work
            else -> R.string.directory_search_label
        }
    }

    private fun directoryTypeLabel(directory: ContactDirectory): String? {
        if (directory.packageName == null || directory.typeResourceId == null) return null

        return try {
            packageManager.getResourcesForApplication(directory.packageName)
                .getString(directory.typeResourceId)
        } catch (e: PackageManager.NameNotFoundException) {
            Log.w(TAG, "Cannot obtain resources from package: ${directory.packageName}", e)
            null
        } catch (e: Resources.NotFoundException) {
            Log.w(TAG, "Cannot obtain directory type from resources: ${directory.packageName}", e)
            null
        }
    }

    private companion object {
        const val TAG = "ContactDirectoryName"
    }
}
