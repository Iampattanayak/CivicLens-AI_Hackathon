package com.example.data

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class CivicRepository(
    private val issueDao: IssueDao,
    private val userStatsDao: UserStatsDao
) {
    val allIssues: Flow<List<Issue>> = issueDao.getAllIssues()
    
    fun getUserStatsFlow(userId: String): Flow<UserStats> {
        return userStatsDao.getUserStatsFlow(userId)
            .map { it ?: UserStats(userId = userId, name = if (userId == "local_user") "Priya Patel" else userId.replaceFirstChar { it.uppercase() }) }
    }
    
    val userStats: Flow<UserStats> = getUserStatsFlow("local_user")

    suspend fun getIssueById(id: String): Issue? {
        return issueDao.getIssueById(id)
    }

    suspend fun insertIssue(issue: Issue) {
        issueDao.insertIssue(issue)
    }

    suspend fun updateIssue(issue: Issue) {
        issueDao.updateIssue(issue)
    }

    suspend fun getUserStatsDirect(userId: String): UserStats {
        return userStatsDao.getUserStatsDirect(userId) ?: UserStats(userId = userId, name = if (userId == "local_user") "Priya Patel" else userId.replaceFirstChar { it.uppercase() })
    }

    suspend fun updateUserStats(userStats: UserStats) {
        userStatsDao.insertUserStats(userStats)
    }

    suspend fun addPoints(userId: String, amount: Int) {
        val current = getUserStatsDirect(userId)
        val newPoints = current.points + amount
        // Level up logic (every 100 points = new level)
        val newLevel = (newPoints / 100) + 1
        
        val updated = current.copy(
            points = newPoints,
            level = maxOf(current.level, newLevel),
            reportsCount = if (amount >= 50) current.reportsCount + 1 else current.reportsCount
        )
        userStatsDao.insertUserStats(updated)
    }

    suspend fun incrementVerifications(userId: String) {
        val current = getUserStatsDirect(userId)
        val updated = current.copy(
            verificationsCount = current.verificationsCount + 1,
            points = current.points + 15, // 15 points per verification
            trustScore = minOf(100, current.trustScore + 1)
        )
        userStatsDao.insertUserStats(updated)
    }
}
