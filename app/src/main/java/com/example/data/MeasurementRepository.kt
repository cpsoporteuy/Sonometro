package com.example.data

import kotlinx.coroutines.flow.Flow

class MeasurementRepository(private val dao: MeasurementDao) {
  val sessions: Flow<List<MeasurementSession>> = dao.observeAll()

  suspend fun saveSession(session: MeasurementSession): Long = dao.insert(session)

  suspend fun restoreSession(session: MeasurementSession): Long = dao.insert(session)

  suspend fun deleteSession(session: MeasurementSession) = dao.delete(session)

  suspend fun clearAll() = dao.deleteAll()
}
