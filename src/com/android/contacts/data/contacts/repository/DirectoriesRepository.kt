package com.android.contacts.data.contacts.repository

import android.content.ContentResolver
import android.database.Cursor
import android.net.Uri
import android.provider.ContactsContract.Directory
import android.util.Log
import androidx.annotation.VisibleForTesting
import com.android.contacts.data.contacts.model.DirectoryColumn
import com.android.contacts.data.contacts.model.DirectoryFilter
import com.android.contacts.di.core.IoDispatcher
import com.android.contacts.util.core.observeContentUri
import com.android.contacts.util.core.queryCancellable
import javax.inject.Inject
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.asExecutor
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal interface DirectoriesRepository {
    fun observe(filter: DirectoryFilter): Flow<List<DirectoryColumn>>
}

internal class DirectoriesRepositoryImpl @Inject constructor(
    private val contentResolver: ContentResolver,
    @param:IoDispatcher ioDispatcher: CoroutineDispatcher,
) : DirectoriesRepository {

    private val ioExecutor = ioDispatcher.asExecutor()

    override fun observe(filter: DirectoryFilter): Flow<List<DirectoryColumn>> {
        return when (filter) {
            DirectoryFilter.SHORTCUT_CAPABLE -> observeDirectories(
                uri = Directory.CONTENT_URI,
                selection = SELECTION_FOR_SHORTCUT,
                filterById = Directory::isRemoteDirectoryId,
            )
            DirectoryFilter.ALL -> observeDirectories(
                uri = Directory.ENTERPRISE_CONTENT_URI,
                selection = null,
                filterById = { id ->
                    Directory.isRemoteDirectoryId(id) || id == Directory.ENTERPRISE_DEFAULT
                },
            )
        }
    }

    private fun observeDirectories(
        uri: Uri,
        selection: String?,
        filterById: (Long) -> Boolean,
    ): Flow<List<DirectoryColumn>> {
        return observeContentUri(contentResolver, uri)
            .map { queryDirectories(uri, selection, filterById) }
    }

    private suspend fun queryDirectories(
        uri: Uri,
        selection: String?,
        filterById: (Long) -> Boolean,
    ): List<DirectoryColumn> {
        @Suppress("TooGenericExceptionCaught")
        return try {
            contentResolver.queryCancellable(
                executor = ioExecutor,
                uri = uri,
                projection = PROJECTION,
                selection = selection,
                sortOrder = Directory._ID,
            ) { it.toDirectories(filterById) }
                .orEmpty()
        } catch (e: CancellationException) {
            throw e
        } catch (e: RuntimeException) {
            Log.w(TAG, "Failed to query directories", e)
            emptyList()
        }
    }

    private fun Cursor.toDirectories(filterById: (Long) -> Boolean): List<DirectoryColumn> {
        return buildList {
            while (moveToNext()) {
                val id = getLong(ID)
                if (!filterById(id)) continue
                add(
                    DirectoryColumn(
                        id = id,
                        displayName = getString(DISPLAY_NAME)?.takeIf { it.isNotBlank() },
                        packageName = getString(PACKAGE_NAME)?.takeIf { it.isNotEmpty() },
                        typeResourceId = getInt(TYPE_RESOURCE_ID).takeIf { it != 0 },
                        isEnterprise = Directory.isEnterpriseDirectoryId(id),
                    ),
                )
            }
        }
    }

    companion object {
        private const val TAG = "DirectoriesRepository"

        @VisibleForTesting
        val PROJECTION = arrayOf(
            Directory._ID,
            Directory.PACKAGE_NAME,
            Directory.TYPE_RESOURCE_ID,
            Directory.DISPLAY_NAME,
        )
        private const val ID = 0
        private const val PACKAGE_NAME = 1
        private const val TYPE_RESOURCE_ID = 2
        private const val DISPLAY_NAME = 3

        @VisibleForTesting
        const val SELECTION_FOR_SHORTCUT =
            Directory.SHORTCUT_SUPPORT + "=" + Directory.SHORTCUT_SUPPORT_FULL
    }
}
