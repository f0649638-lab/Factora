package com.example.core.common

import android.content.Context
import com.example.core.database.FactoraDatabase
import com.example.core.datastore.FactoraPreferences
import com.example.core.export.PdfAndCsvExporter
import com.example.core.network.OfflineSyncGateway
import com.example.core.network.SyncGateway
import com.example.data.FactoraRepository

class AppContainer(context: Context) {
    val database: FactoraDatabase = FactoraDatabase.create(context)
    val preferences: FactoraPreferences = FactoraPreferences(context)
    val syncGateway: SyncGateway = OfflineSyncGateway()
    val repository: FactoraRepository = FactoraRepository(context, database, syncGateway)
    val exporter: PdfAndCsvExporter = PdfAndCsvExporter(context)
}
