package com.happypuppy.daycounter.data.preferences

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import kotlinx.cinterop.ExperimentalForeignApi
import okio.Path.Companion.toPath
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

@OptIn(ExperimentalForeignApi::class)
fun createIosDataStore(filePath: String = defaultIosDataStorePath()): DataStore<Preferences> =
    PreferenceDataStoreFactory.createWithPath(
        produceFile = { filePath.toPath() }
    )

@OptIn(ExperimentalForeignApi::class)
fun defaultIosDataStorePath(): String {
    val documentsDir = NSFileManager.defaultManager.URLForDirectory(
        directory = NSDocumentDirectory,
        inDomain = NSUserDomainMask,
        appropriateForURL = null,
        create = false,
        error = null
    )
    val basePath = requireNotNull(documentsDir?.path) {
        "Unable to resolve iOS Documents directory for DataStore"
    }
    return "$basePath/$SETTINGS_DATASTORE_NAME.preferences_pb"
}
