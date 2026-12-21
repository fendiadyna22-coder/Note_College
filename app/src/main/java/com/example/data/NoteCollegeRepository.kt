package com.example.data

import kotlinx.coroutines.flow.Flow

class NoteCollegeRepository(
    private val taskDao: TaskDao,
    val settingsRepository: SettingsRepository,
) {
    val allTasks: Flow<List<TaskEntity>> = taskDao.getAllTasks()
    val settings: Flow<SettingsState> = settingsRepository.settingsFlow

    suspend fun getAllTasksSync(): List<TaskEntity> = taskDao.getAllTasksSync()

    suspend fun addTask(task: TaskEntity): Long = taskDao.insertTask(task)

    suspend fun insertAllTasks(tasks: List<TaskEntity>) {
        taskDao.insertAll(tasks)
    }

    suspend fun replaceAllTasks(tasks: List<TaskEntity>) {
        taskDao.deleteAllTasks()
        if (tasks.isNotEmpty()) {
            taskDao.insertAll(tasks)
        }
    }

    suspend fun clearAllTasks() {
        taskDao.deleteAllTasks()
    }

    suspend fun toggleDone(task: TaskEntity) {
        taskDao.updateTask(task.copy(isDone = !task.isDone))
    }

    suspend fun toggleAlarm(task: TaskEntity) {
        taskDao.updateTask(task.copy(isAlarmEnabled = !task.isAlarmEnabled))
    }

    suspend fun deleteTask(task: TaskEntity) {
        taskDao.deleteTask(task)
    }

    suspend fun syncAllTasks(syncTimeLabel: String) {
        taskDao.markAllSynced()
        settingsRepository.setDriveConnected(true)
        settingsRepository.setLastSyncTime(syncTimeLabel)
    }
}
