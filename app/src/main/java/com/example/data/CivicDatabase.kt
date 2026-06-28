package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(entities = [Issue::class, UserStats::class], version = 2, exportSchema = false)
abstract class CivicDatabase : RoomDatabase() {
    abstract fun issueDao(): IssueDao
    abstract fun userStatsDao(): UserStatsDao

    companion object {
        @Volatile
        private var INSTANCE: CivicDatabase? = null

        fun getDatabase(context: Context, scope: CoroutineScope): CivicDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    CivicDatabase::class.java,
                    "civic_lens_db"
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(CivicDatabaseCallback(scope))
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }

    private class CivicDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    preseedDatabase(database.issueDao(), database.userStatsDao())
                }
            }
        }

        suspend fun preseedDatabase(issueDao: IssueDao, userStatsDao: UserStatsDao) {
            // Seed UserStats
            userStatsDao.insertUserStats(
                UserStats(
                    userId = "local_user",
                    name = "Priya Patel",
                    points = 240,
                    level = 3,
                    streak = 5,
                    trustScore = 88,
                    reportsCount = 4,
                    verificationsCount = 18
                )
            )

            // Seed Issues (SF downtown area context, or any generalized location)
            val baseLat = 37.7749
            val baseLng = -122.4194

            val preseededIssues = listOf(
                Issue(
                    id = "issue_1",
                    reporterName = "Marcus Thompson",
                    latitude = baseLat + 0.0012,
                    longitude = baseLng - 0.0008,
                    locationAddress = "1045 Mission St, San Francisco, CA",
                    imageUrl = "pothole_before", // Indicator identifier
                    status = "reported",
                    category = "Potholes",
                    severity = 4,
                    urgency = "High",
                    department = "Roads & Transport",
                    summary = "Deep pothole in the center lane of Mission St. Spans roughly 50cm in diameter and is approximately 8cm deep. High risk to vehicles and bicycles during rain.",
                    verificationsCount = 3,
                    createdAt = System.currentTimeMillis() - 72000000 // 20 hours ago
                ),
                Issue(
                    id = "issue_2",
                    reporterName = "Sarah Jenkins",
                    latitude = baseLat - 0.0009,
                    longitude = baseLng + 0.0015,
                    locationAddress = "450 5th St, San Francisco, CA",
                    imageUrl = "streetlight_before",
                    status = "verified",
                    category = "Electrical",
                    severity = 2,
                    urgency = "Medium",
                    department = "Electrical Grid",
                    summary = "Streetlight completely non-functional. Makes the sidewalk extremely dark at night, posing safety and pedestrian slip hazards.",
                    verificationsCount = 5,
                    createdAt = System.currentTimeMillis() - 172800000 // 2 days ago
                ),
                Issue(
                    id = "issue_3",
                    reporterName = "Elena Rostova",
                    latitude = baseLat + 0.0021,
                    longitude = baseLng + 0.0005,
                    locationAddress = "820 Folsom St, San Francisco, CA",
                    imageUrl = "leak_before",
                    status = "in_progress",
                    category = "Water & Sewage",
                    severity = 5,
                    urgency = "Critical",
                    department = "Water & Sanitation",
                    summary = "Major water pipeline leakage under sidewalk. Active gushing water eroding nearby street curb. High risk of localized minor sinkhole formation if left unaddressed.",
                    verificationsCount = 12,
                    createdAt = System.currentTimeMillis() - 360000000 // 4 days ago
                ),
                Issue(
                    id = "issue_4",
                    reporterName = "Carlos Mendez",
                    latitude = baseLat - 0.0018,
                    longitude = baseLng - 0.0012,
                    locationAddress = "321 Howard St, San Francisco, CA",
                    imageUrl = "dumping_before",
                    status = "resolved",
                    category = "Waste Management",
                    severity = 3,
                    urgency = "Medium",
                    department = "Sanitation & Waste",
                    summary = "Illegal commercial debris dumping blocking the public sidewalk and bicycle lane. Contains hazardous concrete pieces, wire, and structural waste.",
                    verificationsCount = 8,
                    createdAt = System.currentTimeMillis() - 518400000, // 6 days ago
                    afterImageUrl = "dumping_after",
                    resolvedAt = System.currentTimeMillis() - 172800000 // Resolved 2 days ago
                )
            )

            for (issue in preseededIssues) {
                issueDao.insertIssue(issue)
            }
        }
    }
}
