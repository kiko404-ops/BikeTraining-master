package z.data.room.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import z.data.room.dao.FileUrlInfoDao
import z.data.room.dao.TempTrainDataDao
import z.data.room.dao.TrainDataDao
import z.data.room.entity.FileUrlInfo
import z.data.room.entity.TempTrainData
import z.data.room.entity.TrainData

@Database(
    entities = [FileUrlInfo::class, TrainData::class, TempTrainData::class],
    version = 3,
    exportSchema = false
)
abstract class XDatabase : RoomDatabase() {

    abstract fun fileUrlInfoDao(): FileUrlInfoDao
    abstract fun trainDataDao(): TrainDataDao
    abstract fun tempTrainDataDao(): TempTrainDataDao

    companion object {
        @Volatile
        private var INSTANCE: XDatabase? = null

        fun create(context: Context): XDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context,
                    XDatabase::class.java,
                    "x.db"
                )
                    .fallbackToDestructiveMigrationOnDowngrade(dropAllTables = false) // 降级时删除并重建表（不删除所有表）
                    .allowMainThreadQueries() // 允许在主线程上执行数据库操作
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
